package com.varnernet.gerb4j.macro;

import com.varnernet.gerb4j.MacroDefinition;
import org.junit.Test;

import java.awt.geom.Rectangle2D;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link MacroPrimitiveFactory}.
 *
 * <p>Covers: parsing each of the 7 primitive types, variable substitution, comment primitives (type
 * 0), malformed input, null/empty inputs.
 */
public class MacroPrimitiveFactoryTest {

    private MacroDefinition macroWith(String... primitives) {
        MacroDefinition m = new MacroDefinition("TEST");
        for (String p : primitives) m.addPrimitive(p);
        return m;
    }

    private List<MacroPrimitive> parse(MacroDefinition macro) {
        return MacroPrimitiveFactory.parse(macro, Collections.emptyMap(), Collections.emptyList());
    }

    private List<MacroPrimitive> parse(
            MacroDefinition macro, Map<Integer, Double> vars, List<String> params) {
        return MacroPrimitiveFactory.parse(macro, vars, params);
    }

    // ── Null / empty inputs ─────────────────────────────────────────────────────

    @Test
    public void parse_nullMacro_returnsEmpty() {
        List<MacroPrimitive> result = MacroPrimitiveFactory.parse(null, null, null);
        assertTrue(result.isEmpty());
    }

    @Test
    public void parse_emptyMacro_returnsEmpty() {
        MacroDefinition m = new MacroDefinition("EMPTY");
        List<MacroPrimitive> result = parse(m);
        assertTrue(result.isEmpty());
    }

    // ── Comment primitive (type 0) ──────────────────────────────────────────────

    @Test
    public void parse_commentPrimitive_skipped() {
        MacroDefinition m = macroWith("0 this is a comment*");
        List<MacroPrimitive> result = parse(m);
        assertTrue("Comment primitives should be skipped", result.isEmpty());
    }

    // ── Type 1: Circle ──────────────────────────────────────────────────────────

    @Test
    public void parse_circle_basic() {
        MacroDefinition m = macroWith("1,1,0.5,0,0*");
        List<MacroPrimitive> result = parse(m);

        assertEquals(1, result.size());
        assertInstanceOf(CircleMacroPrimitive.class, result.get(0));
    }

    @Test
    public void parse_circle_withRotation() {
        MacroDefinition m = macroWith("1,1,0.5,1.0,2.0,45*");
        List<MacroPrimitive> result = parse(m);

        assertEquals(1, result.size());
        assertInstanceOf(CircleMacroPrimitive.class, result.get(0));
        // Circle has a bounds
        Rectangle2D bounds = result.get(0).getBounds();
        assertNotNull(bounds);
    }

    @Test
    public void parse_circle_tooFewFields_skipped() {
        // Only 4 fields (need at least 5: type,exposure,diameter,cx,cy)
        MacroDefinition m = macroWith("1,1,0.5,0*");
        List<MacroPrimitive> result = parse(m);
        assertTrue(result.isEmpty());
    }

    // ── Type 20: Vector Line ────────────────────────────────────────────────────

    @Test
    public void parse_vectorLine_basic() {
        MacroDefinition m = macroWith("20,1,0.2,0,0,1.0,0,0*");
        List<MacroPrimitive> result = parse(m);

        assertEquals(1, result.size());
        assertInstanceOf(VectorLineMacroPrimitive.class, result.get(0));
    }

    @Test
    public void parse_vectorLine_tooFewFields_skipped() {
        MacroDefinition m = macroWith("20,1,0.2,0,0,1.0*");
        List<MacroPrimitive> result = parse(m);
        assertTrue(result.isEmpty());
    }

    // ── Type 21: Center Line ────────────────────────────────────────────────────

    @Test
    public void parse_centerLine_basic() {
        MacroDefinition m = macroWith("21,1,0.5,0.3,0,0,0*");
        List<MacroPrimitive> result = parse(m);

        assertEquals(1, result.size());
        assertInstanceOf(CenterLineMacroPrimitive.class, result.get(0));
    }

    @Test
    public void parse_centerLine_tooFewFields_skipped() {
        MacroDefinition m = macroWith("21,1,0.5,0.3*");
        List<MacroPrimitive> result = parse(m);
        assertTrue(result.isEmpty());
    }

    // ── Type 4: Outline ─────────────────────────────────────────────────────────

    @Test
    public void parse_outline_triangle() {
        // Triangle: 3 vertices + closing vertex = 4 coordinate pairs
        MacroDefinition m = macroWith("4,1,3,0,0,1,0,0.5,0.866,0,0,0*");
        List<MacroPrimitive> result = parse(m);

        assertEquals(1, result.size());
        assertInstanceOf(OutlineMacroPrimitive.class, result.get(0));
    }

    // ── Type 5: Polygon ─────────────────────────────────────────────────────────

