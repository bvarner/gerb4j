package com.varnernet.gerb4j;

import com.varnernet.gerb4j.macro.MacroPrimitive;
import com.varnernet.gerb4j.macro.MacroPrimitiveFactory;
import com.varnernet.gerb4j.render.RendererTestBase;
import com.varnernet.gerb4j.render.RendererTestUtils;
import org.junit.Test;

import java.awt.geom.Point2D;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Tests for Gerber macro primitive type 7 — Thermal relief.
 *
 * <p>Spec §4.5.1.7: A thermal consists of an annular ring (outer circle minus inner circle) with
 * four gap cutouts arranged in a cross pattern, each {@code gapThickness} wide, rotated by {@code
 * rotation} degrees.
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
public class ThermalMacroPrimitiveTest extends RendererTestBase {

    /**
     * Use a 200×200 canvas.
     */
    @Override
    protected int imageWidth() {
        return 200;
    }

    @Override
    protected int imageHeight() {
        return 200;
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

    /**
     * Convenience: true when the pixel at (x,y) is dark (luminance &lt; 128).
     */
    private boolean isBlack(int x, int y) {
        return RendererTestUtils.isPixelBlack(testImage, x, y);
    }

    // ── tests ─────────────────────────────────────────────────────────────────

    /**
     * Sanity: the outer ring sectors (not in any gap) must be BLACK. The inner hole must be WHITE.
     * The exterior must be WHITE. These pass even with the buggy no-gap-cutout code; they pin the
     * baseline.
     */
    @Test
    public void testThermal_BaseAnnulusRendersCorrectly() {
        MacroPrimitive t = thermal("7,100,100,60,30,10,0");
        t.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flushGraphics();

        // (83,83): distance ≈ 24 from centre — in annular ring, not in any axis-aligned gap
        assertTrue("(83,83) must be BLACK: in ring sector", isBlack(83, 83));

        // (100,100): centre — inside inner hole
        assertFalse("(100,100) must be WHITE: inside inner hole", isBlack(100, 100));

        // (68,100): distance=32 > outer radius 30 — outside outer circle
        assertFalse("(68,100) must be WHITE: outside outer circle", isBlack(68, 100));
    }

    /**
     * Spec §4.5.1.7 — The four gap cutouts must be rendered.
     */
    @Test
    public void testThermal_GapCutsArePresent_Rotation0() {
        MacroPrimitive t = thermal("7,100,100,60,30,10,0");
        t.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flushGraphics();

        assertFalse(
                "Pixel (72,100) must be WHITE: inside the horizontal gap cutout.", isBlack(72, 100));

        assertFalse("Pixel (100,72) must be WHITE: inside the vertical gap cutout.", isBlack(100, 72));

        assertTrue("(83,83) must be BLACK: in ring sector, not in any gap", isBlack(83, 83));
    }

    /**
     * The four gap sectors must be present on BOTH sides of the centre.
     */
    @Test
    public void testThermal_GapCutsArePresentBothSides_Rotation0() {
        MacroPrimitive t = thermal("7,100,100,60,30,10,0");
        t.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flushGraphics();

        assertFalse("(72,100) must be WHITE: left side of horizontal gap", isBlack(72, 100));
        assertFalse("(128,100) must be WHITE: right side of horizontal gap", isBlack(128, 100));
        assertFalse("(100,72) must be WHITE: top side of vertical gap", isBlack(100, 72));
        assertFalse("(100,128) must be WHITE: bottom side of vertical gap", isBlack(100, 128));
    }

    /**
     * Rotation=45°: the gaps should rotate with the thermal.
     */
    @Test
    public void testThermal_GapCutsRotate_Rotation45() {
        MacroPrimitive t = thermal("7,100,100,60,30,10,45");
        t.render(new Point2D.Double(0, 0), target, Polarity.DARK);
        flushGraphics();

        assertFalse("Pixel (114,114) must be WHITE: on the 45° gap axis.", isBlack(114, 114));

        assertTrue(
                "Pixel (72,100) must be BLACK: in ring sector, not in the rotated gap.", isBlack(72, 100));
    }
}
