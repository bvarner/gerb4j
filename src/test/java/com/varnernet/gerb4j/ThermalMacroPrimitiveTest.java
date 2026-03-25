package com.varnernet.gerb4j;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import com.varnernet.gerb4j.macro.MacroPrimitive;
import com.varnernet.gerb4j.macro.MacroPrimitiveFactory;
import com.varnernet.gerb4j.render.Graphics2DTarget;

import static org.junit.Assert.*;

/**
 * Tests for Gerber macro primitive type 7 — Thermal relief.
 *
 * Spec §4.5.1.7: A thermal consists of an annular ring (outer circle minus
 * inner circle) with four gap cutouts arranged in a cross pattern, each
 * {@code gapThickness} wide, rotated by {@code rotation} degrees.
 *
 * <pre>
 *   Layout (rotation=0, outer=60, inner=30, gap=10, center=(100,100)):
 *
 *        ┌─── outer circle r=30 ───┐
 *        │   ░ ▒▒▒▒▒▒▒▒▒▒▒ ░   │   ← ring sectors (BLACK)
 *        │ ▒   ┌──────────┐   ▒ │   ← vertical gap (10 px wide)
 *        │ ▒   │  inner   │   ▒ │
 *        │ ░░░░│  hole    │░░░░ │   ← horizontal gap (10 px wide)
 *        │ ▒   │  r=15    │   ▒ │
 *        │ ▒   └──────────┘   ▒ │
 *        │   ░ ▒▒▒▒▒▒▒▒▒▒▒ ░   │
 *        └─────────────────────────┘
 * </pre>
 */
public class ThermalMacroPrimitiveTest {

    private static final int IMG_SIZE = 200;

    private BufferedImage image;
    private Graphics2D    g2d;
    private Graphics2DTarget target;

    @Before
    public void setUp() {
        image = new BufferedImage(IMG_SIZE, IMG_SIZE, BufferedImage.TYPE_INT_RGB);
        g2d   = image.createGraphics();
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, IMG_SIZE, IMG_SIZE);
        target = new Graphics2DTarget(g2d, 1.0, Color.BLACK, Color.WHITE);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private MacroPrimitive thermal(String primitiveStr) {
        MacroDefinition macro = new MacroDefinition("THERMAL");
        macro.addPrimitive(primitiveStr);
        List<MacroPrimitive> prims =
            MacroPrimitiveFactory.parse(macro, Collections.emptyMap(), Collections.emptyList());
        assertEquals("Should produce exactly one primitive", 1, prims.size());
        return prims.get(0);
    }

    private void flush() {
        if (g2d != null) { g2d.dispose(); g2d = null; }
    }

    private boolean isBlack(int x, int y) {
        int rgb = image.getRGB(x, y);
        return (rgb & 0xFFFFFF) == 0;
    }

    // ── tests ─────────────────────────────────────────────────────────────────

    /**
     * Sanity: the outer ring sectors (not in any gap) must be BLACK.
     * The inner hole must be WHITE.  The exterior must be WHITE.
     * These pass even with the buggy no-gap-cutout code; they pin the baseline.
     */
    @Test
    public void testThermal_BaseAnnulusRendersCorrectly() {
        // "7,centerX,centerY,outerDiam,innerDiam,gapThick,rotation"
        MacroPrimitive t = thermal("7,100,100,60,30,10,0");
        t.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flush();

        // (83,83): distance ≈ 24 from centre — in annular ring, not in any axis-aligned gap
        assertTrue("(83,83) must be BLACK: in ring sector", isBlack(83, 83));

        // (100,100): centre — inside inner hole
        assertFalse("(100,100) must be WHITE: inside inner hole", isBlack(100, 100));

        // (68,100): distance=32 > outer radius 30 — outside outer circle
        assertFalse("(68,100) must be WHITE: outside outer circle", isBlack(68, 100));
    }

    /**
     * Spec §4.5.1.7 — The four gap cutouts must be rendered.
     *
     * Setup: thermal at (100,100), outerDiam=60, innerDiam=30, gapThick=10, rotation=0.
     *   Horizontal gap: y ∈ [95,105], x spans [70,130] — clears the annular ring left/right.
     *   Vertical   gap: x ∈ [95,105], y spans [70,130] — clears the annular ring top/bottom.
     *
     * Test point (72,100):
     *   distance from centre = 28 → inside outer ring (28 < 30), outside inner hole (28 > 15).
     *   y=100 → inside horizontal gap [95,105].
     *   → Must be WHITE (gap cutout).  Currently BLACK (bug: no gap cutouts rendered).
     *
     * Test point (100,72):
     *   distance = 28 → same annular ring position.
     *   x=100 → inside vertical gap [95,105].
     *   → Must be WHITE (gap cutout).  Currently BLACK (bug).
     */
    @Test
    public void testThermal_GapCutsArePresent_Rotation0() {
        MacroPrimitive t = thermal("7,100,100,60,30,10,0");
        t.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flush();

        // Horizontal gap — point in the ring to the LEFT of centre
        assertFalse(
            "Pixel (72,100) must be WHITE: inside the horizontal gap cutout. " +
            "Bug: gap cutouts were not rendered, leaving a solid annulus.",
            isBlack(72, 100));

        // Vertical gap — point in the ring ABOVE centre
        assertFalse(
            "Pixel (100,72) must be WHITE: inside the vertical gap cutout. " +
            "Bug: gap cutouts were not rendered.",
            isBlack(100, 72));

        // Ring sector between gaps — must stay BLACK
        assertTrue("(83,83) must be BLACK: in ring sector, not in any gap", isBlack(83, 83));
    }

    /**
     * The four gap sectors must be present on BOTH sides of the centre
     * (the cutout spans the full outer diameter, not just one half).
     */
    @Test
    public void testThermal_GapCutsArePresentBothSides_Rotation0() {
        MacroPrimitive t = thermal("7,100,100,60,30,10,0");
        t.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flush();

        // Left side of horizontal gap
        assertFalse("(72,100) must be WHITE: left side of horizontal gap", isBlack(72, 100));
        // Right side of horizontal gap
        assertFalse("(128,100) must be WHITE: right side of horizontal gap", isBlack(128, 100));
        // Top side of vertical gap
        assertFalse("(100,72) must be WHITE: top side of vertical gap", isBlack(100, 72));
        // Bottom side of vertical gap
        assertFalse("(100,128) must be WHITE: bottom side of vertical gap", isBlack(100, 128));
    }

    /**
     * Rotation=45°: the gaps should rotate with the thermal.
     *
     * At rotation=45° the two gap rectangles lie diagonally.
     * Point (114,114): along the 45° axis at distance ≈20 from centre (in the ring).
     *   → In the 45° gap → must be WHITE.
     *
     * Point (72,100): was in the horizontal gap at rotation=0; at rotation=45° it is
     *   now in an un-gapped ring sector → must be BLACK.
     */
    @Test
    public void testThermal_GapCutsRotate_Rotation45() {
        MacroPrimitive t = thermal("7,100,100,60,30,10,45");
        t.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flush();

        // (114,114): distance ≈ 19.8, along 45° — in diagonal gap → WHITE
        assertFalse(
            "Pixel (114,114) must be WHITE: on the 45° gap axis. " +
            "Bug: gap cutouts not rendered, or rotation not applied.",
            isBlack(114, 114));

        // (72,100): at rotation=45° this is in a ring sector — must be BLACK
        assertTrue(
            "Pixel (72,100) must be BLACK: in ring sector, not in the rotated gap.",
            isBlack(72, 100));
    }
}

