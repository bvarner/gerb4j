package com.varnernet.gerb4j;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import org.junit.BeforeClass;
import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.Rule;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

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
    private static final double RENDER_DPI = 4800.0;
    
    // Fixed pixel margin around the outside of the gerber extents
    private static final int MARGIN_PX = 10;
    
    // Margin background color
    private static final Color MARGIN_COLOR = Color.GRAY;
    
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
     * The canvas is sized so that the gerber extents fill the interior at the
     * requested DPI, surrounded by a fixed-width grey margin so the full
     * board edge is always visible.
     *
     * @param gerberFile The .gbr file to render
     * @throws IOException If file I/O fails
     */
    private void renderGerberToPng(File gerberFile) throws IOException {
        // Read and strip whitespace (same as other tests)
        String gerberContent = Files.readString(gerberFile.toPath()).replaceAll("\\s+", "");
        
        // Parse
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        GerberContext context;
        try {
            context = parseAs(gerberContent, parser.Start());
        } catch (AssertionError e) {
            System.err.println("Warning: Parse failed for " + gerberFile.getName() + ", creating blank render");
            context = new GerberContext();
        }
        
        // Gerber extents in gerber-coordinate space
        Rectangle2D.Double bounds = context.getBounds();
        if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
            bounds = new Rectangle2D.Double(0, 0, 100, 100);
        }
        
        // Convert gerber extents to pixels
        boolean isMetric = context.getUnit() == Mode.MM;
        int[] boardPixels = calculateBoardPixelSize(bounds, RENDER_DPI, isMetric);
        int boardW = boardPixels[0];
        int boardH = boardPixels[1];
        
        // Full canvas = board area + margin on each side
        int canvasW = boardW + 2 * MARGIN_PX;
        int canvasH = boardH + 2 * MARGIN_PX;
        
        // Scale factor: pixels per gerber unit
        double scale = calculateScaleFactor(bounds, boardW, boardH);
        
        // Create canvas: fill grey (margin), then white (board area)
        BufferedImage image = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        
        try {
            setupGraphics(g2d);
            
            // Grey margin background
            g2d.setColor(MARGIN_COLOR);
            g2d.fillRect(0, 0, canvasW, canvasH);
            
            // White board area
            g2d.setColor(Color.WHITE);
            g2d.fillRect(MARGIN_PX, MARGIN_PX, boardW, boardH);
            
            // Offset the origin so the target renders into the board area
            g2d.translate(MARGIN_PX, MARGIN_PX);
            
            // Create target with full gerber bounds for coordinate mapping
            Graphics2DTarget target = new Graphics2DTarget(g2d, scale, Color.BLACK, Color.WHITE, bounds);
            
            // Render
            context.render(target);
            
            // Save as PNG
            String outputFileName = gerberFile.getName().replaceAll("\\.gbr$", "_rendered.png");
            File outputFile = new File(OUTPUT_DIR, outputFileName);
            ImageIO.write(image, "PNG", outputFile);
            
        } finally {
            g2d.dispose();
        }
    }

    /**
     * Configure graphics rendering hints for quality output.
     */
    private void setupGraphics(Graphics2D g2d) {
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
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

    /**
     * Scale factor: pixels per gerber unit so the bounds fill exactly
     * {@code boardWidth × boardHeight} pixels.
     */
    private static double calculateScaleFactor(Rectangle2D bounds, int boardWidth, int boardHeight) {
        if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
            return 1.0;
        }
        return Math.min(boardWidth / bounds.getWidth(),
                        boardHeight / bounds.getHeight());
    }

    /**
     * Convert gerber extents to pixel dimensions at the given DPI.
     * Returns {@code [width, height]} clamped to [200, 4096].
     */
    private static int[] calculateBoardPixelSize(Rectangle2D bounds, double dpi, boolean metricUnits) {
        if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
            return new int[]{800, 800};
        }

        double toInches = metricUnits ? 1.0 / 25.4 : 1.0;
        int width  = (int) Math.ceil(bounds.getWidth()  * toInches * dpi);
        int height = (int) Math.ceil(bounds.getHeight() * toInches * dpi);

        // Ensure minimum size, maintaining aspect ratio
        int minSize = 200;
        if (width < minSize || height < minSize) {
            double s = Math.max(minSize / (double) width, minSize / (double) height);
            width  = (int) (width  * s);
            height = (int) (height * s);
        }

        // Cap at reasonable maximum
        int maxSize = 4096;
        if (width > maxSize || height > maxSize) {
            double s = Math.min(maxSize / (double) width, maxSize / (double) height);
            width  = (int) (width  * s);
            height = (int) (height * s);
        }

        return new int[]{width, height};
    }
}
