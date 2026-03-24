package com.varnernet.gerb4j.render;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a Step-and-Repeat block (SR) that groups drawing operations
 * and repeats them at regularly-spaced positions.
 *
 * <p>Aperture Blocks (AB) are handled separately via
 * {@link com.varnernet.gerb4j.BlockAperture}.</p>
 */
public final class BlockOperation implements GerberOperation {

    /** Type-safe list of operations contained in this SR block. */
    private final List<GerberOperation> operations;

    // SR parameters
    private Integer repeatX;
    private Integer repeatY;
    private Double offsetI;
    private Double offsetJ;

    public BlockOperation() {
        this.operations = new ArrayList<>();
    }

    /** Returns a defensive copy of the operation list. */
    public List<GerberOperation> getOperations() { return new ArrayList<>(operations); }

    public void addOperation(GerberOperation op) { operations.add(op); }

    public void setSRParameters(Integer repeatX, Integer repeatY, Double offsetI, Double offsetJ) {
        this.repeatX = repeatX;
        this.repeatY = repeatY;
        this.offsetI = offsetI;
        this.offsetJ = offsetJ;
    }

    public Integer getRepeatX() { return repeatX; }
    public Integer getRepeatY() { return repeatY; }
    public Double getOffsetI()  { return offsetI; }
    public Double getOffsetJ()  { return offsetJ; }

    @Override
    public String toString() {
        return String.format("SR[%dx%d @ I%.3f J%.3f, %d ops]",
            repeatX, repeatY, offsetI, offsetJ, operations.size());
    }
}
