package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.util.List;
import java.util.Map;
import com.varnernet.gerb4j.render.GerberOutputTarget;

/**
 * Renders Gerber macro apertures by expanding their primitives.
 *
 * <p>This class no longer requires a {@link GerberContext} — it operates purely
 * on the {@link MacroDefinition} and the evaluated variables that are already
 * stored in the {@link TemplateAperture}.  This removes an unnecessary dependency
 * on the God-object that previously caused the renderer to reach back through the
 * context to look up something the aperture already had.</p>
 *
 * <p>When a macro aperture is flashed via D03, this class:</p>
 * <ol>
 *   <li>Iterates through macro primitives</li>
 *   <li>Evaluates macro expressions with aperture parameters</li>
 *   <li>Renders each primitive at the flash location</li>
 * </ol>
 */
public class MacroApertureRenderer {

    /** Default no-argument constructor — no context needed. */
    public MacroApertureRenderer() {}

    /**
     * Renders a macro aperture at the specified location.
     *
     * @param macro           The macro definition to render
     * @param evaluatedVars   Pre-evaluated variable map ($1→value, …)
     * @param parameters      Raw parameter strings from the AD command
     * @param flashPoint      Flash position in Gerber coordinates
     * @param target          Output target
     * @param polarity        Effective polarity
     */
    public void renderMacroAperture(
            MacroDefinition macro,
            Map<Integer, Double> evaluatedVars,
            List<String> parameters,
            Point2D flashPoint,
            GerberOutputTarget target,
            Polarity polarity) {

        if (evaluatedVars == null || evaluatedVars.isEmpty()) {
            try {
                evaluatedVars = macro.evaluateVariables(parameters);
            } catch (Exception e) {
                // Log warning and fall back to a tiny circle so the flash is visible
                System.err.println("[MacroApertureRenderer] Failed to evaluate variables for macro "
                        + macro.getName() + ": " + e.getMessage());
                target.drawCircle(flashPoint, 0.1, 0.0, polarity);
                return;
            }
        }

        for (String primitiveDef : macro.getPrimitives()) {
            renderPrimitive(primitiveDef, flashPoint, evaluatedVars, parameters, target, polarity);
        }
    }

    /**
     * Convenience overload for the legacy {@link TemplateAperture}-based call site.
     */
    public void renderMacroAperture(
            TemplateAperture template,
            Point2D flashPoint,
            GerberOutputTarget target,
            Polarity polarity) {
        MacroDefinition macro = template.getMacro();
        if (macro == null) {
            target.drawCircle(flashPoint, 0.1, 0.0, polarity);
            return;
        }
        renderMacroAperture(macro, template.getEvaluatedVariables(),
                            template.getParameters(), flashPoint, target, polarity);
    }

    // -----------------------------------------------------------------------
    // Primitive rendering
    // -----------------------------------------------------------------------

    private void renderPrimitive(
            String primitiveDefinition,
            Point2D flashPoint,
            Map<Integer, Double> evaluatedVars,
            List<String> parameters,
            GerberOutputTarget target,
            Polarity polarity) {

        try {
            if (primitiveDefinition.endsWith("*")) {
                primitiveDefinition = primitiveDefinition.substring(0, primitiveDefinition.length() - 1);
            }
            String[] parts = primitiveDefinition.split(",");
            if (parts.length < 2) return;

            String type = parts[0].trim();
            if (type.equals("0")) return; // comment primitive

            switch (type) {
                case "1":  renderCirclePrimitive(parts, flashPoint, evaluatedVars, parameters, target, polarity); break;
                case "20": renderVectorLinePrimitive(parts, flashPoint, evaluatedVars, parameters, target, polarity); break;
                case "21": renderCenterLinePrimitive(parts, flashPoint, evaluatedVars, parameters, target, polarity); break;
                case "4":  renderOutlinePrimitive(parts, flashPoint, evaluatedVars, parameters, target, polarity); break;
                case "5":  renderPolygonPrimitive(parts, flashPoint, evaluatedVars, parameters, target, polarity); break;
                case "7":  renderThermalPrimitive(parts, flashPoint, evaluatedVars, parameters, target, polarity); break;
            }
        } catch (Exception e) {
            // Log a warning rather than silently swallowing the error
            System.err.println("[MacroApertureRenderer] Skipping malformed primitive \""
                    + primitiveDefinition + "\": " + e.getMessage());
        }
    }

