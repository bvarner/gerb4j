package com.varnernet.gerb4j.macro;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import com.varnernet.gerb4j.MacroDefinition;
import com.varnernet.gerb4j.MacroExpressionEvaluator;

/**
 * Parses the raw primitive strings stored in a {@link MacroDefinition} into
 * typed {@link MacroPrimitive} objects given a fully-evaluated variable map.
 *
 * <p>This is the single implementation of macro-primitive parsing.  It replaces
 * the parallel logic that previously existed in both {@code MacroApertureRenderer}
 * (for rendering) and {@code MacroPrimitiveParser} (for bounds).  Each resulting
 * {@link MacroPrimitive} knows its own bounds <em>and</em> how to render itself.</p>
 *
 * <p>Call {@link #parse(MacroDefinition, Map, List)} once at aperture-instantiation
 * time (when the AD command is processed) and store the result in the
 * {@link com.varnernet.gerb4j.TemplateAperture}.</p>
 */
public final class MacroPrimitiveFactory {

    private MacroPrimitiveFactory() {}

    /**
     * Parse all primitives in {@code macro} using the supplied variable values.
     *
     * @param macro         The macro definition (holds raw primitive strings).
     * @param evaluatedVars Map of variable number → evaluated value (may be empty).
     * @param parameters    Raw parameter strings from the AD command (used as fallback
     *                      when a variable is not in {@code evaluatedVars}).
     * @return An unmodifiable list of resolved {@link MacroPrimitive} objects,
     *         in source order.  Comment primitives (type 0) are silently skipped.
     */
    public static List<MacroPrimitive> parse(MacroDefinition macro,
                                              Map<Integer, Double> evaluatedVars,
                                              List<String> parameters) {
        if (macro == null) return Collections.emptyList();
        Map<Integer, Double> vars = evaluatedVars != null ? evaluatedVars : Collections.emptyMap();
        List<String> params = parameters != null ? parameters : Collections.emptyList();

        List<MacroPrimitive> result = new ArrayList<>();
        for (String raw : macro.getPrimitives()) {
            try {
                MacroPrimitive p = parsePrimitive(raw, vars, params);
                if (p != null) result.add(p);
            } catch (Exception e) {
                System.err.println("[MacroPrimitiveFactory] Skipping malformed primitive \""
                        + raw + "\": " + e.getMessage());
            }
        }
        return Collections.unmodifiableList(result);
    }

    // ── Primitive dispatch ─────────────────────────────────────────────────────

    private static MacroPrimitive parsePrimitive(String raw,
                                                  Map<Integer, Double> vars,
                                                  List<String> params) {
        if (raw.endsWith("*")) raw = raw.substring(0, raw.length() - 1);
        String[] parts = raw.split(",");
        if (parts.length < 2) return null;

        String type = parts[0].trim();
        return switch (type) {
            case "0"  -> null;  // comment primitive — skip
            case "1"  -> parseCircle(parts, vars, params);
            case "20" -> parseVectorLine(parts, vars, params);
            case "21" -> parseCenterLine(parts, vars, params);
            case "4"  -> parseOutline(parts, vars, params);
            case "5"  -> parsePolygon(parts, vars, params);
            case "7"  -> parseThermal(parts, vars, params);
            default   -> null;
        };
    }

    // ── Per-type parsers ───────────────────────────────────────────────────────

    /** Type 1: {@code 1,exposure,diameter,centerX,centerY[,rotation]} */
    private static MacroPrimitive parseCircle(String[] p,
                                               Map<Integer, Double> vars,
                                               List<String> params) {
        if (p.length < 5) return null;
        boolean exposed  = val(p[1], vars, params) != 0.0;
        double diameter  = val(p[2], vars, params);
        double centerX   = val(p[3], vars, params);
        double centerY   = val(p[4], vars, params);
        double rotation  = p.length >= 6 ? val(p[5], vars, params) : 0.0;
        return new CircleMacroPrimitive(exposed, diameter, centerX, centerY, rotation);
    }

    /** Type 20: {@code 20,exposure,width,startX,startY,endX,endY,rotation} */
    private static MacroPrimitive parseVectorLine(String[] p,
                                                   Map<Integer, Double> vars,
                                                   List<String> params) {
        if (p.length < 8) return null;
        boolean exposed = val(p[1], vars, params) != 0.0;
        double width    = val(p[2], vars, params);
        double startX   = val(p[3], vars, params);
        double startY   = val(p[4], vars, params);
        double endX     = val(p[5], vars, params);
        double endY     = val(p[6], vars, params);
        double rotation = val(p[7], vars, params);
        return new VectorLineMacroPrimitive(exposed, width, startX, startY, endX, endY, rotation);
    }

