package com.varnernet.gerb4j.render;

import com.varnernet.gerb4j.CircleAperture;
import com.varnernet.gerb4j.ObroundAperture;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.RectangleAperture;
import org.junit.Before;
import org.junit.Test;

import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link AreaTarget}.
 *
 * <p>Each test verifies that the {@link Area} produced by a specific draw method contains and
 * excludes the correct points in Gerber coordinate space (Y-up, no pixel scale).
 */
public class AreaTargetTest {

    private AreaTarget target;

    @Before
    public void setUp() {
        target = new AreaTarget();
    }

    // ── drawCircle ────────────────────────────────────────────────────────────

    @Test
    public void drawCircle_darkPolarity_containsCenterAndEdge() {
        target.drawCircle(new Point2D.Double(5, 5), 2.0, 0.0, Polarity.DARK);

        Area area = target.getArea();
        assertFalse("Area should not be empty", area.isEmpty());
        assertTrue("Center should be inside", area.contains(5.0, 5.0));
        assertTrue("Near-edge interior should be inside", area.contains(5.9, 5.0));
        assertFalse("Point well outside should not be inside", area.contains(10.0, 10.0));
    }

    @Test
    public void drawCircle_clearSubtractsFromBase() {
        // First draw a large dark circle, then subtract a small clear one in the center.
        target.drawCircle(new Point2D.Double(5, 5), 10.0, 0.0, Polarity.DARK);
        target.drawCircle(new Point2D.Double(5, 5), 2.0, 0.0, Polarity.CLEAR);

        Area area = target.getArea();
        // Point well inside the outer circle but outside the hole
        assertTrue("Between outer and inner should be inside", area.contains(7.0, 5.0));
        // Point inside the hole
        assertFalse("Inside the CLEAR hole should not be inside", area.contains(5.0, 5.0));
    }

    @Test
    public void drawCircle_rotationProducesCircle() {
        // Rotation on a circle should still produce the same circle (it's symmetric)
        target.drawCircle(new Point2D.Double(5, 5), 4.0, 45.0, Polarity.DARK);
        Area area = target.getArea();
        assertTrue(area.contains(5.0, 5.0));
        // At 1.9 radius distance, should still be inside
        assertTrue(area.contains(5.0 + 1.9, 5.0));
    }

    // ── drawRectangle ─────────────────────────────────────────────────────────

    @Test
    public void drawRectangle_containsInteriorPoints() {
        target.drawRectangle(new Point2D.Double(5, 5), 4.0, 2.0, 0.0, Polarity.DARK);
        Area area = target.getArea();
        assertFalse("Area should not be empty", area.isEmpty());
        assertTrue("Center should be inside", area.contains(5.0, 5.0));
        // Interior points
        assertTrue("Left interior", area.contains(3.5, 5.0));
        assertTrue("Right interior", area.contains(6.5, 5.0));
        // Outside points
        assertFalse("Left exterior", area.contains(1.0, 5.0));
        assertFalse("Right exterior", area.contains(9.0, 5.0));
    }

    @Test
    public void drawRectangle_rotation90_swapsDimensions() {
        // A 4×2 rectangle rotated 90° becomes 2×4 in extent
        target.drawRectangle(new Point2D.Double(5, 5), 4.0, 2.0, 90.0, Polarity.DARK);
        Area area = target.getArea();
        Rectangle2D bounds = area.getBounds2D();
        // Width should now be ~2, height ~4
        assertEquals("Rotated width should be ~2", 2.0, bounds.getWidth(), 0.5);
        assertEquals("Rotated height should be ~4", 4.0, bounds.getHeight(), 0.5);
    }

    // ── drawObround ───────────────────────────────────────────────────────────

    @Test
    public void drawObround_containsInteriorAndNotExterior() {
        target.drawObround(new Point2D.Double(5, 5), 4.0, 2.0, 0.0, Polarity.DARK);
        Area area = target.getArea();
        assertTrue("Center inside", area.contains(5.0, 5.0));
        // The semicircular end caps have radius 1.0 (short side / 2)
        // Point at (3.5, 5) — near the left cap center (3.0, 5), distance 0.5 < radius 1 → inside
        assertTrue("Inside left cap", area.contains(3.5, 5.0));
        // Point far outside
        assertFalse("Far outside", area.contains(0.0, 5.0));
    }

    // ── drawPolygon ───────────────────────────────────────────────────────────

    @Test
    public void drawPolygon_hexagonContainsCenter() {
        target.drawPolygon(new Point2D.Double(5, 5), 6, 4.0, 0.0, Polarity.DARK);
        Area area = target.getArea();
        assertFalse("Area should not be empty", area.isEmpty());
        assertTrue("Center inside hexagon", area.contains(5.0, 5.0));
        // Point at radius exactly 2.0 (on the boundary) — not reliable, use 1.8
        assertTrue("Near-centre inside hexagon", area.contains(5.0 + 1.8, 5.0));
        assertFalse("Outside hexagon", area.contains(5.0 + 3.0, 5.0));
    }

