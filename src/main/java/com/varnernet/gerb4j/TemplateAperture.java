package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.varnernet.gerb4j.macro.MacroPrimitive;
import com.varnernet.gerb4j.macro.MacroPrimitiveFactory;
import com.varnernet.gerb4j.render.GerberOutputTarget;

/**
 * A macro-based aperture (Gerber {@code %ADD…macroName…%}).
 *
 * <p>At construction time the macro's primitives are fully evaluated and parsed
 * into typed {@link MacroPrimitive} objects.  Subsequent calls to
 * {@link #getBounds()} and {@link #render(Point2D, GerberOutputTarget, Polarity)}
 * delegate directly to those objects — no raw string processing occurs at render
 * time and no external helper class is needed.</p>
 */
public class TemplateAperture extends Aperture {

    private final String templateName;
    private final List<String> parameters;
    private final MacroDefinition macro;
    private final Map<Integer, Double> evaluatedVariables;

    /** Pre-parsed, fully-resolved primitives ready for bounds and rendering. */
    private final List<MacroPrimitive> resolvedPrimitives;

    // ── Constructors ──────────────────────────────────────────────────────────

    /**
     * Full constructor — both macro and evaluated variables known at construction.
     * This is the preferred constructor; it produces a fully initialised object.
     */
    public TemplateAperture(final String id, final String templateName,
                             final List<String> parameters,
                             final MacroDefinition macro,
                             final Map<Integer, Double> evaluatedVariables) {
        super(id);
        this.templateName       = templateName;
        this.parameters         = parameters;
        this.macro              = macro;
        this.evaluatedVariables = evaluatedVariables != null
                                  ? Collections.unmodifiableMap(new HashMap<>(evaluatedVariables))
                                  : Collections.emptyMap();
        this.resolvedPrimitives = MacroPrimitiveFactory.parse(macro, this.evaluatedVariables, parameters);
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public String getTemplateName()                { return templateName; }
    public List<String> getParameters()            { return parameters; }
    public MacroDefinition getMacro()              { return macro; }
    public Map<Integer, Double> getEvaluatedVariables() {
        return evaluatedVariables;
    }
    /** Pre-parsed, resolved primitives (immutable list). */
    public List<MacroPrimitive> getResolvedPrimitives() { return resolvedPrimitives; }

    // ── Geometry ──────────────────────────────────────────────────────────────

    @Override
    public Rectangle2D getBounds() {
        Rectangle2D result = null;
        for (MacroPrimitive p : resolvedPrimitives) {
            Rectangle2D b = p.getBounds();
            if (b != null) {
                result = (result == null) ? b : result.createUnion(b);
            }
        }
        return result;
    }

    // ── Rendering ─────────────────────────────────────────────────────────────

    @Override
    public void render(Point2D flashPoint, GerberOutputTarget target, Polarity polarity) {
        if (resolvedPrimitives.isEmpty()) {
            // Fallback: draw a tiny circle so the flash is at least visible
            target.drawCircle(flashPoint, 0.1, 0.0, polarity);
            return;
        }
        for (MacroPrimitive p : resolvedPrimitives) {
            p.render(flashPoint, target, polarity);
        }
    }
}
