package com.varnernet.gerb4j.render;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

import org.junit.Before;
import org.junit.After;
import org.junit.Test;

import com.varnernet.gerb4j.CircleAperture;
import com.varnernet.gerb4j.ObroundAperture;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.RectangleAperture;

import static org.junit.Assert.*;

/**
 * Tests for the swept-region rendering of D01 linear draws with
 * non-circular apertures (Gerber spec §4.8.4).
 *
 * <p>Verifies that each D01 line segment produces the Minkowski sum of
 * the aperture cross-section and the line segment — the "fully correct
 * solution" described in SPEC_COMPLIANCE.md §2.3.</p>
 */
public class SweptRegionRenderingTest {

    private BufferedImage testImage;
    private Graphics2D g2d;
    private Graphics2DTarget target;

    @Before
    public void setUp() {
        testImage = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
        g2d = testImage.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, 300, 300);
        target = new Graphics2DTarget(g2d, 1.0, Color.BLACK, Color.WHITE);
    }

    @After
    public void tearDown() {
        if (g2d != null) {
            g2d.dispose();
            g2d = null;
        }
    }

    private void flushGraphics() {
        if (g2d != null) {
            g2d.dispose();
            g2d = null;
        }
    }

    // ── getApertureShape() ──────────────────────────────────────────────────

    @Test
    public void circleAperture_returnsNull() {
        CircleAperture c = new CircleAperture("D10", "1.0", null);
        assertNull("CircleAperture should return null (use BasicStroke fallback)",
                c.getApertureShape());
    }

    @Test
    public void rectangleAperture_returnsRectangle() {
        RectangleAperture r = new RectangleAperture("D10", "2.0", "1.0", null);
        Shape shape = r.getApertureShape();
        assertNotNull("RectangleAperture should return a non-null shape", shape);
        assertTrue("Shape should be a Rectangle2D", shape instanceof Rectangle2D);
        Rectangle2D rect = (Rectangle2D) shape;
        assertEquals(-1.0, rect.getX(), 1e-9);
        assertEquals(-0.5, rect.getY(), 1e-9);
        assertEquals(2.0, rect.getWidth(), 1e-9);
        assertEquals(1.0, rect.getHeight(), 1e-9);
    }

    @Test
    public void obroundAperture_returnsRoundRectangle() {
        ObroundAperture o = new ObroundAperture("D10", "2.0", "1.0", null);
        Shape shape = o.getApertureShape();
        assertNotNull("ObroundAperture should return a non-null shape", shape);
        assertTrue("Shape should be a RoundRectangle2D", shape instanceof RoundRectangle2D);
        RoundRectangle2D rr = (RoundRectangle2D) shape;
        assertEquals(-1.0, rr.getX(), 1e-9);
        assertEquals(-0.5, rr.getY(), 1e-9);
        assertEquals(2.0, rr.getWidth(), 1e-9);
        assertEquals(1.0, rr.getHeight(), 1e-9);
        assertEquals(1.0, rr.getArcWidth(), 1e-9);  // min(2,1) = 1
        assertEquals(1.0, rr.getArcHeight(), 1e-9);
    }

    // ── Rectangle swept region: horizontal line ─────────────────────────────

    @Test
    public void rectangle_horizontal_fullWidthSwept() {
        // 30×10 rectangle aperture, horizontal line from (50,150) to (250,150).
        // The aperture is centred on each point, so the swept region extends:
        //   X: from 50-15=35 to 250+15=265
        //   Y: from 150-5=145 to 150+5=155
        RectangleAperture rect = new RectangleAperture("D10", "30", "10", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(50, 150);
        path.lineTo(250, 150);

        target.drawPath(path, rect, Polarity.DARK);
        flushGraphics();

        // Inside the swept region
        assertEquals("Centre should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 150));
        // At x=36 (just inside the left extension)
        assertEquals("Left extension (aperture overhang) should be black",
                Color.BLACK.getRGB(), testImage.getRGB(36, 150));
        // At x=264 (just inside the right extension)
        assertEquals("Right extension should be black",
                Color.BLACK.getRGB(), testImage.getRGB(264, 150));

        // Outside the swept region
        assertEquals("Beyond left extension should be white",
                Color.WHITE.getRGB(), testImage.getRGB(34, 150));
        assertEquals("Beyond right extension should be white",
                Color.WHITE.getRGB(), testImage.getRGB(266, 150));
        // Top/bottom edges
        assertEquals("Below swept region should be white",
                Color.WHITE.getRGB(), testImage.getRGB(150, 156));
        assertEquals("Above swept region should be white",
                Color.WHITE.getRGB(), testImage.getRGB(150, 144));
    }

    // ── Rectangle swept region: vertical line ───────────────────────────────

    @Test
    public void rectangle_vertical_fullHeightSwept() {
        // 10×30 rectangle aperture, vertical line from (150,50) to (150,250).
        // Swept region extends:
        //   X: from 150-5=145 to 150+5=155
        //   Y: from 50-15=35 to 250+15=265
        RectangleAperture rect = new RectangleAperture("D10", "10", "30", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(150, 50);
        path.lineTo(150, 250);

        target.drawPath(path, rect, Polarity.DARK);
        flushGraphics();

        // Inside the swept region
        assertEquals("Centre should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 150));
        // Top/bottom extensions from aperture height
        assertEquals("Top extension should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 36));
        assertEquals("Bottom extension should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 264));

        // Outside the swept region
        assertEquals("Beyond top should be white",
                Color.WHITE.getRGB(), testImage.getRGB(150, 34));
        assertEquals("Beyond bottom should be white",
                Color.WHITE.getRGB(), testImage.getRGB(150, 266));
    }

    // ── Rectangle swept region: diagonal line ───────────────────────────────

    @Test
    public void rectangle_diagonal_hexagonalSweptRegion() {
        // 20×20 square rectangle aperture, 45° diagonal line from (50,50) to (250,250).
        // At the midpoint (150,150), the swept region extends ±10 in both X and Y.
        // Off-axis from the diagonal, points should be white.
        RectangleAperture rect = new RectangleAperture("D10", "20", "20", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(50, 50);
        path.lineTo(250, 250);

        target.drawPath(path, rect, Polarity.DARK);
        flushGraphics();

        // On the diagonal: should be black
        assertEquals("Midpoint should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 150));

        // Off the diagonal by 10 in X — still within rectangle stamp
        assertEquals("10px right of diagonal at midpoint should be black",
                Color.BLACK.getRGB(), testImage.getRGB(160, 150));
        assertEquals("10px left of diagonal at midpoint should be black",
                Color.BLACK.getRGB(), testImage.getRGB(140, 150));

        // Well off the diagonal — should be white
        assertEquals("20px right of diagonal midpoint should be white",
                Color.WHITE.getRGB(), testImage.getRGB(171, 150));
    }

    // ── Non-square rectangle: asymmetric sweep ──────────────────────────────

    @Test
    public void rectangle_nonSquare_horizontal_fullCrossSectionSwept() {
        // 40×10 rectangle aperture, horizontal line from (100,150) to (200,150).
        // The swept region should extend 20px left/right of the path endpoints
        // (half of xSize=40) and 5px above/below (half of ySize=10).
        //
        // With the OLD BasicStroke approach (strokeWidth=min(40,10)=10, CAP_BUTT):
        //   - Only ±5 horizontal from each endpoint, ±5 vertical
        //   - Pixel at x=85 would be WHITE (wrong per spec)
        //
        // With the correct swept-region approach:
        //   - ±20 horizontal from each endpoint, ±5 vertical
        //   - Pixel at x=81 should be BLACK (inside aperture stamp at x=100)
        RectangleAperture rect = new RectangleAperture("D10", "40", "10", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(100, 150);
        path.lineTo(200, 150);

        target.drawPath(path, rect, Polarity.DARK);
        flushGraphics();

        // Centre
        assertEquals("Centre should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 150));

        // Left extension: aperture at start (100,150) extends to x=80
        assertEquals("20px before start should be black (aperture stamp extends to x=80)",
                Color.BLACK.getRGB(), testImage.getRGB(81, 150));
        // Right extension: aperture at end (200,150) extends to x=220
        assertEquals("20px after end should be black",
                Color.BLACK.getRGB(), testImage.getRGB(219, 150));

        // Beyond the extension
        assertEquals("Beyond left extension should be white",
                Color.WHITE.getRGB(), testImage.getRGB(79, 150));
        assertEquals("Beyond right extension should be white",
                Color.WHITE.getRGB(), testImage.getRGB(221, 150));

        // Vertical extent: ±5 from centre line
        assertEquals("4px above centre should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 146));
        assertEquals("6px above centre should be white",
                Color.WHITE.getRGB(), testImage.getRGB(150, 144));
    }

    // ── Obround swept region ────────────────────────────────────────────────

    @Test
    public void obround_horizontal_fullCrossSectionSwept() {
        // 30×10 obround aperture, horizontal line from (100,150) to (200,150).
        // The obround's bounding box is 30×10, so the horizontal extent is ±15.
        ObroundAperture ob = new ObroundAperture("D10", "30", "10", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(100, 150);
        path.lineTo(200, 150);

        target.drawPath(path, ob, Polarity.DARK);
        flushGraphics();

        // Centre
        assertEquals("Centre should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 150));

        // The obround at start (100,150) extends to approximately x=85
        assertEquals("14px before start should be black (inside obround stamp)",
                Color.BLACK.getRGB(), testImage.getRGB(86, 150));
        // Beyond the bounding box
        assertEquals("16px before start should be white (beyond obround stamp)",
                Color.WHITE.getRGB(), testImage.getRGB(84, 150));
    }

    // ── Multi-segment path ──────────────────────────────────────────────────

    @Test
    public void rectangle_multiSegmentPath_joinsCorrectly() {
        // Two segments forming an L-shape: (50,150)→(150,150)→(150,250)
        // with a 20×20 square rectangle aperture.
        // At the join vertex (150,150), the aperture stamp is included in both
        // segments' swept regions, ensuring no gap.
        RectangleAperture rect = new RectangleAperture("D10", "20", "20", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(50, 150);
        path.lineTo(150, 150);
        path.lineTo(150, 250);

        target.drawPath(path, rect, Polarity.DARK);
        flushGraphics();

        // Joint corner — should be filled
        assertEquals("Joint corner should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 150));

        // Near the joint — all within the aperture stamp at (150,150)
        assertEquals("9px right of joint should be black",
                Color.BLACK.getRGB(), testImage.getRGB(159, 150));
        assertEquals("9px below joint should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 159));
    }

    // ── Convex hull helper ──────────────────────────────────────────────────

    @Test
    public void convexHull_trivialSquare() {
        // 4 points forming a square
        double[][] points = {
                {0, 0}, {10, 0}, {10, 10}, {0, 10}
        };
        Path2D.Double hull = Graphics2DTarget.convexHull(points);
        assertNotNull(hull);

        // The hull should contain the interior point (5, 5)
        assertTrue("Interior point should be inside hull", hull.contains(5, 5));

        // Points outside the hull
        assertFalse("Point outside should not be in hull", hull.contains(11, 5));
        assertFalse("Point outside should not be in hull", hull.contains(-1, 5));
    }

    @Test
    public void convexHull_eightPointsFromSweptRectangle() {
        // Simulate a swept 10×6 rectangle along a horizontal segment
        // from (0,0) to (20,0).
        // Rectangle at P1=(0,0): corners (-5,-3), (5,-3), (5,3), (-5,3)
        // Rectangle at P2=(20,0): corners (15,-3), (25,-3), (25,3), (15,3)
        // Convex hull should be a rectangle from (-5,-3) to (25,3).
        double[][] points = {
                {-5, -3}, {5, -3}, {5, 3}, {-5, 3},
                {15, -3}, {25, -3}, {25, 3}, {15, 3}
        };
        Path2D.Double hull = Graphics2DTarget.convexHull(points);

        assertTrue("(-4, 0) should be inside hull", hull.contains(-4, 0));
        assertTrue("(24, 0) should be inside hull", hull.contains(24, 0));
        assertFalse("(-6, 0) should be outside hull", hull.contains(-6, 0));
        assertFalse("(26, 0) should be outside hull", hull.contains(26, 0));
        assertFalse("(0, 4) should be outside hull", hull.contains(0, 4));
    }

    @Test
    public void convexHull_diagonalSweepProducesHexagon() {
        // Swept 10×6 rectangle along a 45° segment from (0,0) to (20,20).
        // The hull is a hexagon (not a rectangle).
        double[][] points = {
                {-5, -3}, {5, -3}, {5, 3}, {-5, 3},
                {15, 17}, {25, 17}, {25, 23}, {15, 23}
        };
        Path2D.Double hull = Graphics2DTarget.convexHull(points);

        // Points on the diagonal should be inside
        assertTrue("(10, 10) should be inside hull", hull.contains(10, 10));
        // Points far off the diagonal should be outside
        assertFalse("(0, 20) should be outside hull", hull.contains(0, 20));
    }

    // ── Circle aperture D01 unchanged ───────────────────────────────────────

    @Test
    public void circleAperture_D01_usesBasicStrokeFallback() {
        // Ensure circle aperture D01 still works (BasicStroke fallback).
        CircleAperture circle = new CircleAperture("D10", "20", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(50, 150);
        path.lineTo(250, 150);

        target.drawPath(path, circle, Polarity.DARK);
        flushGraphics();

        assertEquals("Centre should be black",
                Color.BLACK.getRGB(), testImage.getRGB(150, 150));

        // Round cap extends beyond endpoint
        assertEquals("Round cap should extend 9px past endpoint",
                Color.BLACK.getRGB(), testImage.getRGB(259, 150));
    }
}

