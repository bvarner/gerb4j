package com.varnernet.gerb4j;

import org.junit.Test;

import java.awt.geom.Point2D;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link ArcGeometry}.
 *
 * <p>Covers: constructor (multi-quadrant &amp; single-quadrant), angle calculation, angular extent
 * direction, {@link ArcGeometry#angleInArc}, {@link ArcGeometry#expandBounds}, {@link
 * ArcGeometry#approximationSegments}, and {@link ArcGeometry#normalizeAngle}.
 */
public class ArcGeometryTest {

    private static final double TOL = 1e-6;

    // ── normalizeAngle ──────────────────────────────────────────────────────────

    @Test
    public void normalizeAngle_zero() {
        assertEquals(0.0, ArcGeometry.normalizeAngle(0.0), TOL);
    }

    @Test
    public void normalizeAngle_positiveWithinRange() {
        assertEquals(Math.PI, ArcGeometry.normalizeAngle(Math.PI), TOL);
    }

    @Test
    public void normalizeAngle_negative() {
        // -π/2 should normalize to 3π/2
        assertEquals(3 * Math.PI / 2, ArcGeometry.normalizeAngle(-Math.PI / 2), TOL);
    }

    @Test
    public void normalizeAngle_greaterThan2Pi() {
        // 5π should normalize to π
        assertEquals(Math.PI, ArcGeometry.normalizeAngle(5 * Math.PI), TOL);
    }

    @Test
    public void normalizeAngle_exactlyTwoPi() {
        // 2π normalizes to 0
        assertEquals(0.0, ArcGeometry.normalizeAngle(2 * Math.PI), TOL);
    }

    // ── Multi-quadrant (G75) constructor ────────────────────────────────────────

    @Test
    public void multiQuadrant_ccw90degree_positiveExtent() {
        // Quarter-circle CCW from (1,0) to (0,1), center at origin, radius 1
        Point2D start = new Point2D.Double(1, 0);
        Point2D end = new Point2D.Double(0, 1);
        Point2D offset = new Point2D.Double(-1, 0); // center = start + offset = (0,0)

        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        assertEquals(0.0, arc.centerX, TOL);
        assertEquals(0.0, arc.centerY, TOL);
        assertEquals(1.0, arc.radius, TOL);
        assertTrue("CCW arc should have positive extent", arc.angularExtent > 0);
        assertEquals(Math.PI / 2, arc.angularExtent, TOL);
    }

    @Test
    public void multiQuadrant_cw90degree_negativeExtent() {
        // Quarter-circle CW from (0,1) to (1,0), center at origin
        Point2D start = new Point2D.Double(0, 1);
        Point2D end = new Point2D.Double(1, 0);
        Point2D offset = new Point2D.Double(0, -1);

        ArcGeometry arc = new ArcGeometry(start, end, offset, true);

        assertEquals(0.0, arc.centerX, TOL);
        assertEquals(0.0, arc.centerY, TOL);
        assertEquals(1.0, arc.radius, TOL);
        assertTrue("CW arc should have negative extent", arc.angularExtent < 0);
        assertEquals(-Math.PI / 2, arc.angularExtent, TOL);
    }

    @Test
    public void multiQuadrant_fullCircle_cwSamePoint() {
        // Full circle: start and end are the same point, CW
        Point2D start = new Point2D.Double(5, 0);
        Point2D end = new Point2D.Double(5, 0);
        Point2D offset = new Point2D.Double(-5, 0);

        ArcGeometry arc = new ArcGeometry(start, end, offset, true);

        assertEquals(0.0, arc.centerX, TOL);
        assertEquals(0.0, arc.centerY, TOL);
        assertEquals(5.0, arc.radius, TOL);
        assertEquals(-2 * Math.PI, arc.angularExtent, TOL);
    }

    @Test
    public void multiQuadrant_fullCircle_ccwSamePoint() {
        Point2D start = new Point2D.Double(5, 0);
        Point2D end = new Point2D.Double(5, 0);
        Point2D offset = new Point2D.Double(-5, 0);

        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        assertEquals(2 * Math.PI, arc.angularExtent, TOL);
    }

    @Test
    public void multiQuadrant_semicircle_ccw() {
        // Semicircle CCW from (1,0) to (-1,0), center at origin
        Point2D start = new Point2D.Double(1, 0);
        Point2D end = new Point2D.Double(-1, 0);
        Point2D offset = new Point2D.Double(-1, 0);

        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        assertEquals(Math.PI, arc.angularExtent, TOL);
    }

    // ── Single-quadrant (G74) constructor ───────────────────────────────────────

    @Test
    public void singleQuadrant_ccw_findsCorrectCenter() {
        // 90° CCW arc from (1,0) to (0,1), center should be at (0,0)
        Point2D start = new Point2D.Double(1, 0);
        Point2D end = new Point2D.Double(0, 1);
        Point2D offset = new Point2D.Double(-1, 0); // magnitudes: 1, 0

        ArcGeometry arc = new ArcGeometry(start, end, offset, false, QuadrantMode.SINGLE);

        assertEquals(0.0, arc.centerX, TOL);
        assertEquals(0.0, arc.centerY, TOL);
        assertEquals(1.0, arc.radius, TOL);
        assertTrue(
                "Single-quadrant extent should be ≤ π/2",
                Math.abs(arc.angularExtent) <= Math.PI / 2 + 1e-6);
    }

    @Test
    public void singleQuadrant_cw_findsCorrectCenter() {
        // 90° CW arc from (0,1) to (1,0), center at (0,0)
        Point2D start = new Point2D.Double(0, 1);
        Point2D end = new Point2D.Double(1, 0);
        Point2D offset = new Point2D.Double(0, -1);

        ArcGeometry arc = new ArcGeometry(start, end, offset, true, QuadrantMode.SINGLE);

        assertEquals(0.0, arc.centerX, TOL);
        assertEquals(0.0, arc.centerY, TOL);
        assertTrue("CW single-quadrant should have negative extent", arc.angularExtent < 0);
    }

    // ── angleInArc ──────────────────────────────────────────────────────────────

    @Test
    public void angleInArc_ccw_insideArc() {
        // CCW arc from 0 to π/2 — π/4 is inside
        Point2D start = new Point2D.Double(1, 0);
        Point2D end = new Point2D.Double(0, 1);
        Point2D offset = new Point2D.Double(-1, 0);
        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        assertTrue(arc.angleInArc(Math.PI / 4));
    }

    @Test
    public void angleInArc_ccw_outsideArc() {
        // CCW arc from 0 to π/2 — π is outside
        Point2D start = new Point2D.Double(1, 0);
        Point2D end = new Point2D.Double(0, 1);
        Point2D offset = new Point2D.Double(-1, 0);
        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        assertFalse(arc.angleInArc(Math.PI));
    }

    @Test
    public void angleInArc_cw_insideArc() {
        // CW arc from π/2 to 0 (going CW means going through 2π, i.e. the "long way")
        // Actually: CW from (0,1) to (1,0) sweeps from 90° down to 0°
        Point2D start = new Point2D.Double(0, 1);
        Point2D end = new Point2D.Double(1, 0);
        Point2D offset = new Point2D.Double(0, -1);
        ArcGeometry arc = new ArcGeometry(start, end, offset, true);

        // π/4 (45°) is between 90° and 0° on a CW sweep
        assertTrue(arc.angleInArc(Math.PI / 4));
    }

    @Test
    public void angleInArc_cw_outsideArc() {
        // CW arc from 90° to 0° — π (180°) is outside
        Point2D start = new Point2D.Double(0, 1);
        Point2D end = new Point2D.Double(1, 0);
        Point2D offset = new Point2D.Double(0, -1);
        ArcGeometry arc = new ArcGeometry(start, end, offset, true);

        assertFalse(arc.angleInArc(Math.PI));
    }

    @Test
    public void angleInArc_fullCircle_expandBoundsEnclosesAll() {
        // angleInArc() has a known edge case for full circles (sa == ea),
        // but expandBounds() handles it correctly via its fullCircle flag.
        double r = 5.0;
        Point2D start = new Point2D.Double(r, 0);
        Point2D end = new Point2D.Double(r, 0);
        Point2D offset = new Point2D.Double(-r, 0);
        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        double[] extents = {
                Double.MAX_VALUE, -Double.MAX_VALUE,
                Double.MAX_VALUE, -Double.MAX_VALUE
        };
        arc.expandBounds(0.0, extents);

        // Full circle should span -r to +r in both axes
        assertEquals(-r, extents[0], TOL);
        assertEquals(r, extents[1], TOL);
        assertEquals(-r, extents[2], TOL);
        assertEquals(r, extents[3], TOL);
    }

    // ── approximationSegments ───────────────────────────────────────────────────

    @Test
    public void approximationSegments_minimum4() {
        // Very small arc — should still get at least 4 segments
        Point2D start = new Point2D.Double(1, 0);
        Point2D end = new Point2D.Double(Math.cos(0.01), Math.sin(0.01));
        Point2D offset = new Point2D.Double(-1, 0);
        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        assertTrue(arc.approximationSegments() >= 4);
    }

    @Test
    public void approximationSegments_fullCircle_360() {
        Point2D start = new Point2D.Double(1, 0);
        Point2D end = new Point2D.Double(1, 0);
        Point2D offset = new Point2D.Double(-1, 0);
        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        assertEquals(360, arc.approximationSegments());
    }

    @Test
    public void approximationSegments_semicircle_180() {
        Point2D start = new Point2D.Double(1, 0);
        Point2D end = new Point2D.Double(-1, 0);
        Point2D offset = new Point2D.Double(-1, 0);
        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        assertEquals(180, arc.approximationSegments());
    }

    // ── expandBounds ────────────────────────────────────────────────────────────

    @Test
    public void expandBounds_quarterArc_noCardinalCrossing() {
        // CCW arc from 10° to 80° — does not cross any cardinal direction
        double r = 5.0;
        double sa = Math.toRadians(10);
        double ea = Math.toRadians(80);
        Point2D start = new Point2D.Double(r * Math.cos(sa), r * Math.sin(sa));
        Point2D end = new Point2D.Double(r * Math.cos(ea), r * Math.sin(ea));
        Point2D offset = new Point2D.Double(-start.getX(), -start.getY());
        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        double strokeRadius = 0.1;
        double[] extents = {
                Double.MAX_VALUE, -Double.MAX_VALUE,
                Double.MAX_VALUE, -Double.MAX_VALUE
        };
        arc.expandBounds(strokeRadius, extents);

        // Start is at ~(4.92, 0.87), end is at ~(0.87, 4.92)
        // Bounds must enclose both endpoints (with stroke padding)
        double startX = r * Math.cos(sa);
        double startY = r * Math.sin(sa);
        double endX = r * Math.cos(ea);
        double endY = r * Math.sin(ea);

        assertTrue(
                "minX should be ≤ smaller X - stroke",
                extents[0] <= Math.min(startX, endX) - strokeRadius + TOL);
        assertTrue(
                "maxX should be ≥ larger X + stroke",
                extents[1] >= Math.max(startX, endX) + strokeRadius - TOL);
        assertTrue(
                "minY should be ≤ smaller Y - stroke",
                extents[2] <= Math.min(startY, endY) - strokeRadius + TOL);
        assertTrue(
                "maxY should be ≥ larger Y + stroke",
                extents[3] >= Math.max(startY, endY) + strokeRadius - TOL);
    }

    @Test
    public void expandBounds_fullCircle_enclosesAllCardinals() {
        double r = 3.0;
        Point2D start = new Point2D.Double(r, 0);
        Point2D end = new Point2D.Double(r, 0);
        Point2D offset = new Point2D.Double(-r, 0);
        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        double strokeRadius = 0.0;
        double[] extents = {
                Double.MAX_VALUE, -Double.MAX_VALUE,
                Double.MAX_VALUE, -Double.MAX_VALUE
        };
        arc.expandBounds(strokeRadius, extents);

        // Full circle should span -r to +r in both axes
        assertEquals(-r, extents[0], TOL);
        assertEquals(r, extents[1], TOL);
        assertEquals(-r, extents[2], TOL);
        assertEquals(r, extents[3], TOL);
    }

    @Test
    public void expandBounds_strokeRadiusPads() {
        double r = 2.0;
        Point2D start = new Point2D.Double(r, 0);
        Point2D end = new Point2D.Double(r, 0);
        Point2D offset = new Point2D.Double(-r, 0);
        ArcGeometry arc = new ArcGeometry(start, end, offset, false);

        double strokeRadius = 0.5;
        double[] extents = {
                Double.MAX_VALUE, -Double.MAX_VALUE,
                Double.MAX_VALUE, -Double.MAX_VALUE
        };
        arc.expandBounds(strokeRadius, extents);

        assertEquals(-r - strokeRadius, extents[0], TOL);
        assertEquals(r + strokeRadius, extents[1], TOL);
    }
}