    /**
     * Determine the effective polarity based on the primitive's exposure field.
     * exposure=1 → use the aperture's polarity as-is (dark=add, clear=subtract).
     * exposure=0 → invert the polarity (CLEAR cuts into DARK, DARK adds over CLEAR).
     */
    private Polarity effectivePolarity(double exposure, Polarity base) {
        if (exposure == 0.0) {
            return (base == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;
        }
        return base;
    }

    /** Type 1: Circle — 1,exposure,diameter,centerX,centerY[,rotation] */
    private void renderCirclePrimitive(String[] parts, Point2D flashPoint,
            Map<Integer, Double> ev, List<String> params,
            GerberOutputTarget target, Polarity polarity) {
        if (parts.length < 5) return;
        double exposure = parseValue(parts[1], ev, params);
        double diameter = parseValue(parts[2], ev, params);
        double centerX  = parseValue(parts[3], ev, params);
        double centerY  = parseValue(parts[4], ev, params);
        double rotation = (parts.length >= 6) ? parseValue(parts[5], ev, params) : 0.0;
        // Rotate center point around the macro origin (0,0) per Gerber spec,
        // then translate to flash position.
        double[] rotated = rotatePoint(centerX, centerY, rotation);
        Point2D center = new Point2D.Double(flashPoint.getX() + rotated[0], flashPoint.getY() + rotated[1]);
        target.drawCircle(center, diameter, 0.0, effectivePolarity(exposure, polarity));
    }

    /** Type 20: Vector line — 20,exposure,width,startX,startY,endX,endY,rotation */
    private void renderVectorLinePrimitive(String[] parts, Point2D flashPoint,
            Map<Integer, Double> ev, List<String> params,
            GerberOutputTarget target, Polarity polarity) {
        if (parts.length < 8) return;
        double exposure = parseValue(parts[1], ev, params);
        double width = parseValue(parts[2], ev, params);
        double x1    = parseValue(parts[3], ev, params);
        double y1    = parseValue(parts[4], ev, params);
        double x2    = parseValue(parts[5], ev, params);
        double y2    = parseValue(parts[6], ev, params);
        double rotation = parseValue(parts[7], ev, params);

        double[] start = rotatePoint(x1, y1, rotation);
        double[] end   = rotatePoint(x2, y2, rotation);

        java.awt.geom.Path2D.Double path = new java.awt.geom.Path2D.Double();
        path.moveTo(flashPoint.getX() + start[0], flashPoint.getY() + start[1]);
        path.lineTo(flashPoint.getX() + end[0], flashPoint.getY() + end[1]);
        CircleAperture lineAperture = new CircleAperture("", String.valueOf(width), null);
        target.drawPath(path, lineAperture, effectivePolarity(exposure, polarity));
    }

    /** Type 21: Center line — 21,exposure,width,height,centerX,centerY,rotation */
    private void renderCenterLinePrimitive(String[] parts, Point2D flashPoint,
            Map<Integer, Double> ev, List<String> params,
            GerberOutputTarget target, Polarity polarity) {
        if (parts.length < 7) return;
        double exposure = parseValue(parts[1], ev, params);
        double width   = parseValue(parts[2], ev, params);
        double height  = parseValue(parts[3], ev, params);
        double centerX = parseValue(parts[4], ev, params);
        double centerY = parseValue(parts[5], ev, params);
        double rotation = parseValue(parts[6], ev, params);

        java.awt.geom.Path2D.Double path = rotatedRectPath(
            flashPoint.getX(), flashPoint.getY(), centerX, centerY, width, height, rotation);
        target.drawRegion(path, effectivePolarity(exposure, polarity));
    }

    /**
     * Type 4: Outline — 4,exposure,n,x1,y1,...,xn+1,yn+1,rotation
     * n+1 coordinate pairs listed (the last is the closure back to first vertex).
     */
    private void renderOutlinePrimitive(String[] parts, Point2D flashPoint,
            Map<Integer, Double> ev, List<String> params,
            GerberOutputTarget target, Polarity polarity) {
        if (parts.length < 6) return;
        double exposure    = parseValue(parts[1], ev, params);
        int    numVertices = (int) parseValue(parts[2], ev, params);
        double rotation    = parseValue(parts[parts.length - 1], ev, params); // Last parameter is rotation

        java.awt.geom.Path2D.Double path = new java.awt.geom.Path2D.Double();
        boolean first = true;
        // Read all n+1 coordinate pairs (the closure vertex is included for accuracy)
        for (int i = 0; i <= numVertices; i++) {
            int xIdx = 3 + i * 2;
            int yIdx = 4 + i * 2;
            if (xIdx >= parts.length - 1 || yIdx >= parts.length - 1) break; // Leave room for rotation
            double x = parseValue(parts[xIdx], ev, params);
            double y = parseValue(parts[yIdx], ev, params);
            double[] rot = rotatePoint(x, y, rotation);
            if (first) { path.moveTo(flashPoint.getX() + rot[0], flashPoint.getY() + rot[1]); first = false; }
            else        { path.lineTo(flashPoint.getX() + rot[0], flashPoint.getY() + rot[1]); }
        }
        path.closePath();

        // Outline is filled (region); draw as a filled region via drawRegion
        target.drawRegion(path, effectivePolarity(exposure, polarity));
    }

    /** Type 5: Polygon — 5,exposure,numVertices,centerX,centerY,diameter,rotation */
    private void renderPolygonPrimitive(String[] parts, Point2D flashPoint,
            Map<Integer, Double> ev, List<String> params,
            GerberOutputTarget target, Polarity polarity) {
        if (parts.length < 7) return;
        double exposure    = parseValue(parts[1], ev, params);
        int    numVertices = (int) parseValue(parts[2], ev, params);
        double centerX     = parseValue(parts[3], ev, params);
        double centerY     = parseValue(parts[4], ev, params);
        double diameter    = parseValue(parts[5], ev, params);
        double rotation    = (parts.length > 6) ? parseValue(parts[6], ev, params) : 0.0;
        Point2D center = new Point2D.Double(flashPoint.getX() + centerX, flashPoint.getY() + centerY);
        target.drawPolygon(center, numVertices, diameter, rotation, effectivePolarity(exposure, polarity));
    }

    /**
     * Type 7: Thermal — 7,centerX,centerY,outerDiameter,innerDiameter,gapThickness,rotation
     *
     * Rendered as outer circle (DARK) minus inner circle (CLEAR) plus 4 gap cutouts.
     * For simplicity the gap cutouts are omitted; the donut shape is approximated via
     * the two circles with correct polarity handling.
     */
    private void renderThermalPrimitive(String[] parts, Point2D flashPoint,
            Map<Integer, Double> ev, List<String> params,
            GerberOutputTarget target, Polarity polarity) {
        if (parts.length < 6) return;
        // Correct parameter order per spec: 7, centerX, centerY, outerDia, innerDia, gap, rotation
        double centerX      = parseValue(parts[1], ev, params);
        double centerY      = parseValue(parts[2], ev, params);
        double outerDia     = parseValue(parts[3], ev, params);
        double innerDia     = parseValue(parts[4], ev, params);
        // parts[5] = gapThickness (used for gap cutout rendering — future work)
        // parts[6] = rotation (future work)

        Point2D center = new Point2D.Double(flashPoint.getX() + centerX, flashPoint.getY() + centerY);

        // Draw outer ring (DARK circle)
        target.drawCircle(center, outerDia, 0.0, polarity);
        // Cut out inner hole (CLEAR circle)
        Polarity clear = (polarity == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;
        target.drawCircle(center, innerDia, 0.0, clear);
    }

    // -----------------------------------------------------------------------
    // Coordinate helpers
    // -----------------------------------------------------------------------

    /**
     * Rotate point (x, y) counter-clockwise by {@code degrees} about the
     * aperture origin (0, 0).  Positive angles are CCW per the Gerber spec.
     */
    private static double[] rotatePoint(double x, double y, double degrees) {
        if (degrees == 0.0) return new double[]{x, y};
        double r = Math.toRadians(degrees);
        double c = Math.cos(r), s = Math.sin(r);
        return new double[]{x * c - y * s, x * s + y * c};
    }

    /**
     * Build a filled rectangle path in Gerber world coordinates,
     * rotated {@code degrees} CCW about the aperture origin.
     *
     * @param flashX  Flash-point X in Gerber units
     * @param flashY  Flash-point Y in Gerber units
     * @param cx      Rectangle centre X in aperture-local space
     * @param cy      Rectangle centre Y in aperture-local space
     * @param w       Full width
     * @param h       Full height
     * @param degrees Rotation angle (CCW, degrees)
     */
    private static java.awt.geom.Path2D.Double rotatedRectPath(
            double flashX, double flashY,
            double cx, double cy,
            double w, double h, double degrees) {
        double hw = w / 2, hh = h / 2;
        double[][] local = {
            {cx - hw, cy - hh},
            {cx + hw, cy - hh},
            {cx + hw, cy + hh},
            {cx - hw, cy + hh}
        };
        java.awt.geom.Path2D.Double path = new java.awt.geom.Path2D.Double();
        for (int i = 0; i < 4; i++) {
            double[] rot = rotatePoint(local[i][0], local[i][1], degrees);
            if (i == 0) path.moveTo(flashX + rot[0], flashY + rot[1]);
            else        path.lineTo(flashX + rot[0], flashY + rot[1]);
        }
        path.closePath();
        return path;
    }

    // -----------------------------------------------------------------------
    // Value parsing
    // -----------------------------------------------------------------------

    /**
     * Parses a primitive field value which may be:
     *  - A simple number ("0.5")
     *  - A simple variable reference ("$3")
     *  - A complex expression ("$9x$3", "0-$7", "$1/2")
     *
     * Complex expressions are evaluated via MacroExpressionEvaluator.
     */
    private double parseValue(String value, Map<Integer, Double> evaluatedVars,
                              List<String> parameters) {
        value = value.trim();
        // Fast path: simple decimal literal
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ignored) {}

        // Full expression evaluation with variable substitution
        try {
            return MacroExpressionEvaluator.DEFAULT.evaluateWithVariables(
                    value, parameters, evaluatedVars);
        } catch (Exception e) {
            throw new NumberFormatException("Cannot evaluate macro expression: " + value);
        }
    }
}