    @Test
    public void drawPolygon_squareRotated45_diamondShape() {
        // A 4-vertex polygon (square) with circumscribed circle diameter 4.0,
        // rotated 45° → vertices at (±√2, ±√2), bounding box = 2√2 × 2√2.
        target.drawPolygon(new Point2D.Double(5, 5), 4, 4.0, 45.0, Polarity.DARK);
        Area area = target.getArea();
        Rectangle2D bounds = area.getBounds2D();
        double expected = 2.0 * Math.sqrt(2.0); // ≈ 2.83
        assertEquals("Width ≈ 2√2", expected, bounds.getWidth(), 0.1);
        assertEquals("Height ≈ 2√2", expected, bounds.getHeight(), 0.1);
    }

    // ── drawPath (stroked, circular aperture) ─────────────────────────────────

    @Test
    public void drawPath_circleAperture_strokeCoversPath() {
        CircleAperture aperture = new CircleAperture("D10", "2.0", "0");
        // Horizontal line from (0,5) to (10,5), stroke width 2.0
        Path2D.Double path = new Path2D.Double();
        path.moveTo(0, 5);
        path.lineTo(10, 5);

        target.drawPath(path, aperture, Polarity.DARK);
        Area area = target.getArea();

        assertTrue("Point on stroke centre-line", area.contains(5.0, 5.0));
        assertTrue("Point at stroke edge (inside)", area.contains(5.0, 5.8));
        assertFalse("Point beyond stroke (outside)", area.contains(5.0, 7.0));
    }

    @Test
    public void drawPath_circleAperture_clearSubtracts() {
        CircleAperture aperture = new CircleAperture("D10", "2.0", "0");
        // Dark fill, then clear stripe
        target.drawCircle(new Point2D.Double(5, 5), 12.0, 0.0, Polarity.DARK);

        Path2D.Double path = new Path2D.Double();
        path.moveTo(0, 5);
        path.lineTo(10, 5);
        target.drawPath(path, aperture, Polarity.CLEAR);

        Area area = target.getArea();
        // The stroke centre should now be cleared
        assertFalse("Stroke centre should be cleared", area.contains(5.0, 5.0));
        // But the outer edge of the dark disc (far from the stripe) should still be there
        assertTrue("Far from stripe still dark", area.contains(5.0, 8.0));
    }

    // ── drawPath (swept, rectangle aperture) ─────────────────────────────────

    @Test
    public void drawPath_rectangleAperture_sweptRegionCoversPath() {
        RectangleAperture aperture = new RectangleAperture("D10", "2.0", "1.0", "0");
        Path2D.Double path = new Path2D.Double();
        path.moveTo(0, 5);
        path.lineTo(10, 5);

        target.drawPath(path, aperture, Polarity.DARK);
        Area area = target.getArea();

        assertTrue("Mid-point on path covered", area.contains(5.0, 5.0));
        // Rectangle aperture 2×1 centred on the line: top edge at y=5.5, bottom at y=4.5
        assertTrue("Just inside top edge", area.contains(5.0, 5.4));
        assertFalse("Just outside top edge", area.contains(5.0, 6.0));
    }

    // ── drawPath (swept, obround aperture) ───────────────────────────────────

    @Test
    public void drawPath_obroundAperture_sweptRegionCoversPath() {
        ObroundAperture aperture = new ObroundAperture("D10", "2.0", "1.0", "0");
        Path2D.Double path = new Path2D.Double();
        path.moveTo(0, 5);
        path.lineTo(10, 5);

        target.drawPath(path, aperture, Polarity.DARK);
        Area area = target.getArea();

        assertTrue("Mid-point on path covered", area.contains(5.0, 5.0));
        assertFalse("Too far from path", area.contains(5.0, 8.0));
    }

    // ── drawRegion ────────────────────────────────────────────────────────────

    @Test
    public void drawRegion_triangleContainsInterior() {
        Path2D.Double triangle = new Path2D.Double();
        triangle.moveTo(0, 0);
        triangle.lineTo(10, 0);
        triangle.lineTo(5, 10);
        triangle.closePath();

        target.drawRegion(triangle, Polarity.DARK);
        Area area = target.getArea();

        assertTrue("Centroid inside", area.contains(5.0, 3.0));
        assertFalse("Outside triangle", area.contains(0.0, 10.0));
    }

    @Test
    public void drawRegion_clearSubtractsFromBase() {
        // Dark square with a triangular clear hole
        Path2D.Double square = new Path2D.Double();
        square.moveTo(0, 0);
        square.lineTo(10, 0);
        square.lineTo(10, 10);
        square.lineTo(0, 10);
        square.closePath();
        target.drawRegion(square, Polarity.DARK);

        Path2D.Double hole = new Path2D.Double();
        hole.moveTo(3, 2);
        hole.lineTo(7, 2);
        hole.lineTo(5, 7);
        hole.closePath();
        target.drawRegion(hole, Polarity.CLEAR);

        Area area = target.getArea();
        assertFalse("Inside hole should be CLEAR", area.contains(5.0, 4.0));
        assertTrue("Outside hole, inside square", area.contains(1.0, 1.0));
    }

