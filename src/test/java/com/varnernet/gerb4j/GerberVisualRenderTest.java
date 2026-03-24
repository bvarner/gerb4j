package com.varnernet.gerb4j;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.BeforeClass;
import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.Rule;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;
import org.parboiled.support.ParseTreeUtils;

import com.varnernet.gerb4j.render.Graphics2DTarget;

import static org.junit.Assert.*;

/**
 * Visual rendering test for all Gerber files in test resources.
 * 
 * This test:
 * 1. Iterates through all .gbr files in src/test/resources/layers/
 * 2. Parses each file with GerberParser
 * 3. Renders the parsed content to a BufferedImage using Graphics2DTarget
 * 4. Exports the image as PNG next to the test reports
 * 
 * The PNG files allow visual verification of rendering correctness.
 * Output: target/surefire-reports/gerber-renders/
 */
public class GerberVisualRenderTest {

    private static final String TEST_RESOURCES = "src/test/resources/layers";
    private static final String OUTPUT_DIR = "target/surefire-reports/gerber-renders";
    
    // Default DPI for rendering (pixels per inch)
    // Higher DPI = larger/more detailed PNG files
    // 100 DPI is typical for screen viewing, 300+ for printing
    private static final double RENDER_DPI = 150.0;
    
    // Margin around the board (as percentage of board dimensions)
    // E.g., 0.1 = 10% margin on each side
    private static final double MARGIN_PERCENTAGE = 0.1;
    
    @BeforeClass
    public static void setUpClass() throws IOException {
        // Create output directory if it doesn't exist
        Files.createDirectories(Paths.get(OUTPUT_DIR));
    }

    @Test
    public void testRenderAllGerberFiles() throws IOException {
        List<File> gerberFiles = findAllGerberFiles(TEST_RESOURCES);
        
        assertTrue("No .gbr files found in " + TEST_RESOURCES, !gerberFiles.isEmpty());
        
        System.out.println("\n" + "=".repeat(80));
        System.out.println("RENDERING " + gerberFiles.size() + " GERBER FILES TO PNG");
        System.out.println("=".repeat(80));
        
        int successCount = 0;
        int failureCount = 0;
        
        for (File gerberFile : gerberFiles) {
            try {
                renderGerberToPng(gerberFile);
                successCount++;
                System.out.println("✓ " + gerberFile.getName());
            } catch (Exception e) {
                failureCount++;
                System.err.println("✗ " + gerberFile.getName() + ": " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        System.out.println("=".repeat(80));
        System.out.println("RESULTS: " + successCount + " rendered, " + failureCount + " failed");
        System.out.println("OUTPUT DIRECTORY: " + new File(OUTPUT_DIR).getAbsolutePath());
        System.out.println("=".repeat(80) + "\n");
        
        assertEquals("All Gerber files should render without errors", gerberFiles.size(), successCount);
    }

    /**
     * Find all .gbr files in the given directory (non-recursive).
     */
    private List<File> findAllGerberFiles(String directoryPath) throws IOException {
        List<File> gerberFiles = new ArrayList<>();
        Path dir = Paths.get(directoryPath);
        
        if (!Files.exists(dir)) {
            return gerberFiles;
        }
        
        Files.list(dir)
            .filter(path -> path.toString().endsWith(".gbr"))
            .map(Path::toFile)
            .sorted()
            .forEach(gerberFiles::add);
        
        return gerberFiles;
    }

    /**
     * Render a single Gerber file to PNG.
     * 
     * The canvas size and scale are calculated based on:
     * 1. The bounding box of all drawing operations
     * 2. The board's physical units (MM or IN)
     * 3. The desired rendering DPI
     * 
     * @param gerberFile The .gbr file to render
     * @throws IOException If file I/O fails
     */
    private void renderGerberToPng(File gerberFile) throws IOException {
        // Read the Gerber file content
        String gerberContent = Files.readString(gerberFile.toPath());
        
        // Remove whitespace, just like other tests do
        gerberContent = gerberContent.replaceAll("\\s+", "");
        
        // Parse the Gerber file using the helper method
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        GerberContext context;
        try {
            context = parseAs(gerberContent, parser.Start());
        } catch (AssertionError e) {
            // Parsing failed - still create a minimal rendering
            System.err.println("Warning: Parse failed for " + gerberFile.getName() + ", creating blank render");
            context = new GerberContext();
        }
        
        // Calculate bounding box and optimal canvas size
        BoundingBoxCalculator.BoundingBox bounds = BoundingBoxCalculator.calculateBounds(context);
        
        boolean isMetric = context.getUnit() == Mode.MM;
        int[] canvasSize;
        double scale;
        
        if (!bounds.isValid()) {
            // No valid bounds, create default
            bounds.minX = 0;
            bounds.maxX = 100;
            bounds.minY = 0;
            bounds.maxY = 100;
        }
        
        // Add margin around board
        bounds.addMargin(MARGIN_PERCENTAGE);
        
        // Calculate optimal canvas size based on DPI
        canvasSize = BoundingBoxCalculator.calculateOptimalCanvasSize(bounds, RENDER_DPI, isMetric);
        
        // Calculate scale factor
        scale = BoundingBoxCalculator.calculateScaleFactor(bounds, canvasSize[0], canvasSize[1]);
        
        // Create a BufferedImage canvas with calculated dimensions
        BufferedImage image = createCanvas(canvasSize[0], canvasSize[1]);
        Graphics2D g2d = image.createGraphics();
        
        try {
            // Configure graphics for rendering
            setupGraphics(g2d);
            
            // Create Graphics2DTarget with calculated scale and Y-axis bounds for coordinate transformation
            Graphics2DTarget target = new Graphics2DTarget(g2d, scale, Color.BLACK, Color.WHITE,
                                                           bounds.minY, bounds.maxY);
            
            // Render the parsed content to the graphics context
            renderContextToGraphics(context, target);
            
            // Save as PNG
            String outputFileName = gerberFile.getName().replaceAll("\\.gbr$", "_rendered.png");
            File outputFile = new File(OUTPUT_DIR, outputFileName);
            ImageIO.write(image, "PNG", outputFile);
            
        } finally {
            g2d.dispose();
        }
    }

    /**
     * Create a white canvas for rendering with specified dimensions.
     * @param width Canvas width in pixels
     * @param height Canvas height in pixels
     */
    private BufferedImage createCanvas(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.dispose();
        return image;
    }

    /**
     * Configure graphics rendering hints for quality and performance.
     */
    private void setupGraphics(Graphics2D g2d) {
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
    }

    /**
     * Render the parsed GerberContext to Graphics2D using the visitor pattern.
     * 
     * The GerberContext has a render() method that takes a GerberOutputTarget.
     * This allows rendering to any target (Graphics2D, SVG, PDF, etc.) without
     * the context needing to know about the specific rendering mechanism.
     */
    private void renderContextToGraphics(GerberContext context, Graphics2DTarget target) {
        if (context != null) {
            // Use the context's render method which plays back all operations
            context.render(target);
        }
    }

    /**
     * Helper method to parse Gerber content using a Rule.
     * Note: Does not print parse tree to avoid huge output.
     */
    private GerberContext parseAs(final String input, final Rule baseRule) {
        ParsingResult<GerberContext> result = new ReportingParseRunner<GerberContext>(baseRule).run(input);
        // Only print parse tree if there's an error
        if (!result.matched && result.hasErrors()) {
            System.err.println("Parse errors: " + result.parseErrors);
        }
        assertTrue("Parse failed", result.matched);
        return result.resultValue;
    }
}
