package com.varnernet.gerb4j.render;

import java.awt.geom.Point2D;
import com.varnernet.gerb4j.ApertureTransform;
import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.QuadrantMode;

/**
 * Represents a single drawing operation (D01, D02, D03).
 * Captures the operation type, aperture, coordinates, and the graphics-state
 * snapshot at the time of the operation.
 *
 * <p>All fields are immutable (final).  The graphics-state snapshot (polarity,
 * mirroring, rotation, scaling) is grouped into an {@link ApertureTransform}.</p>
 */
public final class DrawingOperation implements GerberOperation {

    public enum Type {
        MOVE,   // D02
        DRAW,   // D01
        FLASH   // D03
    }

    private final Type type;
    private final String apertureId;
    private final Point2D point;
    /** For arc operations: the (I, J) center offset relative to the start point. */
    private final Point2D interpolationPoint;
    private final Polarity polarity;
    private final ApertureTransform transform;
    /** For arc DRAW operations: {@code true} = G02 (clockwise), {@code false} = G03. */
    private final boolean clockwise;
    /** For arc DRAW operations: quadrant mode active at parse time (G74 vs G75). */
    private final QuadrantMode quadrantMode;

    // ── Constructors ──────────────────────────────────────────────────────────

    /** Convenience constructor for simple operations without graphics state. */
    public DrawingOperation(Type type, String apertureId, Point2D point) {
        this(type, apertureId, point, null, ApertureTransform.IDENTITY, null, false, QuadrantMode.MULTI);
    }

    /**
     * Full constructor used during parsing.
     *
     * @param type               Operation type (MOVE, DRAW, FLASH)
     * @param apertureId         Aperture ID (without "D" prefix)
     * @param point              Destination coordinate
     * @param polarity           Polarity snapshot at record time
     * @param mirroring          Mirror snapshot (may be null → NONE)
     * @param rotation           Rotation snapshot in degrees (may be null → 0)
     * @param scaling            Scaling snapshot (may be null → 1.0)
     * @param interpolationPoint (I, J) arc-centre offset, or null for linear ops
     */
    public DrawingOperation(Type type, String apertureId, Point2D point,
                            Polarity polarity, Mirror mirroring,
                            Double rotation, Double scaling,
                            Point2D interpolationPoint) {
        this(type, apertureId, point, polarity,
             new ApertureTransform(mirroring, rotation, scaling),
             interpolationPoint, false, QuadrantMode.MULTI);
    }

    /**
     * Full constructor used during parsing (with explicit clockwise flag and quadrant mode).
     */
    public DrawingOperation(Type type, String apertureId, Point2D point,
                            Polarity polarity, Mirror mirroring,
                            Double rotation, Double scaling,
                            Point2D interpolationPoint, boolean clockwise,
                            QuadrantMode quadrantMode) {
        this(type, apertureId, point, polarity,
             new ApertureTransform(mirroring, rotation, scaling),
             interpolationPoint, clockwise, quadrantMode);
    }

    /**
     * Primary constructor — all other constructors delegate here.
     */
    public DrawingOperation(Type type, String apertureId, Point2D point,
                            Polarity polarity, ApertureTransform transform,
                            Point2D interpolationPoint, boolean clockwise,
                            QuadrantMode quadrantMode) {
        this.type               = type;
        this.apertureId         = apertureId;
        this.point              = point != null
                                  ? new Point2D.Double(point.getX(), point.getY()) : null;
        this.polarity           = polarity;
        this.transform          = transform != null ? transform : ApertureTransform.IDENTITY;
        this.interpolationPoint = interpolationPoint;
        this.clockwise          = clockwise;
        this.quadrantMode       = quadrantMode != null ? quadrantMode : QuadrantMode.MULTI;
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public Type getType() { return type; }

    public String getApertureId() { return apertureId; }

    public Point2D getPoint() { return point; }

    public Point2D getInterpolationPoint() { return interpolationPoint; }

    public Polarity getPolarity() { return polarity; }

    /** Returns the full aperture-transform snapshot for this operation. */
    public ApertureTransform getApertureTransform() { return transform; }

    // ── Legacy accessors kept for compatibility ────────────────────────────────

    public Mirror getMirroring() { return transform.getMirroring(); }

    public Double getRotation() { return transform.getRotation(); }

    public Double getScaling()  { return transform.getScaling(); }

    /** For arc DRAW operations: {@code true} = G02 clockwise, {@code false} = G03. */
    public boolean isClockwise() { return clockwise; }

    /** For arc DRAW operations: the quadrant mode in effect at parse time. */
    public QuadrantMode getQuadrantMode() { return quadrantMode; }
}