    @Test
    public void parse_polygon_hexagon() {
        MacroDefinition m = macroWith("5,1,6,0,0,1.0,0*");
        List<MacroPrimitive> result = parse(m);

        assertEquals(1, result.size());
        assertInstanceOf(PolygonMacroPrimitive.class, result.get(0));
    }

    @Test
    public void parse_polygon_tooFewFields_skipped() {
        MacroDefinition m = macroWith("5,1,6,0,0*");
        List<MacroPrimitive> result = parse(m);
        assertTrue(result.isEmpty());
    }

    // ── Type 7: Thermal ─────────────────────────────────────────────────────────

    @Test
    public void parse_thermal_basic() {
        MacroDefinition m = macroWith("7,0,0,0.8,0.55,0.125,45*");
        List<MacroPrimitive> result = parse(m);

        assertEquals(1, result.size());
        assertInstanceOf(ThermalMacroPrimitive.class, result.get(0));
    }

    @Test
    public void parse_thermal_tooFewFields_skipped() {
        MacroDefinition m = macroWith("7,0,0,0.8,0.55*");
        List<MacroPrimitive> result = parse(m);
        assertTrue(result.isEmpty());
    }

    // ── Unknown type ────────────────────────────────────────────────────────────

    @Test
    public void parse_unknownType_skipped() {
        MacroDefinition m = macroWith("99,1,2,3*");
        List<MacroPrimitive> result = parse(m);
        assertTrue(result.isEmpty());
    }

    // ── Variable substitution ───────────────────────────────────────────────────

    @Test
    public void parse_withVariables_substitutes() {
        // Circle with diameter from variable $1
        MacroDefinition m = macroWith("1,1,$1,0,0*");
        Map<Integer, Double> vars = new HashMap<>();
        vars.put(1, 0.75);

        List<MacroPrimitive> result = parse(m, vars, Collections.emptyList());

        assertEquals(1, result.size());
        Rectangle2D bounds = result.get(0).getBounds();
        assertNotNull(bounds);
        // Diameter 0.75 → radius 0.375 → bounds width should be ~0.75
        assertEquals(0.75, bounds.getWidth(), 0.01);
    }

    @Test
    public void parse_withParameters_substitutes() {
        // Circle with diameter from parameter $1 (first AD param)
        MacroDefinition m = macroWith("1,1,$1,0,0*");
        List<String> params = List.of("0.5");

        List<MacroPrimitive> result = parse(m, Collections.emptyMap(), params);

        assertEquals(1, result.size());
        Rectangle2D bounds = result.get(0).getBounds();
        assertNotNull(bounds);
        assertEquals(0.5, bounds.getWidth(), 0.01);
    }

    // ── Multiple primitives ─────────────────────────────────────────────────────

    @Test
    public void parse_multiplePrimitives_allParsed() {
        MacroDefinition m =
                macroWith(
                        "1,1,0.8,0,0*", // circle
                        "21,1,0.4,0.2,0,0,0*", // center line
                        "7,0,0,0.5,0.3,0.1,0*" // thermal
                );
        List<MacroPrimitive> result = parse(m);
        assertEquals(3, result.size());
    }

    @Test
    public void parse_malformedPrimitive_skippedNotCrash() {
        MacroDefinition m =
                macroWith(
                        "1,1,0.5,0,0*", // valid circle
                        "1,notanumber*", // malformed
                        "21,1,0.4,0.2,0,0,0*" // valid center line
                );
        List<MacroPrimitive> result = parse(m);
        // Malformed one is skipped; valid ones are kept
        assertEquals(2, result.size());
    }

    // ── Bounds sanity checks ────────────────────────────────────────────────────

    @Test
    public void circleBounds_centeredAtOrigin() {
        MacroDefinition m = macroWith("1,1,2.0,0,0*");
        List<MacroPrimitive> result = parse(m);
        Rectangle2D bounds = result.get(0).getBounds();

        assertNotNull(bounds);
        assertEquals(-1.0, bounds.getMinX(), 0.01);
        assertEquals(-1.0, bounds.getMinY(), 0.01);
        assertEquals(2.0, bounds.getWidth(), 0.01);
        assertEquals(2.0, bounds.getHeight(), 0.01);
    }

    @Test
    public void circleBounds_offCenter() {
        MacroDefinition m = macroWith("1,1,1.0,3.0,4.0*");
        List<MacroPrimitive> result = parse(m);
        Rectangle2D bounds = result.get(0).getBounds();

        assertNotNull(bounds);
        assertEquals(2.5, bounds.getMinX(), 0.01);
        assertEquals(3.5, bounds.getMinY(), 0.01);
    }

    // ── Helper ──────────────────────────────────────────────────────────────────

    private static void assertInstanceOf(Class<?> expected, Object actual) {
        assertTrue(
                "Expected " + expected.getSimpleName() + " but got " + actual.getClass().getSimpleName(),
                expected.isInstance(actual));
    }
}
