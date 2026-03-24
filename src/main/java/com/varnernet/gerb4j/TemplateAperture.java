package com.varnernet.gerb4j;

import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A macro-based aperture (Gerber %ADD…macroName…%).
 *
 * <p>The aperture's geometry is defined by a {@link MacroDefinition} and a set
 * of parameter values.  {@link #getBounds()} computes the bounding box by
 * expanding the macro's primitives — no external calculator needed.</p>
 *
 * <p>Two-phase initialisation is required because the macro definition may not
 * be known at parse time: construct first, then call {@link #setMacro(MacroDefinition)}
 * once the macro has been registered in the context.</p>
 */
public class TemplateAperture extends Aperture {
    private final String templateName;
    private final List<String> parameters;
    private Map<Integer, Double> evaluatedVariables;
    private MacroDefinition macro;

    /** Cached bounds, computed (lazily) when the macro is set. */
    private Rectangle2D cachedBounds;

    public TemplateAperture(final String id, final String templateName, final List<String> parameters) {
        super(id);
        this.templateName = templateName;
        this.parameters = parameters;
        this.evaluatedVariables = new HashMap<>();
    }

    public String getTemplateName() {
        return templateName;
    }

    public List<String> getParameters() {
        return parameters;
    }

    /**
     * Sets the evaluated macro variables ($1, $2, … with their computed values).
     * Must be called before {@link #setMacro(MacroDefinition)} for bounds to be accurate.
     */
    public void setEvaluatedVariables(final Map<Integer, Double> evaluatedVariables) {
        this.evaluatedVariables = new HashMap<>(evaluatedVariables);
        this.cachedBounds = null; // invalidate cache
    }

    /**
     * Binds the macro definition and immediately computes the bounding box.
     */
    public void setMacro(final MacroDefinition macro) {
        this.macro = macro;
        this.cachedBounds = null; // force recompute
    }

    /**
     * Returns the bounding box of this macro aperture in flash-relative coordinates.
     *
     * <p>Macro primitives are rendered at {@code flashPoint + primitiveOffset}, so
     * the raw union of primitive bounds is already expressed relative to the flash
     * point.  Callers compute the world-space extent as
     * {@code flashX + getBounds().getMinX()} etc., which is consistent with how
     * {@link com.varnernet.gerb4j.MacroApertureRenderer} places each primitive.</p>
     */
    @Override
    public Rectangle2D getBounds() {
        if (macro == null) return null;
        if (cachedBounds != null) return cachedBounds;

        MacroPrimitiveParser parser = new MacroPrimitiveParser();
        Rectangle2D raw = null;
        for (String primitive : macro.getPrimitives()) {
            Rectangle2D primBounds = parser.getBounds(primitive, evaluatedVariables, parameters);
            if (primBounds != null) {
                raw = (raw == null) ? primBounds : raw.createUnion(primBounds);
            }
        }

        if (raw == null) return null;

        cachedBounds = raw;
        return cachedBounds;
    }

    /**
     * Gets the evaluated variables for this macro instance.
     */
    public Map<Integer, Double> getEvaluatedVariables() {
        return new HashMap<>(evaluatedVariables);
    }
}
