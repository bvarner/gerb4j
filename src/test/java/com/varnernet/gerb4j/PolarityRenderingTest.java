package com.varnernet.gerb4j;

import static org.junit.Assert.*;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

import org.junit.BeforeClass;
import org.junit.Test;

import com.varnernet.gerb4j.render.Graphics2DTarget;

/**
 * Unit tests for polarity (flashing) rendering behavior.
 * 
 * Tests that polarity rendering matches the Ucamco specification:
 * - DARK polarity: Renders shapes in the dark color (adds material)
 * - CLEAR polarity: Renders shapes in the clear color (removes material)
 * - Background: Default unexposed/clear area
 * 
 * Reference: Ucamco Gerber X2/X3 Format Specification, Section 2.4.1 (Load Polarity)
 */
public class PolarityRenderingTest {
    
    private static final String OUTPUT_DIR = "target/surefire-reports/polarity-tests";
    
    @BeforeClass
    public static void setUpClass() throws IOException {
        java.nio.file.Files.createDirectories(java.nio.file.Paths.get(OUTPUT_DIR));
    }
    
    /**
     * Test that DARK polarity renders shapes in the dark color (black).
     * 
     * According to Ucamco specification:
     * - DARK polarity represents areas that will be exposed/added to the board
     * - These areas should render in the dark color (typically black)
     */
    @Test
    public void testDarkPolarityRendering() throws IOException {
        int width = 400;
        int height = 400;
        BufferedImage image = createWhiteCanvas(width, height);
        Graphics2D g2d = image.createGraphics();
        
        Graphics2DTarget target = new Graphics2DTarget(
            g2d, 
            10.0,  // scale: 10 pixels per unit
            Color.BLACK,  // dark color
            Color.WHITE   // clear color
        );
        
        // Draw a circle with DARK polarity
        Point2D center = new Point2D.Double(20, 20);
        target.drawCircle(center, 10, 0.0, Polarity.DARK);

        g2d.dispose();
        
        // Verify that the circle area is rendered in black (dark color)
        // Check a few pixels within the circle
        int circlePixelCount = 0;
        for (int x = 150; x < 250; x++) {
            for (int y = 150; y < 250; y++) {
                int rgb = image.getRGB(x, y);
                // Check if pixel is close to black
                if (rgb == Color.BLACK.getRGB()) {
                    circlePixelCount++;
                }
            }
        }
        
        assertTrue("DARK polarity should render shapes in black color", circlePixelCount > 0);
        
        // Save for visual inspection
        ImageIO.write(image, "PNG", new File(OUTPUT_DIR, "dark_polarity_test.png"));
    }
    
    /**
     * Test that CLEAR polarity renders shapes in the clear color (white).
     * 
     * According to Ucamco specification:
     * - CLEAR polarity represents areas that will be cleared/removed from the board
     * - These areas should render in the clear color (typically white)
     * - This effectively "erases" previously drawn areas
     */
    @Test
    public void testClearPolarityRendering() throws IOException {
        int width = 400;
        int height = 400;
        BufferedImage image = createWhiteCanvas(width, height);
        Graphics2D g2d = image.createGraphics();
        
        // First, fill the canvas with a dark area
        g2d.setColor(Color.BLACK);
        g2d.fillRect(0, 0, width, height);
        
        Graphics2DTarget target = new Graphics2DTarget(
            g2d,
            10.0,  // scale: 10 pixels per unit
            Color.BLACK,   // dark color
            Color.WHITE    // clear color
        );
        
        // Draw a circle with CLEAR polarity - this should appear as white on the black background
        Point2D center = new Point2D.Double(20, 20);
        target.drawCircle(center, 10, 0.0, Polarity.CLEAR);

        g2d.dispose();
        
        // Verify that the circle area is rendered in white (clear color)
        int clearPixelCount = 0;
        for (int x = 150; x < 250; x++) {
            for (int y = 150; y < 250; y++) {
                int rgb = image.getRGB(x, y);
                // Check if pixel is close to white
                if (rgb == Color.WHITE.getRGB()) {
                    clearPixelCount++;
                }
            }
        }
        
        assertTrue("CLEAR polarity should render shapes in white (clear) color", clearPixelCount > 0);
        
        // Save for visual inspection
        ImageIO.write(image, "PNG", new File(OUTPUT_DIR, "clear_polarity_test.png"));
    }
    
    /**
     * Test that regions (G36/G37) respect polarity settings.
     * 
     * According to Ucamco specification:
     * - A region is defined between G36 (region start) and G37 (region end)
     * - The region inherits the current polarity setting
     * - DARK polarity regions add material
     * - CLEAR polarity regions remove material
     */
    @Test
    public void testRegionPolarityDark() throws IOException {
        int width = 400;
        int height = 400;
        BufferedImage image = createWhiteCanvas(width, height);
        Graphics2D g2d = image.createGraphics();
        
        Graphics2DTarget target = new Graphics2DTarget(
            g2d,
            5.0,   // scale: 5 pixels per unit
            Color.BLACK,   // dark color
            Color.WHITE    // clear color
        );
        
        // Create a rectangular region with DARK polarity
        Path2D.Double regionPath = new Path2D.Double();
        regionPath.moveTo(10, 10);
        regionPath.lineTo(30, 10);
        regionPath.lineTo(30, 30);
        regionPath.lineTo(10, 30);
        regionPath.closePath();
        
        target.drawRegion(regionPath, Polarity.DARK);
        
        g2d.dispose();
        
        // Verify that the region is rendered in black
        int regionPixelCount = 0;
        for (int x = 50; x < 150; x++) {
            for (int y = 50; y < 150; y++) {
                int rgb = image.getRGB(x, y);
                if (rgb == Color.BLACK.getRGB()) {
                    regionPixelCount++;
                }
            }
        }
        
        assertTrue("DARK polarity regions should render in black", regionPixelCount > 0);
        
        // Save for visual inspection
        ImageIO.write(image, "PNG", new File(OUTPUT_DIR, "region_dark_polarity_test.png"));
    }
    
