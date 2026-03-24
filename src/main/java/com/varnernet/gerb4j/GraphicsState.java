package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a complete graphics state in the Gerber rendering pipeline.
 * 
 * Per Ucamco specification page 15, graphics state includes:
 * - Current point (X, Y)
 * - Current aperture (Dnn)
 * - Polarity (LP)
 * - Mirroring (LM)
 * - Rotation (LR)
 * - Scaling (LS)
 * - Plot state (G01/G02/G03)
 * - Aperture definitions (AD)
 * 
 * Graphics state is saved/restored when entering/exiting blocks (AB, SR, G36/G37).
 */
public class GraphicsState {
    public Point2D currentPoint;
    public String currentApertureId;
    public Polarity polarity;
    public Mirror mirroring;
    public Double rotation;
    public Double scaling;
    public PlotState plotState;
    
    // Aperture definitions active in this state
    public Map<String, Aperture> apertureDictionary;
    
    /**
     * Create a new graphics state with default values
     */
    public GraphicsState() {
        this.currentPoint = null;
        this.currentApertureId = null;
        this.polarity = Polarity.DARK;
        this.mirroring = Mirror.NONE;
        this.rotation = null;
        this.scaling = null;
        this.plotState = PlotState.MOVE;
        this.apertureDictionary = new HashMap<>();
    }
    
    /**
     * Create a copy of another graphics state (for stack push)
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
        // Deep copy aperture dictionary
        this.apertureDictionary = new HashMap<>(other.apertureDictionary);
    }
    
    @Override
    public String toString() {
        return String.format(
            "GraphicsState[point=%s, aperture=%s, polarity=%s, mirror=%s, rot=%s, scale=%s, plot=%s]",
            currentPoint, currentApertureId, polarity, mirroring, rotation, scaling, plotState
        );
    }
}

