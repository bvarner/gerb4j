package com.varnernet.gerb4j;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * An aperture defined by a recorded sequence of drawing operations (%AB...%AB*%).
 *
 * When this aperture is flashed (D03), all its stored operations are replayed
 * at the flash position (each operation's coordinate is translated by the flash X/Y).
 *
 * Nested BlockApertures work automatically: a FLASH DrawingOperation inside the
 * block that targets another BlockAperture ID will recurse through the normal
 * renderAperture path when the block is replayed.
 */
public class BlockAperture extends Aperture {

    /** Mixed list of DrawingOperation and RegionPath objects, in source order. */
    private final List<Object> operations;

    public BlockAperture(String id) {
        super(id);
        this.operations = new ArrayList<>();
    }

    public BlockAperture(String id, List<Object> operations) {
        super(id);
        this.operations = new ArrayList<>(operations);
    }

    /** Returns a defensive copy of the operation list. */
    public List<Object> getOperations() {
        return new ArrayList<>(operations);
    }

    /** Block aperture bounds depend on contained operations and flash context; not computable here. */
    @Override
    public Rectangle2D getBounds() {
        return null;
    }
}
