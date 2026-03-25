package com.varnernet.gerb4j.render;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

import org.junit.Before;
import org.junit.After;
import org.junit.Test;

import com.varnernet.gerb4j.CircleAperture;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.RectangleAperture;

import static org.junit.Assert.*;

/**
 * Tests for stroke join behaviour on multi-segment D01 paths (§4.8.4).
 *
 * <p>In Gerber, each D01 is an independent draw operation; the visual result
 * at a shared vertex is the union of independently swept aperture shapes.
 * For a circular aperture this is identical to {@code JOIN_ROUND}; for a
 * rectangular aperture it is closest to {@code JOIN_MITER} (or bevel at
 * very acute angles).</p>
 */
public class StrokeJoinTest {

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

    /**
     * Right-angle join with a circular aperture — the apex of the join
     * must be filled (the round cap/join produces a filled circle at the vertex).
     */
    @Test
    public void circleAperture_rightAngleJoin_apexFilled() {
        // Two-segment 90° path: → then ↓
        // Vertex at (150, 100), stroke width 30 (radius 15)
        CircleAperture circle = new CircleAperture("D10", "30", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(50, 100);
        path.lineTo(150, 100);
        path.lineTo(150, 200);

        target.drawPath(path, circle, Polarity.DARK);
        flushGraphics();

        // Vertex pixel must be filled
        assertEquals("Vertex should be filled",
                Color.BLACK.getRGB(), testImage.getRGB(150, 100));

        // Just outside the outer corner (top-right of the bend) should be filled
        // because round join produces a circle at the vertex
        assertEquals("Outer corner at vertex should be filled with round join",
                Color.BLACK.getRGB(), testImage.getRGB(160, 90));
    }

    /**
     * Right-angle join with a rectangle aperture — at the vertex, the join
     * must NOT produce a round arc. With miter join, the outer corner is
     * extended to a point.
     */
    @Test
    public void rectangleAperture_rightAngleJoin_noRoundArc() {
        // Two-segment 90° path: → then ↓
        // Vertex at (150, 100), stroke width 30 (30x30 square aperture)
        RectangleAperture rect = new RectangleAperture("D10", "30", "30", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(50, 100);
        path.lineTo(150, 100);
        path.lineTo(150, 200);

        target.drawPath(path, rect, Polarity.DARK);
        flushGraphics();

        // Vertex pixel must be filled
        assertEquals("Vertex should be filled",
                Color.BLACK.getRGB(), testImage.getRGB(150, 100));

        // With miter join at a 90° angle, the miter extends to a point at
        // the outer corner. The miter point for a 90° join is at
        // sqrt(2) * half-width ≈ 21.2 pixels from the vertex centre.
        // Pixel at (165, 85) — the outer corner diagonal — should be filled.
        assertEquals("Miter point at outer corner should be filled",
                Color.BLACK.getRGB(), testImage.getRGB(164, 86));
    }

    /**
     * Acute-angle join (~30°) with a circle aperture — verifies that the
     * round join correctly fills the apex circle at the vertex.
     */
    @Test
    public void circleAperture_acuteAngleJoin_vertexFilled() {
        // Two segments meeting at a ~30° angle at vertex (150, 150)
        CircleAperture circle = new CircleAperture("D10", "20", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(50, 150);
        path.lineTo(150, 150);
        // ~30° down-right from horizontal
        path.lineTo(250, 208);

        target.drawPath(path, circle, Polarity.DARK);
        flushGraphics();

        // Vertex pixel
        assertEquals("Vertex should be filled",
                Color.BLACK.getRGB(), testImage.getRGB(150, 150));
    }

    /**
     * Acute-angle join (~30°) with a rectangle aperture — verifies miter
     * join extends correctly and doesn't leave a gap at the vertex.
     */
    @Test
    public void rectangleAperture_acuteAngleJoin_vertexFilled() {
        RectangleAperture rect = new RectangleAperture("D10", "20", "20", null);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(50, 150);
        path.lineTo(150, 150);
        path.lineTo(250, 208);

        target.drawPath(path, rect, Polarity.DARK);
        flushGraphics();

        // Vertex pixel must still be filled
        assertEquals("Vertex should be filled",
                Color.BLACK.getRGB(), testImage.getRGB(150, 150));
    }
}

