package com.varnernet.gerb4j.render;

import java.util.ArrayList;
import java.util.List;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.Mirror;

/**
 * Represents a Step-and-Repeat block (SR) that groups drawing operations.
 *
 * Per Ucamco specification:
 * - SR (Step and Repeat): Repeats a block at regularly-spaced positions.
 *
 * AB (Aperture Block) is handled separately via {@link com.varnernet.gerb4j.BlockAperture}.
 *
 * Blocks save the graphics state upon entry and restore it upon exit.
 */
public class BlockOperation {
    public enum BlockType {
        APERTURE_BLOCK,      // %AB...%AB*%  (legacy; now handled by BlockAperture)
        STEP_AND_REPEAT      // %SR...%SR*%
    }

    private BlockType type;
    /** Mixed list: DrawingOperation and/or RegionPath objects in source order. */
    private List<Object> operations;

    // For SR blocks:
    private Integer repeatX;
    private Integer repeatY;
    private Double offsetI;
    private Double offsetJ;

    // For AB blocks (legacy):
    private String apertureName;
    private Polarity polarity;
    private Mirror mirroring;
    private Double rotation;
    private Double scaling;

    public BlockOperation(BlockType type) {
        this.type = type;
        this.operations = new ArrayList<>();
    }

    public BlockType getType() { return type; }

    public List<Object> getOperations() { return operations; }

    public void addOperation(Object op) { operations.add(op); }

    // SR parameters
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

    // AB parameters (legacy)
    public void setABParameters(String apertureName, Polarity polarity, Mirror mirroring,
                                Double rotation, Double scaling) {
        this.apertureName = apertureName;
        this.polarity = polarity;
        this.mirroring = mirroring;
        this.rotation = rotation;
        this.scaling = scaling;
    }

    public String getApertureName() { return apertureName; }
    public Polarity getPolarity()   { return polarity; }
    public Mirror getMirroring()    { return mirroring; }
    public Double getRotation()     { return rotation; }
    public Double getScaling()      { return scaling; }

    @Override
    public String toString() {
        if (type == BlockType.STEP_AND_REPEAT) {
            return String.format("SR[%dx%d @ I%.3f J%.3f, %d ops]",
                repeatX, repeatY, offsetI, offsetJ, operations.size());
        } else {
            return String.format("AB[aperture=%s, %d ops]", apertureName, operations.size());
        }
    }
}
