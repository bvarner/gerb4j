package com.varnernet.gerb4j;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import com.varnernet.gerb4j.render.GerberOperation;

/**
 * An aperture defined by a recorded sequence of drawing operations (%AB...%AB*%).
 *
 * When this aperture is flashed (D03), all its stored operations are replayed
 * at the flash position (each operation's coordinate is translated by the flash X/Y).
 *
 * Nested BlockApertures work automatically: a FLASH DrawingOperation inside the
 * block that targets another BlockAperture ID will recurse through the normal
 * render path when the block is replayed.
 */
public class BlockAperture extends Aperture {

    /** Type-safe list of operations in source order. */
    private final List<GerberOperation> operations;

    public BlockAperture(String id) {
        super(id);
        this.operations = new ArrayList<>();
    }

    public BlockAperture(String id, List<GerberOperation> operations) {
        super(id);
        this.operations = new ArrayList<>(operations);
    }

    /** Returns a defensive copy of the operation list. */
    public List<GerberOperation> getOperations() {
        return new ArrayList<>(operations);
    }

    /** Block aperture bounds depend on contained operations and flash context; not computable here. */
    @Override
    public Rectangle2D getBounds() {
        return null;
    }
}
