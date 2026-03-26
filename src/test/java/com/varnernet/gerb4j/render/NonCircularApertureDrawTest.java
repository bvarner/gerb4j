package com.varnernet.gerb4j.render;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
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
 * Tests for D01 linear draws with non-circular apertures (§4.8.4).
 *
 * <p>Verifies that:</p>
 * <ul>
 *   <li>Rectangle apertures report a non-zero stroke width</li>
 *   <li>Obround apertures report a non-zero stroke width</li>
 *   <li>Rectangle aperture D01 draws produce square ends (not round)</li>
 *   <li>Rectangle aperture D01 draws have the correct width</li>
 * </ul>
 */
public class NonCircularApertureDrawTest {

    private BufferedImage testImage;
    private Graphics2D g2d;
    private Graphics2DTarget target;

    @Before
    public void setUp() {
        testImage = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        g2d = testImage.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, 200, 200);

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

    // ── Aperture stroke width tests ──────────────────────────────────────────

    @Test
    public void rectangleApertureStrokeWidth() {
        RectangleAperture rect = new RectangleAperture("D10", "2.0", "1.0", null);
        assertTrue("Rectangle aperture getStrokeWidth() should be > 0",
                rect.getStrokeWidth() > 0);
        assertEquals("Stroke width should be min(xSize, ySize)",
                1.0, rect.getStrokeWidth(), 1e-9);
    }

    @Test
    public void rectangleApertureStrokeWidthSquare() {
        RectangleAperture rect = new RectangleAperture("D10", "3.0", "3.0", null);
        assertEquals("Square rectangle stroke width should be 3.0",
                3.0, rect.getStrokeWidth(), 1e-9);
    }

    @Test
    public void obroundApertureStrokeWidth() {
        ObroundAperture ob = new ObroundAperture("D10", "2.0", "1.0", null);
        assertTrue("Obround aperture getStrokeWidth() should be > 0",
                ob.getStrokeWidth() > 0);
        assertEquals("Stroke width should be min(xSize, ySize)",
                1.0, ob.getStrokeWidth(), 1e-9);
    }

    // ── Rectangle aperture D01 rendering: square ends ────────────────────────

    @Test
    public void rectangleAperture_D01_horizontalLine_squareEnds() {
        // Draw a horizontal line from (40, 100) to (160, 100) with a 20-wide
        // rectangle aperture (20x20 square).  With round caps (old behaviour),
        // a pixel at (30, 100) — 10 px before the start — would be painted.
        // With square ends, (30, 100) should be white and (40, 100) should be black.
        RectangleAperture rect = new RectangleAperture("D10", "20", "20", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(40, 100);
        path.lineTo(160, 100);

        target.drawPath(path, rect, Polarity.DARK);
        flushGraphics();

        // Centre of the stroke
        assertEquals("Centre of line should be black",
                Color.BLACK.getRGB(), testImage.getRGB(100, 100));

        // Just before the start — should be white with square caps
        assertEquals("Pixel 10 px before line start should be white (no round cap overshoot)",
                Color.WHITE.getRGB(), testImage.getRGB(29, 100));

        // At the start — should be black
        assertEquals("Pixel at line start should be black",
                Color.BLACK.getRGB(), testImage.getRGB(41, 100));

        // Just past the end — should be white with square caps
        assertEquals("Pixel 10 px after line end should be white (no round cap overshoot)",
                Color.WHITE.getRGB(), testImage.getRGB(170, 100));
    }

    @Test
    public void rectangleAperture_D01_verticalLine_correctWidth() {
        // Draw a vertical line from (100, 30) to (100, 170) with a 20x10 rect aperture.
        // Per Gerber spec §4.8.4, the full rectangle cross-section (20 wide, 10 high) is
        // swept along the path.  The horizontal extent is ±10 (half of xSize=20).
        RectangleAperture rect = new RectangleAperture("D10", "20", "10", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(100, 30);
        path.lineTo(100, 170);

        target.drawPath(path, rect, Polarity.DARK);
        flushGraphics();

        // Inside the swept width (±9 from centre, well within ±10)
        assertEquals("Pixel 9 px left of line should be black",
                Color.BLACK.getRGB(), testImage.getRGB(91, 100));
        assertEquals("Pixel 9 px right of line should be black",
                Color.BLACK.getRGB(), testImage.getRGB(109, 100));

        // Outside the swept width (±11 from centre, beyond ±10)
        assertEquals("Pixel 11 px left of line should be white",
                Color.WHITE.getRGB(), testImage.getRGB(89, 100));
        assertEquals("Pixel 11 px right of line should be white",
                Color.WHITE.getRGB(), testImage.getRGB(111, 100));
    }

    // ── Circle aperture D01 still uses round caps ────────────────────────────

    @Test
    public void circleAperture_D01_stillRoundCaps() {
        // Ensure we haven't broken circular aperture D01 — it should still have round caps.
        // Draw horizontal line from (50, 100) to (150, 100) with 20-diameter circle.
        // With round caps, pixel at (40, 100) should be black (10 px overshoot = radius).
        CircleAperture circle = new CircleAperture("D10", "20", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(50, 100);
        path.lineTo(150, 100);

        target.drawPath(path, circle, Polarity.DARK);
        flushGraphics();

        assertEquals("Centre should be black",
                Color.BLACK.getRGB(), testImage.getRGB(100, 100));

        // Round cap extends radius beyond the endpoint
        assertEquals("Pixel at 40 (start - 10) should be black with round cap",
                Color.BLACK.getRGB(), testImage.getRGB(41, 100));
    }

    // ── Obround aperture D01 ─────────────────────────────────────────────────

    @Test
    public void obroundAperture_D01_roundCaps() {
        // Obround aperture D01 uses round caps (stadium cross-section has rounded ends).
        ObroundAperture ob = new ObroundAperture("D10", "20", "10", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(50, 100);
        path.lineTo(150, 100);

        target.drawPath(path, ob, Polarity.DARK);
        flushGraphics();

        assertEquals("Centre should be black",
                Color.BLACK.getRGB(), testImage.getRGB(100, 100));

        // Stroke width = min(20, 10) = 10, so ±4 from centre should be black
        assertEquals("Pixel 4 px above line should be black",
                Color.BLACK.getRGB(), testImage.getRGB(100, 96));
    }
}

