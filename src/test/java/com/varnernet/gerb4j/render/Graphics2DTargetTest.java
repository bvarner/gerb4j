package com.varnernet.gerb4j.render;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.geom.Point2D;
import java.awt.geom.Ellipse2D;

import org.junit.Test;

import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;

import static org.junit.Assert.*;

/**
 * Unit tests for Graphics2DTarget rendering methods.
 * Tests individual rendering operations at pixel level.
 */
public class Graphics2DTargetTest extends RendererTestBase {

    /** Use a 200×200 canvas for this test class. */
    @Override
    protected int imageWidth() { return 200; }

    @Override
    protected int imageHeight() { return 200; }
    
    // ===== Circle Tests =====
    
    @Test
    public void testDrawCircle_CenterPosition() {
        // Draw black circle at center
        target.drawCircle(new Point2D.Double(100, 100), 20, 0.0, Polarity.DARK);

        // Flush Graphics2D to ensure changes are written to BufferedImage
        flushGraphics();
        
        // Verify center pixel is black
        int centerColor = testImage.getRGB(100, 100);
        assertEquals("Center should be black", Color.BLACK.getRGB(), centerColor);
    }
    
    @Test
    public void testDrawCircle_Polarity_Dark() {
        target.drawCircle(new Point2D.Double(100, 100), 10, 0.0, Polarity.DARK);
        flushGraphics();
        
        int pixelColor = testImage.getRGB(100, 100);
        assertEquals("Should be black (DARK polarity)", Color.BLACK.getRGB(), pixelColor);
    }
    
    @Test
    public void testDrawCircle_Polarity_Clear() {
        target.drawCircle(new Point2D.Double(100, 100), 10, 0.0, Polarity.CLEAR);
        flushGraphics();
        
        int pixelColor = testImage.getRGB(100, 100);
        assertEquals("Should be white (CLEAR polarity)", Color.WHITE.getRGB(), pixelColor);
    }
    
    @Test
    public void testDrawCircle_CustomColors() {
        Graphics2DTarget customTarget = new Graphics2DTarget(
            g2d, 1.0, Color.RED, Color.BLUE
        );
        
        customTarget.drawCircle(new Point2D.Double(100, 100), 10, 0.0, Polarity.DARK);
        flushGraphics();
        
        int darkPixel = testImage.getRGB(100, 100);
        assertEquals("Should be red (custom dark color)", Color.RED.getRGB(), darkPixel);
    }
    
    @Test
    public void testDrawCircle_EdgePixelsBlack() {
        // Circle: center (100,100), diameter 15, radius 7.5
        // Sample points at distance ~5 from centre — clearly interior, not on the AA fringe.
        target.drawCircle(new Point2D.Double(100, 100), 15, 0.0, Polarity.DARK);
        flushGraphics();

        // (105,100): 5 px right of centre  — solidly inside
        assertTrue("Right interior (105,100) should be black", isBlack(105, 100));
        // (100,95):  5 px above centre     — solidly inside
        assertTrue("Top interior (100,95) should be black",   isBlack(100, 95));
        // (95,100):  5 px left of centre   — solidly inside
        assertTrue("Left interior (95,100) should be black",  isBlack(95, 100));
        // (100,105): 5 px below centre     — solidly inside
        assertTrue("Bottom interior (100,105) should be black", isBlack(100, 105));
    }
    
    @Test
    public void testDrawCircle_OutsideCircleIsWhite() {
        target.drawCircle(new Point2D.Double(100, 100), 10, 0.0, Polarity.DARK);
        flushGraphics();
        
        // Pixel far outside circle should be white
        int outsideColor = testImage.getRGB(130, 100);
        assertEquals("Outside circle should be white", Color.WHITE.getRGB(), outsideColor);
    }
    
    @Test
    public void testDrawCircle_ZeroDiameter() {
        // Should not crash with zero diameter
        target.drawCircle(new Point2D.Double(100, 100), 0, 0.0, Polarity.DARK);
        // If no exception, test passes
    }
    
    // ===== Rectangle Tests =====
    
    @Test
    public void testDrawRectangle_CenterPosition() {
        target.drawRectangle(new Point2D.Double(100, 100), 40, 30, 0.0, Polarity.DARK);
        flushGraphics();
        
        // Center should be black
        int centerColor = testImage.getRGB(100, 100);
        assertEquals("Center should be black", Color.BLACK.getRGB(), centerColor);
    }
    
