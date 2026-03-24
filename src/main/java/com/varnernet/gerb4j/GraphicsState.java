package com.varnernet.gerb4j;

import java.awt.geom.Point2D;

/**
 * Represents the graphics state in the Gerber rendering pipeline.
 *
 * Per Ucamco specification page 15, the graphics state saved/restored
 * on block entry/exit (AB, SR) includes:
 * <ul>
 *   <li>Current point (X, Y)</li>
 *   <li>Current aperture selection (Dnn)</li>
 *   <li>Polarity (LP)</li>
 *   <li>Mirroring (LM)</li>
 *   <li>Rotation (LR)</li>
 *   <li>Scaling (LS)</li>
 *   <li>Plot state (G01/G02/G03)</li>
 * </ul>
 *
 * Note: Aperture <em>definitions</em> (AD, AB) are global and are
 * <strong>not</strong> part of the graphics state.
 */
public class GraphicsState {
    public Point2D currentPoint;
    public String currentApertureId;
    public Polarity polarity;
    public Mirror mirroring;
    public Double rotation;
    public Double scaling;
    public PlotState plotState;
    
    /**
     * Create a new graphics state with default values.
     */
    public GraphicsState() {
        this.currentPoint = null;
        this.currentApertureId = null;
        this.polarity = Polarity.DARK;
        this.mirroring = Mirror.NONE;
        this.rotation = null;
        this.scaling = null;
        this.plotState = PlotState.MOVE;
    }
    
    /**
     * Create a copy of another graphics state (for stack push).
     */
    public GraphicsState(GraphicsState other) {
        this.currentPoint = other.currentPoint != null ? 
            new Point2D.Double(other.currentPoint.getX(), other.currentPoint.getY()) : null;
        this.currentApertureId = other.currentApertureId;
        this.polarity = other.polarity;
        this.mirroring = other.mirroring;
        this.rotation = other.rotation;
        this.scaling = other.scaling;
        this.plotState = other.plotState;
    }
    
    @Override
    public String toString() {
        return String.format(
            "GraphicsState[point=%s, aperture=%s, polarity=%s, mirror=%s, rot=%s, scale=%s, plot=%s]",
            currentPoint, currentApertureId, polarity, mirroring, rotation, scaling, plotState
        );
    }
}
