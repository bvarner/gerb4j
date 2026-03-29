package com.varnernet.gerb4j;

import com.varnernet.gerb4j.macro.MacroPrimitive;
import com.varnernet.gerb4j.macro.MacroPrimitiveFactory;
import com.varnernet.gerb4j.render.Graphics2DTarget;
import org.junit.Before;
import org.junit.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Tests for Gerber macro primitive type 20 — Vector Line.
 *
 * <p>Spec §4.5.1.5: Primitive 20 is a filled rectangle with square (flat) ends, NOT a stroked path
 * with round caps.
 */
public class VectorLineMacroPrimitiveTest {

    private static final int IMG_SIZE = 200;

    private BufferedImage image;
    private Graphics2D g2d;
    private Graphics2DTarget target;

    @Before
    public void setUp() {
        image = new BufferedImage(IMG_SIZE, IMG_SIZE, BufferedImage.TYPE_INT_RGB);
        g2d = image.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, IMG_SIZE, IMG_SIZE);
        target = new Graphics2DTarget(g2d, 1.0, Color.BLACK, Color.WHITE);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    /**
     * Parse a single macro primitive from a raw type-20 string.
     */
    private MacroPrimitive vectorLine(String primitiveStr) {
        MacroDefinition macro = new MacroDefinition("TEST");
        macro.addPrimitive(primitiveStr);
        List<MacroPrimitive> prims =
                MacroPrimitiveFactory.parse(macro, Collections.emptyMap(), Collections.emptyList());
        assertEquals("Should produce exactly one primitive", 1, prims.size());
        return prims.get(0);
    }

    private void flush() {
        if (g2d != null) {
            g2d.dispose();
            g2d = null;
        }
    }

    private boolean isBlack(int x, int y) {
        int rgb = image.getRGB(x, y);
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return (int) (0.299 * r + 0.587 * g + 0.114 * b) < 128;
    }

    // ── tests ─────────────────────────────────────────────────────────────────

    /**
     * Spec §4.5.1.5 — Vector Line ends must be flat (square), not rounded.
     *
     * <p>Setup: horizontal line from (80,100) to (120,100), width = 20. The correct filled rectangle
     * spans x:[80..120], y:[90..110].
     *
     * <p>Pixel (72, 100) is 8 px to the LEFT of the left endpoint (80,100). - With the BUG (CAP_ROUND
     * stroke): the round cap extends 10 px beyond the endpoint, so (72,100) is inside the cap → BLACK
     * (test fails as expected). - With the FIX (filled rectangle): (72,100) is outside the rectangle
     * → WHITE.
     */
    @Test
    public void testVectorLine_EndsAreSquareNotRounded() {
        // "20,exposure,width,startX,startY,endX,endY,rotation"
        MacroPrimitive line = vectorLine("20,1,20,80,100,120,100,0");
        line.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flush();

        // Point beyond the left endpoint — must be WHITE (square end, no round cap)
        assertFalse(
                "Pixel (72,100) must be WHITE: it lies outside the square end cap. "
                        + "Bug: drawPath with CAP_ROUND extended the stroke 10 px beyond the endpoint.",
                isBlack(72, 100));

        // Just inside the rectangle — must be BLACK
        assertTrue("Pixel (85,100) must be BLACK: inside the filled rectangle", isBlack(85, 100));

        // Centre of the line — must be BLACK
        assertTrue("Pixel (100,100) must be BLACK: centre of the line", isBlack(100, 100));
    }

    /**
     * The filled rectangle must cover the full height (width parameter) of the line. For a horizontal
     * line with width=20 centred at y=100: y spans 90–110.
     */
    @Test
    public void testVectorLine_RectangleFillsCorrectHeight() {
        MacroPrimitive line = vectorLine("20,1,20,80,100,120,100,0");
        line.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flush();

        // Pixels inside the rectangle at top and bottom edges
        assertTrue("Pixel (100,91) must be BLACK: inside top of rectangle", isBlack(100, 91));
        assertTrue("Pixel (100,109) must be BLACK: inside bottom of rectangle", isBlack(100, 109));

        // Pixels just outside the rectangle above and below
        assertFalse("Pixel (100,89) must be WHITE: above the rectangle", isBlack(100, 89));
        assertFalse("Pixel (100,111) must be WHITE: below the rectangle", isBlack(100, 111));
    }

    /**
     * The corners of the filled rectangle must be at the exact line endpoints. Point (81,91) is just
     * inside the top-left corner of the rectangle — must be BLACK.
     */
    @Test
    public void testVectorLine_CornersAreSquare() {
        MacroPrimitive line = vectorLine("20,1,20,80,100,120,100,0");
        line.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flush();

        // Just inside each corner
        assertTrue("Top-left corner interior (81,91) must be BLACK", isBlack(81, 91));
        assertTrue("Top-right corner interior (119,91) must be BLACK", isBlack(119, 91));
        assertTrue("Bottom-left corner interior (81,109) must be BLACK", isBlack(81, 109));
        assertTrue("Bottom-right corner interior (119,109) must be BLACK", isBlack(119, 109));
    }

    /**
     * Flash point offset: flash at (10,0) should shift the entire rectangle by (+10,0).
     */
    @Test
    public void testVectorLine_FlashPointOffsets() {
        // Same primitive, but flash at (10,0) — everything shifts right by 10
        MacroPrimitive line = vectorLine("20,1,20,80,100,120,100,0");
        line.render(new Point2D.Double(10, 0), target, Polarity.DARK);
        flush();

        // Centre should now be at (110,100)
        assertTrue("Shifted centre (110,100) must be BLACK", isBlack(110, 100));
        // Original centre (without offset) should be white
        assertFalse("Unshifted pixel (82,100) must be WHITE after +10 shift", isBlack(82, 100));
    }
}