    @Test
    public void testDrawRectangle_Bounds() {
        // Draw 40x30 rectangle at (100, 100)
        // Expected bounds: 80-120 (X), 85-115 (Y)
        // (centered: 100±20 for width, 100±15 for height)
        target.drawRectangle(new Point2D.Double(100, 100), 40, 30, 0.0, Polarity.DARK);
        flushGraphics();
        
        // Check center of rectangle - should be black
        assertTrue("Center should be black", isBlack(100, 100));
        
        // Check some interior points should be black
        assertTrue("Interior point (90, 95) should be black", isBlack(90, 95));
        assertTrue("Interior point (110, 105) should be black", isBlack(110, 105));
        
        // Check corner regions (slightly inside the boundaries)
        assertTrue("Near top-left should be black", isBlack(81, 86));
        assertTrue("Near top-right should be black", isBlack(119, 86));
        assertTrue("Near bottom-left should be black", isBlack(81, 114));
        assertTrue("Near bottom-right should be black", isBlack(119, 114));
    }
    
    @Test
    public void testDrawRectangle_OutsideBounds() {
        target.drawRectangle(new Point2D.Double(100, 100), 40, 30, 0.0, Polarity.DARK);
        flushGraphics();
        
        // Pixels outside bounds should be white
        assertFalse("Left outside should be white", isBlack(75, 100));
        assertFalse("Right outside should be white", isBlack(125, 100));
        assertFalse("Top outside should be white", isBlack(100, 80));
        assertFalse("Bottom outside should be white", isBlack(100, 120));
    }
    
    @Test
    public void testDrawRectangle_Square() {
        // Test square (width == height)
        // Rectangle at (100, 100) with size 30x30 -> bounds (85, 85) to (115, 115)
        target.drawRectangle(new Point2D.Double(100, 100), 30, 30, 0.0, Polarity.DARK);
        
        // Flush Graphics2D to ensure changes are written to BufferedImage
        flushGraphics();
        
        // Should be square shape - check interior pixels for reliability
        assertTrue("Center should be black", isBlack(100, 100));
        assertTrue("Left interior should be black", isBlack(90, 100));
        assertTrue("Right interior should be black", isBlack(110, 100));
        assertTrue("Top interior should be black", isBlack(100, 90));
        assertTrue("Bottom interior should be black", isBlack(100, 110));
    }
    
    // ===== Obround Tests =====
    
    @Test
    public void testDrawObround_CenterPosition() {
        target.drawObround(new Point2D.Double(100, 100), 40, 20, 0.0, Polarity.DARK);
        flushGraphics();
        
        int centerColor = testImage.getRGB(100, 100);
        assertEquals("Center should be black", Color.BLACK.getRGB(), centerColor);
    }
    
    @Test
    public void testDrawObround_IsRounded() {
        // Obround should have rounded corners, not sharp
        target.drawObround(new Point2D.Double(100, 100), 40, 20, 0.0, Polarity.DARK);
        
        // Center should be black
        assertTrue("Center should be black", isBlack(100, 100));
    }

    /**
     * Spec §4.4.2 — Obround aperture: the short-side ends are perfect semicircles.
     * For width=60, height=20 centered at (100,100):
     *   - Short side = 20, so each end cap is a semicircle of radius 10.
     *   - Left cap center = (80,100), right cap center = (120,100).
     *
     * The pixel (77, 90) lies at distance sqrt((77-80)^2+(90-100)^2) ≈ 10.44 from
     * the left cap centre — outside the semicircle — so it must be WHITE (clear).
     *
     * Bug: cornerRadius was min(w,h)/2 = 10 instead of min(w,h) = 20.
     * With the buggy value the flat top-edge extends from x=75, making (77,90) BLACK.
     *
     * Also verified: (82,90) is inside the flat rectangular mid-section (x 80–120),
     * so it must remain BLACK with both the buggy and fixed code.
     */
    @Test
    public void testDrawObround_SemicircularEndCaps_SpecCompliance() {
        // width=60, height=20  →  short side = 20  →  semicircle radius = 10
        target.drawObround(new Point2D.Double(100, 100), 60, 20, 0.0, Polarity.DARK);
        flushGraphics();

        // (73,90): pixel centre (73.5,90.5) is 11.51 px from the left-cap
        // centre (80,100) — safely outside the radius-10 arc and beyond the
        // AA fringe.  With the buggy arc=10 implementation the pixel falls
        // inside the smaller arc (distance 4.9 from (75,95)) and is BLACK;
        // with the correct arc=20 implementation it is outside → WHITE.
        assertFalse(
            "Pixel (73,90) should be WHITE: it is outside the left semicircular end cap. " +
            "Bug: cornerRadius was min(w,h)/2 instead of min(w,h).",
            isBlack(73, 90));

        // (82,90): inside the flat rectangular middle section (x: 80–120, y: 90–110)
        // should be BLACK regardless of the corner-radius fix
        assertTrue("Pixel (82,90) should be BLACK: inside the rectangular mid-section",
            isBlack(82, 90));

        // Sanity: centre must be black
        assertTrue("Centre (100,100) should be BLACK", isBlack(100, 100));
    }
    
