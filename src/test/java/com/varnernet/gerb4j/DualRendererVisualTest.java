package com.varnernet.gerb4j;

import java.awt.*;
import java.awt.geom.Area;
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
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

import com.varnernet.gerb4j.render.Graphics2DTarget;

import static org.junit.Assert.*;

/**
 * Dual-renderer visual test.
 *
 * <p>For every {@code .gbr} file in {@code src/test/resources/layers/}, renders
 * two PNG images side by side:</p>
 * <ul>
 *   <li><b>{@code _g2d.png}</b> — rendered via {@link Graphics2DTarget}
 *       (streaming rasterisation)</li>
 *   <li><b>{@code _area.png}</b> — rendered via {@link GerberContext#toArea()}
 *       then {@code g2d.fill(area)}</li>
 * </ul>
 *
 * <p>Output directory: {@code target/surefire-reports/gerber-renders/}</p>
 *
 * <p>No pixel-comparison assertions are made — this test exists solely to
 * produce output images for manual visual inspection.  Comparison assertions
 * will be added in a later step once the rendering paths are verified.</p>
 */
public class DualRendererVisualTest {

    private static final String TEST_RESOURCES = "src/test/resources/layers";
    private static final String OUTPUT_DIR = "target/surefire-reports/gerber-renders";

    private static final double RENDER_DPI = 4800.0;
    private static final int MARGIN_PX = 10;
    private static final Color MARGIN_COLOR = Color.GRAY;

    @BeforeClass
    public static void setUpClass() throws IOException {
        Files.createDirectories(Paths.get(OUTPUT_DIR));
    }

    @Test
    public void testDualRenderAllGerberFiles() throws IOException {
        List<File> gerberFiles = findAllGerberFiles(TEST_RESOURCES);
        assertTrue("No .gbr files found in " + TEST_RESOURCES, !gerberFiles.isEmpty());

        System.out.println("\n" + "=".repeat(80));
        System.out.println("DUAL RENDERING " + gerberFiles.size() + " GERBER FILES");
        System.out.println("=".repeat(80));

        int successCount = 0;
        int failureCount = 0;

        for (File gerberFile : gerberFiles) {
            try {
                dualRender(gerberFile);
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

        assertEquals("All Gerber files should render without errors",
                gerberFiles.size(), successCount);
    }

    // ── Core dual-render method ───────────────────────────────────────────────

    private void dualRender(File gerberFile) throws IOException {
        String content = Files.readString(gerberFile.toPath()).replaceAll("\\s+", "");
        GerberContext context = parseGerber(content);

        Rectangle2D.Double bounds = context.getBounds();
        if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
            bounds = new Rectangle2D.Double(0, 0, 100, 100);
        }

        boolean isMetric = context.getUnit() == Mode.MM;
        int[] boardPx = calculateBoardPixelSize(bounds, RENDER_DPI, isMetric);
        int boardW = boardPx[0], boardH = boardPx[1];
        double scale = calculateScaleFactor(bounds, boardW, boardH);

        // ── Graphics2DTarget render ───────────────────────────────────────────
        BufferedImage g2dImage = renderViaGraphics2DTarget(context, bounds, boardW, boardH, scale);
        String baseName = gerberFile.getName().replaceAll("\\.gbr$", "");
        ImageIO.write(g2dImage, "PNG", new File(OUTPUT_DIR, baseName + "_g2d.png"));

        // ── AreaTarget render ─────────────────────────────────────────────────
        BufferedImage areaImage = renderViaAreaTarget(context, bounds, boardW, boardH, scale);
        ImageIO.write(areaImage, "PNG", new File(OUTPUT_DIR, baseName + "_area.png"));
    }

    // ── Graphics2DTarget rendering ────────────────────────────────────────────

    private BufferedImage renderViaGraphics2DTarget(GerberContext context,
                                                     Rectangle2D bounds,
                                                     int boardW, int boardH,
                                                     double scale) {
        int canvasW = boardW + 2 * MARGIN_PX;
        int canvasH = boardH + 2 * MARGIN_PX;
        BufferedImage image = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        try {
            g2d.setColor(MARGIN_COLOR);
            g2d.fillRect(0, 0, canvasW, canvasH);
            g2d.setColor(Color.WHITE);
            g2d.fillRect(MARGIN_PX, MARGIN_PX, boardW, boardH);
            g2d.translate(MARGIN_PX, MARGIN_PX);

            Graphics2DTarget target = new Graphics2DTarget(
                    g2d, scale, Color.BLACK, Color.WHITE, bounds);
            context.render(target);
        } finally {
            g2d.dispose();
        }
        return image;
    }

    // ── AreaTarget rendering ──────────────────────────────────────────────────

    private BufferedImage renderViaAreaTarget(GerberContext context,
                                               Rectangle2D bounds,
                                               int boardW, int boardH,
                                               double scale) {
        Area area = context.toArea();

        int canvasW = boardW + 2 * MARGIN_PX;
        int canvasH = boardH + 2 * MARGIN_PX;
        BufferedImage image = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                  RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING,
                                  RenderingHints.VALUE_RENDER_QUALITY);

            // Grey margin
            g2d.setColor(MARGIN_COLOR);
            g2d.fillRect(0, 0, canvasW, canvasH);
            // White board area
            g2d.setColor(Color.WHITE);
            g2d.fillRect(MARGIN_PX, MARGIN_PX, boardW, boardH);

            // Set up the same coordinate space as Graphics2DTarget:
            //   translate margin, then map Gerber coords → pixels with Y-flip
            g2d.translate(MARGIN_PX, MARGIN_PX);
            g2d.translate(-bounds.getMinX() * scale, bounds.getMaxY() * scale);
            g2d.scale(scale, -scale);

            g2d.setColor(Color.BLACK);
            g2d.fill(area);
        } finally {
            g2d.dispose();
        }
        return image;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private GerberContext parseGerber(String input) {
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
        assertTrue("Gerber input should parse successfully", result.matched);
        return (GerberContext) result.resultValue;
    }

    private List<File> findAllGerberFiles(String dir) throws IOException {
        List<File> files = new ArrayList<>();
        Path dirPath = Paths.get(dir);
        if (!Files.exists(dirPath)) return files;
        Files.list(dirPath)
                .filter(p -> p.toString().endsWith(".gbr"))
                .map(Path::toFile)
                .sorted()
                .forEach(files::add);
        return files;
    }

    private static double calculateScaleFactor(Rectangle2D bounds,
                                                int boardW, int boardH) {
        if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) return 1.0;
        return Math.min(boardW / bounds.getWidth(),
                        boardH / bounds.getHeight());
    }

    private static int[] calculateBoardPixelSize(Rectangle2D bounds,
                                                   double dpi, boolean metric) {
        if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
            return new int[]{800, 800};
        }
        double toInches = metric ? 1.0 / 25.4 : 1.0;
        int w = (int) Math.ceil(bounds.getWidth()  * toInches * dpi);
        int h = (int) Math.ceil(bounds.getHeight() * toInches * dpi);
        int min = 200, max = 4096;
        if (w < min || h < min) {
            double s = Math.max(min / (double) w, min / (double) h);
            w = (int) (w * s); h = (int) (h * s);
        }
        if (w > max || h > max) {
            double s = Math.min(max / (double) w, max / (double) h);
            w = (int) (w * s); h = (int) (h * s);
        }
        return new int[]{w, h};
    }
}

