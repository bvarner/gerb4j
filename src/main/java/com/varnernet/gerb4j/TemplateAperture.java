package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.varnernet.gerb4j.render.GerberOutputTarget;

/**
 * A macro-based aperture (Gerber %ADD…macroName…%).
 *
 * <p>The aperture's geometry is defined by a {@link MacroDefinition} and a set
 * of parameter values.  {@link #getBounds()} computes the bounding box by
 * expanding the macro's primitives — no external calculator needed.</p>
 *
 * <p>{@link #render(Point2D, GerberOutputTarget, Polarity)} delegates to
 * {@link MacroApertureRenderer} using the already-stored {@link MacroDefinition},
 * removing the need for the renderer to reach back through a {@code GerberContext}
 * to look up the macro.</p>
 *
 * <h3>Initialization</h3>
 * <p>Prefer the full constructor
 * {@link #TemplateAperture(String, String, List, MacroDefinition, Map)} when both
 * the macro and evaluated variables are available (they always are at AD time).
 * The no-macro constructors and the {@code setMacro} / {@code setEvaluatedVariables}
 * mutators are kept for backward compatibility with the parser.</p>
 */
public class TemplateAperture extends Aperture {
    private final String templateName;
    private final List<String> parameters;
    private Map<Integer, Double> evaluatedVariables;
    private MacroDefinition macro;

    /** Cached bounds, computed lazily when the macro is set. */
    private Rectangle2D cachedBounds;

    // ── Constructors ──────────────────────────────────────────────────────────

    /**
     * Full constructor — both macro and variables known at construction time.
     * This is the preferred constructor; it produces a fully-initialised object.
     */
    public TemplateAperture(final String id, final String templateName,
                             final List<String> parameters,
                             final MacroDefinition macro,
                             final Map<Integer, Double> evaluatedVariables) {
        super(id);
        this.templateName       = templateName;
        this.parameters         = parameters;
        this.macro              = macro;
        this.evaluatedVariables = evaluatedVariables != null
                                  ? new HashMap<>(evaluatedVariables)
                                  : new HashMap<>();
    }

    /**
     * Legacy constructor used when the macro is not yet available.
     * Call {@link #setMacro} and {@link #setEvaluatedVariables} before use.
     */
    public TemplateAperture(final String id, final String templateName,
                             final List<String> parameters) {
        super(id);
        this.templateName       = templateName;
        this.parameters         = parameters;
        this.evaluatedVariables = new HashMap<>();
    }

    // ── Mutators (legacy — prefer the full constructor) ────────────────────────

    /**
     * Sets the evaluated macro variables ($1, $2, … with their computed values).
     * Must be called before {@link #setMacro(MacroDefinition)} for bounds to be accurate.
     */
    public void setEvaluatedVariables(final Map<Integer, Double> evaluatedVariables) {
        this.evaluatedVariables = new HashMap<>(evaluatedVariables);
        this.cachedBounds = null;
    }

    /**
     * Binds the macro definition and immediately invalidates the bounds cache.
     */
    public void setMacro(final MacroDefinition macro) {
        this.macro        = macro;
        this.cachedBounds = null;
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public String getTemplateName() { return templateName; }

    public List<String> getParameters() { return parameters; }

    public MacroDefinition getMacro() { return macro; }

    public Map<Integer, Double> getEvaluatedVariables() {
        return new HashMap<>(evaluatedVariables);
    }

    // ── Geometry ──────────────────────────────────────────────────────────────

    /**
     * Returns the bounding box of this macro aperture in flash-relative coordinates.
     */
    @Override
    public Rectangle2D getBounds() {
        if (macro == null) return null;
        if (cachedBounds != null) return cachedBounds;

        MacroPrimitiveParser parser = new MacroPrimitiveParser();
        Rectangle2D raw = null;
        for (String primitive : macro.getPrimitives()) {
            Rectangle2D primBounds = parser.getBounds(primitive, evaluatedVariables, parameters);
            if (primBounds != null) {
                raw = (raw == null) ? primBounds : raw.createUnion(primBounds);
            }
        }

        cachedBounds = raw;
        return cachedBounds;
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    /**
     * Render this macro aperture at {@code flashPoint}.
     *
     * <p>Uses the already-stored {@link MacroDefinition} — no context look-up
     * required, eliminating the dependency on {@code GerberContext} that
     * previously lived in {@link MacroApertureRenderer}.</p>
     */
    @Override
    public void render(Point2D flashPoint, GerberOutputTarget target, Polarity polarity) {
        if (macro == null) {
            // Fallback: draw a tiny circle so the flash is at least visible
            target.drawCircle(flashPoint, 0.1, 0.0, polarity);
            return;
        }
        MacroApertureRenderer renderer = new MacroApertureRenderer();
        renderer.renderMacroAperture(macro, evaluatedVariables, parameters,
                                     flashPoint, target, polarity);
    }
}
