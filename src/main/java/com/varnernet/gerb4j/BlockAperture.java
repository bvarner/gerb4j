package com.varnernet.gerb4j;

import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import com.varnernet.gerb4j.render.GerberOperation;
import com.varnernet.gerb4j.render.GerberOutputTarget;

/**
 * An aperture defined by a recorded sequence of drawing operations (%AB...%AB*%).
 *
 * When this aperture is flashed (D03), all its stored operations are replayed
 * at the flash position (each operation's coordinate is translated by the flash X/Y).
 *
 * Nested BlockApertures work automatically: a FLASH DrawingOperation inside the
 * block that targets another BlockAperture ID will recurse through the normal
 * render path when the block is replayed.
 *
 * <p>Two callbacks are injected by {@code GerberContext.addAperture()} so that
 * {@link #renderFlash} and {@link #expandFlashBounds} can participate in the
 * polymorphic {@link Aperture} contracts without a circular compile-time
 * dependency on {@code GerberContext}.</p>
 */
public class BlockAperture extends Aperture {

    // ── Functional-interface callbacks ────────────────────────────────────────

    /**
     * Callback used by {@link #renderFlash} to recursively render the block's
     * child operations through {@code GerberContext.renderItems()}.
     */
    @FunctionalInterface
    public interface BlockRenderer {
        void render(List<GerberOperation> ops, double dx, double dy,
                    GerberOutputTarget target, ApertureTransform transform);
    }

    /**
     * Callback used by {@link #expandFlashBounds} to recursively expand bounds
     * through {@code GerberContext.expandBounds()}.
     */
    @FunctionalInterface
    public interface BoundsExpander {
        void expand(List<GerberOperation> ops, double dx, double dy,
                    AffineTransform transform, double[] extents);
    }

    // ── State ─────────────────────────────────────────────────────────────────

    /** Type-safe list of operations in source order. */
    private final List<GerberOperation> operations;

    private BlockRenderer  blockRenderer;
    private BoundsExpander boundsExpander;

    // ── Constructors ──────────────────────────────────────────────────────────

    public BlockAperture(String id) {
        super(id);
        this.operations = new ArrayList<>();
    }

    public BlockAperture(String id, List<GerberOperation> operations) {
        super(id);
        this.operations = new ArrayList<>(operations);
    }

    // ── Callback wiring ───────────────────────────────────────────────────────

    /** Inject the rendering callback (called once from {@code GerberContext.addAperture()}). */
    public void setBlockRenderer(BlockRenderer renderer) {
        this.blockRenderer = renderer;
    }

    /** Inject the bounds-expansion callback (called once from {@code GerberContext.addAperture()}). */
    public void setBoundsExpander(BoundsExpander expander) {
        this.boundsExpander = expander;
    }

    // ── Aperture contract ─────────────────────────────────────────────────────

    /** Returns a defensive copy of the operation list. */
    public List<GerberOperation> getOperations() {
        return new ArrayList<>(operations);
    }

    /** Block aperture bounds depend on contained operations and flash context; not computable here. */
    @Override
    public Rectangle2D getBounds() {
        return null;
    }

    /**
     * Renders this block aperture by delegating to the injected {@link BlockRenderer}.
     * The {@code transform} from the enclosing flash operation is forwarded so that
     * LM/LR/LS attributes on the flash are honoured during recursive rendering.
     */
    @Override
    public void renderFlash(Point2D flashPoint, GerberOutputTarget target,
                            Polarity polarity, ApertureTransform transform) {
        if (blockRenderer != null) {
            blockRenderer.render(getOperations(),
                                 flashPoint.getX(), flashPoint.getY(),
                                 target, transform);
        }
    }

    /**
     * Expands {@code extents} by delegating to the injected {@link BoundsExpander},
     * which recurses into the child operations using the aperture dictionary held
     * by {@code GerberContext}.
     */
    @Override
    public void expandFlashBounds(double x, double y, AffineTransform transform, double[] extents) {
        if (boundsExpander != null) {
            boundsExpander.expand(getOperations(), x, y, transform, extents);
        }
    }
}