    // ── setTransformation / clearTransformation ───────────────────────────────

    @Test
    public void setTransformation_rotation90_turnsTheRectangleRoundWhereItIsFlashed() {
        // The aperture is rotated round the flash point (the Gerber specification, 4.9.1)
        target.setTransformation(90.0, 1.0, com.varnernet.gerb4j.Mirror.NONE);
        target.drawRectangle(new Point2D.Double(1.0, 0.0), 2.0, 0.5, 0.0, Polarity.DARK);
        target.clearTransformation();

        Area area = target.getArea();
        assertTrue("Turned to stand up at (1,0)", area.contains(1.0, 0.9));
        assertFalse("No longer lying along x", area.contains(1.9, 0.0));
        assertFalse("Not turned round the origin", area.contains(0.0, 1.0));
    }

    @Test
    public void clearTransformation_resetsToIdentity() {
        target.setTransformation(90.0, 2.0, com.varnernet.gerb4j.Mirror.NONE);
        target.clearTransformation();
        // Drawing a circle should now be at its literal position
        target.drawCircle(new Point2D.Double(5, 5), 2.0, 0.0, Polarity.DARK);

        Area area = target.getArea();
        assertTrue("Circle at literal (5,5) after clear", area.contains(5.0, 5.0));
        assertFalse("Not at (0,5) — transform was cleared", area.contains(0.0, 5.0));
    }

    // ── PolarizedShape list ───────────────────────────────────────────────────

    @Test
    public void getShapes_preservesEmissionOrder() {
        target.drawCircle(new Point2D.Double(0, 0), 1.0, 0.0, Polarity.DARK);
        target.drawCircle(new Point2D.Double(5, 5), 1.0, 0.0, Polarity.CLEAR);
        target.drawCircle(new Point2D.Double(10, 0), 1.0, 0.0, Polarity.DARK);

        var shapes = target.getShapes();
        assertEquals("Three shapes emitted", 3, shapes.size());
        assertEquals(Polarity.DARK, shapes.get(0).polarity());
        assertEquals(Polarity.CLEAR, shapes.get(1).polarity());
        assertEquals(Polarity.DARK, shapes.get(2).polarity());
    }

    @Test
    public void getShapes_shapeBoundsMatchDrawnShape() {
        target.drawCircle(new Point2D.Double(5, 5), 4.0, 0.0, Polarity.DARK);
        var shapes = target.getShapes();
        assertEquals(1, shapes.size());
        Rectangle2D bounds = shapes.get(0).shape().getBounds2D();
        assertEquals("x min ~ 3", 3.0, bounds.getMinX(), 0.01);
        assertEquals("x max ~ 7", 7.0, bounds.getMaxX(), 0.01);
        assertEquals("y min ~ 3", 3.0, bounds.getMinY(), 0.01);
        assertEquals("y max ~ 7", 7.0, bounds.getMaxY(), 0.01);
    }

    // ── getArea returns defensive copy ────────────────────────────────────────

    @Test
    public void getArea_returnsDefensiveCopy() {
        target.drawCircle(new Point2D.Double(5, 5), 2.0, 0.0, Polarity.DARK);
        Area first = target.getArea();
        Area second = target.getArea();
        assertNotSame("getArea() should return a new object each time", first, second);
        assertTrue("Both copies should contain same point", first.contains(5.0, 5.0));
        assertTrue("Both copies should contain same point", second.contains(5.0, 5.0));

        // Modifying one copy should not affect the other
        first.subtract(new Area(new java.awt.geom.Ellipse2D.Double(4, 4, 2, 2)));
        assertTrue("Second copy still intact", second.contains(5.0, 5.0));
    }

    // ── basePolarity constructor ──────────────────────────────────────────────

    @Test
    public void basePolarityConstructor_clearBase_addsClear() {
        // With CLEAR as base polarity, CLEAR operations add material
        AreaTarget clearBase = new AreaTarget(Polarity.CLEAR);
        clearBase.drawCircle(new Point2D.Double(5, 5), 4.0, 0.0, Polarity.CLEAR);
        clearBase.drawCircle(new Point2D.Double(5, 5), 2.0, 0.0, Polarity.DARK);

        Area area = clearBase.getArea();
        // CLEAR added outer ring, DARK subtracted inner disc
        assertTrue("Outer ring area present", area.contains(6.5, 5.0));
        assertFalse("Inner disc subtracted", area.contains(5.0, 5.0));
    }

    // ── Stroke width edge-case: zero width ───────────────────────────────────

    @Test
    public void drawPath_zeroStrokeWidth_fallsBackToMinimum() {
        // CircleAperture with no hole and diameter 0 — stroke width = 0
        CircleAperture aperture = new CircleAperture("D10", "0", "0");
        Path2D.Double path = new Path2D.Double();
        path.moveTo(0, 5);
        path.lineTo(10, 5);
        // Should not throw — falls back to 0.001 minimum stroke width
        target.drawPath(path, aperture, Polarity.DARK);
    }
}
