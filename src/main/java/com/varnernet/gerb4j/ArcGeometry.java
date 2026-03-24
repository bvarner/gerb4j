package com.varnernet.gerb4j;

import java.awt.geom.Point2D;

/**
 * Utility class encapsulating the arc geometry computations shared by
 * region building, bounds calculation, and rendering.
 *
 * <p>Previously the arc angle math was duplicated across three call sites:
 * {@code GerberContext.addArcToRegion()}, {@code GerberContext.expandArcBounds()},
 * and {@code Graphics2DTarget.drawArc()}.  All three now delegate to this class.</p>
 *
 * <p>All angles follow the Gerber / mathematical convention: Y-axis up, angles
 * measured counter-clockwise from the positive X axis, in radians.</p>
 */
public final class ArcGeometry {

    /** Arc centre X in Gerber units. */
    public final double centerX;
    /** Arc centre Y in Gerber units. */
    public final double centerY;
    /** Arc radius in Gerber units. */
    public final double radius;
    /**
     * Start angle (radians, Y-up, CCW positive).
     * This is the angle from the centre to the start point.
     */
    public final double startAngle;
    /**
     * End angle (radians, Y-up, CCW positive).
     * This is the angle from the centre to the end point.
     */
    public final double endAngle;
    /**
     * Signed angular extent of the arc (radians).
     * Negative for CW (G02), positive for CCW (G03).
     */
    public final double angularExtent;
    /** {@code true} = G02 clockwise, {@code false} = G03 counter-clockwise. */
    public final boolean clockwise;

    /**
     * Compute arc geometry from the raw Gerber parameters.
     *
     * @param startPoint   Arc start in Gerber coordinates (the current point
     *                     <em>before</em> the D01 command).
     * @param endPoint     Arc end in Gerber coordinates (the D01 destination).
     * @param centerOffset Relative offset from {@code startPoint} to the arc
     *                     centre (the I, J parameters).
     * @param clockwise    {@code true} for G02 (clockwise), {@code false} for G03.
     */
    public ArcGeometry(Point2D startPoint, Point2D endPoint,
                       Point2D centerOffset, boolean clockwise) {
        this.clockwise = clockwise;

        this.centerX = startPoint.getX() + centerOffset.getX();
        this.centerY = startPoint.getY() + centerOffset.getY();
        this.radius  = startPoint.distance(centerX, centerY);

        this.startAngle = Math.atan2(startPoint.getY() - centerY,
                                     startPoint.getX() - centerX);
        this.endAngle   = Math.atan2(endPoint.getY()   - centerY,
                                     endPoint.getX()   - centerX);

        double extent = endAngle - startAngle;
        if (clockwise) {
            // G02: CW → decreasing angle → negative extent
            if (extent >= 0) extent -= 2 * Math.PI;
            if (extent == 0) extent  = -2 * Math.PI; // full-circle CW
        } else {
            // G03: CCW → increasing angle → positive extent
            if (extent <= 0) extent += 2 * Math.PI;
            if (extent == 0) extent  =  2 * Math.PI; // full-circle CCW
        }
        this.angularExtent = extent;
    }

    /**
     * Number of line segments to use when approximating this arc.
     * Uses at least 4 segments and 1 per degree of arc.
     */
    public int approximationSegments() {
        return Math.max(4, (int) Math.ceil(Math.abs(Math.toDegrees(angularExtent))));
    }

    /**
     * Expands the extents array {@code [minX, maxX, minY, maxY]} to enclose this
     * arc including a stroke half-width padding on all sides.
     *
     * <p>The extremes occur at the start/end points and at any cardinal angles
     * (0°, 90°, 180°, 270°) that fall within the swept arc.</p>
     */
    public void expandBounds(double strokeRadius, double[] extents) {
        // Always include start and end with stroke
        expandPoint(centerX + radius * Math.cos(startAngle),
                    centerY + radius * Math.sin(startAngle), strokeRadius, extents);
        expandPoint(centerX + radius * Math.cos(endAngle),
                    centerY + radius * Math.sin(endAngle),   strokeRadius, extents);

        boolean fullCircle = (radius < 1e-6) ||
                (Math.abs(angularExtent) >= 2 * Math.PI - 1e-9);

        // Cardinal directions: 0° → +X, 90° → +Y, 180° → −X, 270° → −Y
        double[] cardinalAngles = { 0, Math.PI / 2, Math.PI, -Math.PI / 2 };
        double[][] cardinalOffsets = {
            { radius, 0 }, { 0, radius }, { -radius, 0 }, { 0, -radius }
        };
        for (int i = 0; i < 4; i++) {
            if (fullCircle || angleInArc(cardinalAngles[i])) {
                expandPoint(centerX + cardinalOffsets[i][0],
                            centerY + cardinalOffsets[i][1],
                            strokeRadius, extents);
            }
        }
    }

    /**
     * Tests whether {@code angle} (radians, un-normalised) lies within the arc
     * swept by this geometry.
     */
    public boolean angleInArc(double angle) {
        double a  = normalizeAngle(angle);
        double sa = normalizeAngle(startAngle);
        double ea = normalizeAngle(endAngle);

        if (clockwise) {
            // CW sweep: angles decrease from start to end
            if (sa >= ea) {
                return a <= sa && a >= ea;
            } else {
                return a <= sa || a >= ea;
            }
        } else {
            // CCW sweep: angles increase from start to end
            if (ea >= sa) {
                return a >= sa && a <= ea;
            } else {
                return a >= sa || a <= ea;
            }
        }
    }

    // ── Static helpers ─────────────────────────────────────────────────────────

    /** Normalise an angle (radians) to [0, 2π). */
    public static double normalizeAngle(double a) {
        a = a % (2 * Math.PI);
        if (a < 0) a += 2 * Math.PI;
        return a;
    }

    private static void expandPoint(double x, double y, double r, double[] extents) {
        extents[0] = Math.min(extents[0], x - r);
        extents[1] = Math.max(extents[1], x + r);
        extents[2] = Math.min(extents[2], y - r);
        extents[3] = Math.max(extents[3], y + r);
    }
}

