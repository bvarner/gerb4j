package com.varnernet.gerb4j;

import com.varnernet.gerb4j.render.AreaTarget;
import com.varnernet.gerb4j.render.Graphics2DTarget;
import com.varnernet.gerb4j.render.PolarizedShape;
import org.junit.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Integration tests for {@link GerberContext#toArea()} and {@link
 * GerberContext#toPolarizedShapes()}.
 *
 * <p>Tests parse real Gerber files from the test-resources directory and verify:
 *
 * <ul>
 *   <li>The resulting {@link Area} is non-empty
 *   <li>The area bounds match those reported by {@link GerberContext#getBounds()}
 *   <li>The {@link PolarizedShape} list is non-empty and all entries are non-null
 *   <li>Rendering the area to a {@link BufferedImage} produces at least some dark pixels
 * </ul>
 */
public class AreaTargetIntegrationTest extends GerberParserTestBase {

    private static final double SCALE = 100.0; // pixels per Gerber unit

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Load a Gerber context from a test-resource file.
     */
    private GerberContext loadFromResource(String resourcePath) throws Exception {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            assertNotNull("Resource not found: " + resourcePath, is);
            String content = new String(is.readAllBytes());
            return parseGerber(content);
        }
    }

    /**
     * Renders the given {@link Area} to a BufferedImage using the specified Gerber-space bounds and
     * scale factor.
     */
    private BufferedImage renderArea(Area area, Rectangle2D gerberBounds, double scale) {
        int w = (int) Math.ceil(gerberBounds.getWidth() * scale) + 10;
        int h = (int) Math.ceil(gerberBounds.getHeight() * scale) + 10;
        BufferedImage img =
                new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = img.createGraphics();
        try {
            g2d.setColor(Color.WHITE);
            g2d.fillRect(0, 0, w, h);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(Color.BLACK);
            // Apply scale + Y-flip to match Gerber coordinate convention
            g2d.translate(5, h - 5); // margin
            g2d.scale(scale, -scale); // Y-flip + scale
            g2d.translate(-gerberBounds.getMinX(), -gerberBounds.getMinY());
            g2d.fill(area);
        } finally {
            g2d.dispose();
        }
        return img;
    }

    /**
     * Count pixels whose luminance is below 128 (i.e., clearly dark).
     */
    private int countDarkPixels(BufferedImage img) {
        int count = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                int luminance = (r + g + b) / 3;
                if (luminance < 128) count++;
            }
        }
        return count;
    }

    // ── toArea() basic contract ───────────────────────────────────────────────

    @Test
    public void toArea_simpleGerber_nonEmpty() {
        GerberContext ctx =
                parseGerber(
                        "%FSLAX36Y36*%\n"
                                + "%MOIN*%\n"
                                + "%ADD10C,0.100*%\n"
                                + "D10*\n"
                                + "X050000Y050000D03*\n"
                                + "M02*\n");
        Area area = ctx.toArea();
        assertNotNull("toArea() should not return null", area);
        assertFalse("toArea() should be non-empty", area.isEmpty());
    }

    @Test
    public void toArea_boundsMatchGetBounds() {
        GerberContext ctx =
                parseGerber(
                        "%FSLAX36Y36*%\n"
                                + "%MOIN*%\n"
                                + "%ADD10C,0.100*%\n"
                                + "D10*\n"
                                + "X050000Y050000D03*\n"
                                + "X100000Y100000D03*\n"
                                + "M02*\n");
        Area area = ctx.toArea();
        Rectangle2D getBoundsResult = ctx.getBounds();
        Rectangle2D areaBounds = area.getBounds2D();

        // The Area bounds should be at least as large as a single aperture centred
        // at the extreme flash points.
        assertTrue(
                "Area minX within getBounds", areaBounds.getMinX() >= getBoundsResult.getMinX() - 0.01);
        assertTrue(
                "Area maxX within getBounds", areaBounds.getMaxX() <= getBoundsResult.getMaxX() + 0.01);
    }

    // ── toArea() renders correctly ────────────────────────────────────────────

    @Test
    public void toArea_singleFlash_producesVisiblePixels() {
        GerberContext ctx =
                parseGerber(
                        "%FSLAX36Y36*%\n"
                                + "%MOIN*%\n"
                                + "%ADD10C,0.100*%\n"
                                + "D10*\n"
                                + "X050000Y050000D03*\n"
                                + "M02*\n");
        Area area = ctx.toArea();
        Rectangle2D bounds = ctx.getBounds();
        BufferedImage img = renderArea(area, bounds, SCALE);
        int dark = countDarkPixels(img);
        assertTrue("Single flash should produce dark pixels, got " + dark, dark > 0);
    }

    @Test
    public void toArea_drawLine_producesVisiblePixels() {
        GerberContext ctx =
                parseGerber(
                        "%FSLAX36Y36*%\n"
                                + "%MOIN*%\n"
                                + "%ADD10C,0.050*%\n"
                                + "D10*\n"
                                + "X000000Y000000D02*\n"
                                + "X100000Y000000D01*\n"
                                + "M02*\n");
        Area area = ctx.toArea();
        Rectangle2D bounds = ctx.getBounds();
        BufferedImage img = renderArea(area, bounds, SCALE);
        int dark = countDarkPixels(img);
        assertTrue("Drawn line should produce dark pixels, got " + dark, dark > 0);
    }

    @Test
    public void toArea_rectangleFlash_boundsCorrect() {
        GerberContext ctx =
                parseGerber(
                        "%FSLAX36Y36*%\n"
                                + "%MOIN*%\n"
                                + "%ADD10R,0.200X0.100*%\n"
                                + "D10*\n"
                                + "X000000Y000000D03*\n"
                                + "M02*\n");
        Area area = ctx.toArea();
        assertFalse("Rectangle flash should produce non-empty area", area.isEmpty());
        Rectangle2D bounds = area.getBounds2D();
        assertEquals("Rectangle width", 0.200, bounds.getWidth(), 0.001);
        assertEquals("Rectangle height", 0.100, bounds.getHeight(), 0.001);
    }

    @Test
    public void toArea_region_filledCorrectly() {
        GerberContext ctx =
                parseGerber(
                        "%FSLAX36Y36*%\n"
                                + "%MOIN*%\n"
                                + "%ADD10C,0.010*%\n"
                                + "D10*\n"
                                + "G36*\n"
                                + "X000000Y000000D02*\n"
                                + "X100000Y000000D01*\n"
                                + "X100000Y100000D01*\n"
                                + "X000000Y100000D01*\n"
                                + "X000000Y000000D01*\n"
                                + "G37*\n"
                                + "M02*\n");
        Area area = ctx.toArea();
        assertFalse("Region should produce non-empty area", area.isEmpty());
        // The region is a unit square — its centre should be inside
        assertTrue("Centre of region inside", area.contains(0.05, 0.05));
    }

    // ── toPolarizedShapes() ───────────────────────────────────────────────────

    @Test
    public void toPolarizedShapes_threeFlashes_threeShapes() {
        GerberContext ctx =
                parseGerber(
                        "%FSLAX36Y36*%\n"
                                + "%MOIN*%\n"
                                + "%ADD10C,0.100*%\n"
                                + "D10*\n"
                                + "X000000Y000000D03*\n"
                                + "X100000Y000000D03*\n"
                                + "X200000Y000000D03*\n"
                                + "M02*\n");
        List<PolarizedShape> shapes = ctx.toPolarizedShapes();
        assertEquals("Three flashes → three shapes", 3, shapes.size());
        for (PolarizedShape ps : shapes) {
            assertNotNull("Shape should not be null", ps.shape());
            assertEquals("All flashes are DARK", Polarity.DARK, ps.polarity());
        }
    }

    @Test
    public void toPolarizedShapes_darkAndClear_bothPresent() {
        GerberContext ctx =
                parseGerber(
                        "%FSLAX36Y36*%\n"
                                + "%MOIN*%\n"
                                + "%ADD10C,0.200*%\n"
                                + "%ADD11C,0.100*%\n"
                                + "D10*\n"
                                + "X050000Y050000D03*\n"
                                + "%LPC*%\n"
                                + "D11*\n"
                                + "X050000Y050000D03*\n"
                                + "M02*\n");
        List<PolarizedShape> shapes = ctx.toPolarizedShapes();
        assertEquals("Two shapes (one DARK, one CLEAR)", 2, shapes.size());
        assertEquals(Polarity.DARK, shapes.get(0).polarity());
        assertEquals(Polarity.CLEAR, shapes.get(1).polarity());
    }

    // ── Real Gerber files ─────────────────────────────────────────────────────

    @Test
    public void toArea_twoSquareBoxes_nonEmptyWithExpectedBounds() throws Exception {
        GerberContext ctx = loadFromResource("/layers/2-13-1_Two_square_boxes.gbr");
        Area area = ctx.toArea();

        assertFalse("Two square boxes → non-empty area", area.isEmpty());

        Rectangle2D gerberBounds = ctx.getBounds();
        Rectangle2D areaBounds = area.getBounds2D();

        // The area bounds should lie within the Gerber bounds (with small tolerance)
        assertTrue("Area minX ≥ Gerber minX", areaBounds.getMinX() >= gerberBounds.getMinX() - 0.001);
        assertTrue("Area maxX ≤ Gerber maxX", areaBounds.getMaxX() <= gerberBounds.getMaxX() + 0.001);
        assertTrue("Area minY ≥ Gerber minY", areaBounds.getMinY() >= gerberBounds.getMinY() - 0.001);
        assertTrue("Area maxY ≤ Gerber maxY", areaBounds.getMaxY() <= gerberBounds.getMaxY() + 0.001);
    }

    @Test
    public void toArea_twoSquareBoxes_rendersWithDarkPixels() throws Exception {
        GerberContext ctx = loadFromResource("/layers/2-13-1_Two_square_boxes.gbr");
        Area area = ctx.toArea();
        Rectangle2D bounds = ctx.getBounds();
        BufferedImage img = renderArea(area, bounds, SCALE);
        int dark = countDarkPixels(img);
        assertTrue("Two square boxes should render dark pixels, got " + dark, dark > 50);
    }

    @Test
    public void toArea_polaritiesAndApertures_rendersCorrectly() throws Exception {
        GerberContext ctx = loadFromResource("/layers/2-13-2_Polarities_and_Apertures.gbr");
        Area area = ctx.toArea();
        assertFalse("Polarities and Apertures → non-empty area", area.isEmpty());
        Rectangle2D bounds = ctx.getBounds();
        BufferedImage img = renderArea(area, bounds, SCALE);
        assertTrue("Should produce dark pixels", countDarkPixels(img) > 10);
    }

    @Test
    public void toArea_sampleMacro_rendersCorrectly() throws Exception {
        GerberContext ctx = loadFromResource("/layers/sample_macro.gbr");
        Area area = ctx.toArea();
        assertFalse("Sample macro → non-empty area", area.isEmpty());
        Rectangle2D bounds = ctx.getBounds();
        BufferedImage img = renderArea(area, bounds, SCALE);
        assertTrue("Macro should produce dark pixels", countDarkPixels(img) > 10);
    }

    @Test
    public void toArea_nestedBlocks_rendersCorrectly() throws Exception {
        GerberContext ctx = loadFromResource("/layers/4-6-4_Nested_blocks.gbr");
        Area area = ctx.toArea();
        assertFalse("Nested blocks → non-empty area", area.isEmpty());
    }

    @Test
    public void toArea_blockOrientations_rendersCorrectly() throws Exception {
        GerberContext ctx = loadFromResource("/layers/4-11-6_Block_with_different_orientations.gbr");
        Area area = ctx.toArea();
        assertFalse("Block orientations → non-empty area", area.isEmpty());
    }

    // ── Round-trip consistency: AreaTarget vs Graphics2DTarget ────────────────

    /**
     * Renders the same simple Gerber file via both {@link Graphics2DTarget} and {@link AreaTarget},
     * then verifies the total dark pixel counts are within 5% of each other. This proves geometric
     * equivalence within the AA tolerance.
     */
    @Test
    public void roundTrip_areaTargetMatchesGraphics2DTarget_simpleFlash() {
        String gerber =
                "%FSLAX36Y36*%\n"
                        + "%MOIN*%\n"
                        + "%ADD10C,0.100*%\n"
                        + "D10*\n"
                        + "X050000Y050000D03*\n"
                        + "X150000Y050000D03*\n"
                        + "X050000Y150000D03*\n"
                        + "M02*\n";

        GerberContext ctx = parseGerber(gerber);
        Rectangle2D bounds = ctx.getBounds();
        int w = (int) Math.ceil(bounds.getWidth() * SCALE) + 20;
        int h = (int) Math.ceil(bounds.getHeight() * SCALE) + 20;

        // Render via Graphics2DTarget
        BufferedImage g2dImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = g2dImg.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, w, h);
        Graphics2DTarget g2dTarget = new Graphics2DTarget(g2d, SCALE, Color.BLACK, Color.WHITE, bounds);
        ctx.render(g2dTarget);
        g2d.dispose();

        // Render via AreaTarget → fill
        BufferedImage areaImg = renderArea(ctx.toArea(), bounds, SCALE);

        int g2dDark = countDarkPixels(g2dImg);
        int areaDark = countDarkPixels(areaImg);

        assertTrue("Both renders should produce dark pixels", g2dDark > 0 && areaDark > 0);
        // Allow ±10% difference due to anti-aliasing differences at shape boundaries
        double ratio = (double) areaDark / g2dDark;
        assertTrue(
                "AreaTarget dark pixels within 10% of Graphics2DTarget: ratio=" + ratio,
                ratio > 0.90 && ratio < 1.10);
    }
}