    /**
     * Test that regions with CLEAR polarity render in the clear color.
     * 
     * This demonstrates the "flashing" behavior where CLEAR polarity creates
     * transparent/open areas in otherwise filled regions.
     */
    @Test
    public void testRegionPolarityClear() throws IOException {
        int width = 400;
        int height = 400;
        BufferedImage image = createWhiteCanvas(width, height);
        Graphics2D g2d = image.createGraphics();
        
        // Fill with dark background first
        g2d.setColor(Color.BLACK);
        g2d.fillRect(0, 0, width, height);
        
        Graphics2DTarget target = new Graphics2DTarget(
            g2d,
            5.0,   // scale: 5 pixels per unit
            Color.BLACK,   // dark color
            Color.WHITE    // clear color
        );
        
        // Create a rectangular region with CLEAR polarity
        // This will "cut out" or "clear" an area from the black background
        Path2D.Double regionPath = new Path2D.Double();
        regionPath.moveTo(10, 10);
        regionPath.lineTo(30, 10);
        regionPath.lineTo(30, 30);
        regionPath.lineTo(10, 30);
        regionPath.closePath();
        
        target.drawRegion(regionPath, Polarity.CLEAR);
        
        g2d.dispose();
        
        // Verify that the region is rendered in white
        int regionPixelCount = 0;
        for (int x = 50; x < 150; x++) {
            for (int y = 50; y < 150; y++) {
                int rgb = image.getRGB(x, y);
                if (rgb == Color.WHITE.getRGB()) {
                    regionPixelCount++;
                }
            }
        }
        
        assertTrue("CLEAR polarity regions should render in white (clear)", regionPixelCount > 0);
        
        // Save for visual inspection
        ImageIO.write(image, "PNG", new File(OUTPUT_DIR, "region_clear_polarity_test.png"));
    }
    
    /**
     * Test mixed polarity rendering (both DARK and CLEAR in same image).
     * 
     * This matches the real-world use case in the Ucamco example file 2-13-2:
     * - Shapes drawn with DARK polarity (exposed areas)
     * - A region drawn with CLEAR polarity (clear areas within exposed regions)
     * - Then more DARK polarity shapes (additional exposed areas)
     */
    @Test
    public void testMixedPolarityRendering() throws IOException {
        int width = 500;
        int height = 500;
        BufferedImage image = createWhiteCanvas(width, height);
        Graphics2D g2d = image.createGraphics();
        
        Graphics2DTarget target = new Graphics2DTarget(
            g2d,
            5.0,   // scale: 5 pixels per unit
            Color.BLACK,   // dark color
            Color.WHITE    // clear color
        );
        
        // Step 1: Draw a large DARK region (exposed background)
        Path2D.Double darkRegion = new Path2D.Double();
        darkRegion.moveTo(5, 20);
        darkRegion.lineTo(37.5, 20);
        darkRegion.lineTo(37.5, 37.5);
        darkRegion.lineTo(5, 37.5);
        darkRegion.closePath();
        target.drawRegion(darkRegion, Polarity.DARK);
        
        // Step 2: Draw a CLEAR region inside the DARK region (cut-out area)
        Path2D.Double clearRegion = new Path2D.Double();
        clearRegion.moveTo(10, 25);
        clearRegion.lineTo(30, 25);
        clearRegion.lineTo(30, 32.5);
        clearRegion.lineTo(10, 32.5);
        clearRegion.closePath();
        target.drawRegion(clearRegion, Polarity.CLEAR);
        
        // Step 3: Draw DARK apertures (circles) back on top
        target.drawCircle(new Point2D.Double(15, 28.75), 0.6, 0.0, Polarity.DARK);
        target.drawCircle(new Point2D.Double(20, 28.75), 0.6, 0.0, Polarity.DARK);
        
        g2d.dispose();
        
        // Verify the layered rendering:
        // - The overall region should have black pixels (DARK polarity)
        // - The cut-out area should have white pixels (CLEAR polarity)
        // - The circles should have black pixels (DARK polarity)
        
        int blackPixelCount = 0;
        int whitePixelCount = 0;
        
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int rgb = image.getRGB(x, y);
                if (rgb == Color.BLACK.getRGB()) {
                    blackPixelCount++;
                } else if (rgb == Color.WHITE.getRGB()) {
                    whitePixelCount++;
                }
            }
        }
        
        assertTrue("Mixed polarity image should have both DARK (black) and CLEAR (white) areas",
                   blackPixelCount > 0 && whitePixelCount > 0);
        
        // Save for visual inspection
        ImageIO.write(image, "PNG", new File(OUTPUT_DIR, "mixed_polarity_test.png"));
    }
    
    /**
     * Helper method to create a white canvas (represents unexposed/clear substrate).
     */
    private BufferedImage createWhiteCanvas(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return image;
    }
}