    /** Type 21: {@code 21,exposure,width,height,centerX,centerY,rotation} */
    private static MacroPrimitive parseCenterLine(String[] p,
                                                   Map<Integer, Double> vars,
                                                   List<String> params) {
        if (p.length < 7) return null;
        boolean exposed = val(p[1], vars, params) != 0.0;
        double width    = val(p[2], vars, params);
        double height   = val(p[3], vars, params);
        double centerX  = val(p[4], vars, params);
        double centerY  = val(p[5], vars, params);
        double rotation = val(p[6], vars, params);
        return new CenterLineMacroPrimitive(exposed, width, height, centerX, centerY, rotation);
    }

    /**
     * Type 4: {@code 4,exposure,n,x1,y1,x2,y2,...,xn+1,yn+1,rotation}
     * The n+1ᵗʰ coordinate pair closes the outline back to the first vertex;
     * the last element is always the rotation angle.
     */
    private static MacroPrimitive parseOutline(String[] p,
                                                Map<Integer, Double> vars,
                                                List<String> params) {
        if (p.length < 6) return null;
        boolean exposed   = val(p[1], vars, params) != 0.0;
        int numVertices   = (int) val(p[2], vars, params);
        double rotation   = val(p[p.length - 1], vars, params);

        // n+1 coordinate pairs start at index 3, each pair is (x, y)
        int maxVertices = numVertices + 1;
        double[] xs = new double[maxVertices];
        double[] ys = new double[maxVertices];
        for (int i = 0; i < maxVertices; i++) {
            int xi = 3 + i * 2;
            int yi = 4 + i * 2;
            // Leave room for the trailing rotation field
            if (xi >= p.length - 1 || yi >= p.length - 1) break;
            xs[i] = val(p[xi], vars, params);
            ys[i] = val(p[yi], vars, params);
        }
        return new OutlineMacroPrimitive(exposed, xs, ys, rotation);
    }

    /** Type 5: {@code 5,exposure,numVertices,centerX,centerY,diameter,rotation} */
    private static MacroPrimitive parsePolygon(String[] p,
                                                Map<Integer, Double> vars,
                                                List<String> params) {
        if (p.length < 7) return null;
        boolean exposed  = val(p[1], vars, params) != 0.0;
        int numVertices  = (int) val(p[2], vars, params);
        double centerX   = val(p[3], vars, params);
        double centerY   = val(p[4], vars, params);
        double diameter  = val(p[5], vars, params);
        double rotation  = val(p[6], vars, params);
        return new PolygonMacroPrimitive(exposed, numVertices, centerX, centerY, diameter, rotation);
    }

    /** Type 7: {@code 7,centerX,centerY,outerDiameter,innerDiameter,gapThickness,rotation} */
    private static MacroPrimitive parseThermal(String[] p,
                                                Map<Integer, Double> vars,
                                                List<String> params) {
        if (p.length < 7) return null;
        double centerX     = val(p[1], vars, params);
        double centerY     = val(p[2], vars, params);
        double outerDia    = val(p[3], vars, params);
        double innerDia    = val(p[4], vars, params);
        double gapThick    = val(p[5], vars, params);
        double rotation    = val(p[6], vars, params);
        return new ThermalMacroPrimitive(centerX, centerY, outerDia, innerDia, gapThick, rotation);
    }

    // ── Expression evaluation ──────────────────────────────────────────────────

    /**
     * Evaluate a single primitive field.  The value may be:
     * <ul>
     *   <li>A simple decimal literal: {@code "0.5"}</li>
     *   <li>A simple variable reference: {@code "$3"}</li>
     *   <li>A complex expression: {@code "$1x$3-0.05"}</li>
     * </ul>
     * This is the single canonical implementation, replacing the duplicate
     * {@code parseValue()} methods that existed in {@code MacroApertureRenderer}
     * and {@code MacroPrimitiveParser}.
     */
    static double val(String expr, Map<Integer, Double> vars, List<String> params) {
        expr = expr.trim();
        // Fast path: plain decimal literal
        try { return Double.parseDouble(expr); } catch (NumberFormatException ignored) {}
        // Full expression evaluation with variable substitution
        return MacroExpressionEvaluator.DEFAULT.evaluateWithVariables(expr, params, vars);
    }
}