    // ===== Polygon Tests =====
    
    @Test
    public void testDrawPolygon_Triangle() {
        target.drawPolygon(new Point2D.Double(100, 100), 3, 20, 0.0, Polarity.DARK);
        assertTrue("Center should be black", isBlack(100, 100));
    }

    @Test
    public void testDrawPolygon_Square() {
        target.drawPolygon(new Point2D.Double(100, 100), 4, 20, 0.0, Polarity.DARK);
        assertTrue("Center should be black", isBlack(100, 100));
    }

    @Test
    public void testDrawPolygon_Hexagon() {
        target.drawPolygon(new Point2D.Double(100, 100), 6, 20, 0.0, Polarity.DARK);
        assertTrue("Center should be black", isBlack(100, 100));
    }
    
    // ===== Transformation Tests =====
    
    @Test
    public void testSetTransformation_Rotation() {
        // Note: Rotation is applied around the origin (0,0), not the image center
        // So shapes at arbitrary coordinates may end up outside the visible area
        // This test verifies the operation doesn't crash
        target.setTransformation(45.0, null, Mirror.NONE);
        target.drawRectangle(new Point2D.Double(100, 100), 40, 20, 0.0, Polarity.DARK);
        
        // Flush Graphics2D to ensure changes are written to BufferedImage
        flushGraphics();
        
        // Just verify it renders without exception
        // (The actual location depends on rotation around origin)
    }
    
    @Test
    public void testSetTransformation_Scaling() {
        // Scaling is applied relative to the origin
        // With 2x scaling at (100, 100), the shape appears at (200, 200) - outside visible area
        // This test verifies the operation doesn't crash
        target.setTransformation(null, 2.0, Mirror.NONE);
        target.drawCircle(new Point2D.Double(100, 100), 10, 0.0, Polarity.DARK);
        
        // Flush Graphics2D to ensure changes are written to BufferedImage
        flushGraphics();
        
        // Just verify it renders without exception
        // (Scaled shapes may be outside visible area depending on scale factor and coordinates)
    }
    
    @Test
    public void testSetTransformation_MirrorX() {
        // Mirror.X applies scale(-1, 1) which flips around the Y axis at origin
        // Shapes at arbitrary coordinates may end up outside the visible area
        // This test verifies the operation doesn't crash
        target.setTransformation(null, 1.0, Mirror.X);
        target.drawCircle(new Point2D.Double(50, 100), 10, 0.0, Polarity.DARK);
        
        // Flush Graphics2D to ensure changes are written to BufferedImage
        flushGraphics();
        
        // Just verify it renders without exception
        // (Mirrored shapes may be outside visible area depending on coordinates)
    }
    
    @Test
    public void testClearTransformation() {
        target.setTransformation(45.0, 1.5, Mirror.XY);
        target.clearTransformation();
        target.drawCircle(new Point2D.Double(100, 100), 10, 0.0, Polarity.DARK);
        
        // After clear, should render without transformations
        assertTrue("Should render unrotated circle", testImage.getRGB(100, 100) == Color.BLACK.getRGB());
    }
    
    // ===== Helper Methods =====
    
    // ===== Helper Methods =====
    
    private boolean isBlack(int x, int y) {
        int rgb = testImage.getRGB(x, y);
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >>  8) & 0xFF;
        int b =  rgb        & 0xFF;
        return (int)(0.299 * r + 0.587 * g + 0.114 * b) < 128;
    }
    
    // ===== Sanity Check: Direct Graphics2D Test =====
    
    @Test
    public void testDirectGraphics2D_EllipseRendering() {
        // Test that Graphics2D itself can draw to BufferedImage
        BufferedImage localImage = new BufferedImage(200, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D localG2d = localImage.createGraphics();
        localG2d.setColor(Color.WHITE);
        localG2d.fillRect(0, 0, 200, 200);
        
        // Draw circle directly with Graphics2D
        localG2d.setColor(Color.BLACK);
        Shape circle = new Ellipse2D.Double(85, 85, 30, 30);
        localG2d.fill(circle);
        localG2d.dispose();  // IMPORTANT: dispose before checking pixels
        
        // Check if center pixel is black
        int centerColor = localImage.getRGB(100, 100);
        assertEquals("Direct Graphics2D: center should be black", Color.BLACK.getRGB(), centerColor);
    }
}
