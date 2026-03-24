package com.varnernet.gerb4j;

import java.awt.geom.Point2D;

/**
 * Immutable snapshot of the Gerber graphics state.
 *
 * <p>Per Ucamco specification page 15, the state saved/restored on block
 * entry/exit (AB, SR) includes:</p>
 * <ul>
 *   <li>Current point (X, Y)</li>
 *   <li>Current aperture selection (Dnn)</li>
 *   <li>Polarity (LP)</li>
 *   <li>Mirroring (LM)</li>
 *   <li>Rotation (LR)</li>
 *   <li>Scaling (LS)</li>
 * </ul>
 *
 * <p>Note: Aperture <em>definitions</em> (AD, AB) are global and are
 * <strong>not</strong> part of the graphics state.
 * {@code PlotState} has been removed — {@link InterpolationMode} is the
 * canonical interpolation-mode type and is tracked separately.</p>
 */
public final class GraphicsState {

    private final Point2D currentPoint;
    private final String currentApertureId;
    private final Polarity polarity;
    private final Mirror mirroring;
    private final Double rotation;
    private final Double scaling;

    /**
     * Create a snapshot with all given values.
     */
    public GraphicsState(Point2D currentPoint, String currentApertureId,
                         Polarity polarity, Mirror mirroring,
                         Double rotation, Double scaling) {
        this.currentPoint     = currentPoint != null
                                ? new Point2D.Double(currentPoint.getX(), currentPoint.getY())
                                : null;
        this.currentApertureId = currentApertureId;
        this.polarity          = polarity != null ? polarity : Polarity.DARK;
        this.mirroring         = mirroring != null ? mirroring : Mirror.NONE;
        this.rotation          = rotation;
        this.scaling           = scaling;
    }

    /** Create a default (power-on) graphics state. */
    public GraphicsState() {
        this(null, null, Polarity.DARK, Mirror.NONE, null, null);
    }

    /** Copy constructor — produces an independent snapshot. */
    public GraphicsState(GraphicsState other) {
        this(other.currentPoint, other.currentApertureId,
             other.polarity, other.mirroring, other.rotation, other.scaling);
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    /** Current pen position, or {@code null} if not yet set. */
    public Point2D getCurrentPoint() {
        return currentPoint != null
               ? new Point2D.Double(currentPoint.getX(), currentPoint.getY())
               : null;
    }

    public String getCurrentApertureId() { return currentApertureId; }
    public Polarity getPolarity()        { return polarity; }
    public Mirror getMirroring()         { return mirroring; }
    public Double getRotation()          { return rotation; }
    public Double getScaling()           { return scaling; }

    @Override
    public String toString() {
        return String.format(
            "GraphicsState[point=%s, aperture=%s, polarity=%s, mirror=%s, rot=%s, scale=%s]",
            currentPoint, currentApertureId, polarity, mirroring, rotation, scaling);
    }
}
