package com.varnernet.gerb4j.render;

import java.awt.geom.Point2D;
import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;

/**
 * Represents a single drawing operation (D01, D02, D03).
 * Captures the operation type, aperture, coordinates, and the state
 * at the time of the operation.
 */
public class DrawingOperation {
    
    public enum Type {
        MOVE,    // D02
        DRAW,    // D01
        FLASH    // D03
    }
    
    private Type type;
    private String apertureId;
    private Point2D point;
    private Point2D interpolationPoint; // For arc centers (I, J)
    private Polarity polarity;
    private Mirror mirroring;
    private Double rotation;
    private Double scaling;
    /** For arc operations: true = G02 (clockwise), false = G03 (counterclockwise) */
    private boolean clockwise;
    
    public DrawingOperation(Type type, String apertureId, Point2D point) {
        this(type, apertureId, point, null, null, null, null, null, false);
    }
    
    public DrawingOperation(Type type, String apertureId, Point2D point,
                           Polarity polarity, Mirror mirroring,
                           Double rotation, Double scaling,
                           Point2D interpolationPoint) {
        this(type, apertureId, point, polarity, mirroring, rotation, scaling, interpolationPoint, false);
    }
    
    public DrawingOperation(Type type, String apertureId, Point2D point,
                           Polarity polarity, Mirror mirroring,
                           Double rotation, Double scaling,
                           Point2D interpolationPoint, boolean clockwise) {
        this.type = type;
        this.apertureId = apertureId;
        this.point = point != null ? new Point2D.Double(point.getX(), point.getY()) : null;
        this.interpolationPoint = interpolationPoint;
        this.polarity = polarity;
        this.mirroring = mirroring;
        this.rotation = rotation;
        this.scaling = scaling;
        this.clockwise = clockwise;
    }
    
    // Getters
    public Type getType() {
        return type;
    }
    
    public String getApertureId() {
        return apertureId;
    }
    
    public Point2D getPoint() {
        return point;
    }
    
    public Point2D getInterpolationPoint() {
        return interpolationPoint;
    }
    
    public Polarity getPolarity() {
        return polarity;
    }
    
    public Mirror getMirroring() {
        return mirroring;
    }
    
    public Double getRotation() {
        return rotation;
    }
    
    public Double getScaling() {
        return scaling;
    }

    /** For arc DRAW operations: true = G02 clockwise, false = G03 counterclockwise */
    public boolean isClockwise() {
        return clockwise;
    }
}
