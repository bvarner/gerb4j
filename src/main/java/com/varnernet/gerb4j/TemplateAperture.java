package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TemplateAperture extends Aperture {
    private final String templateName;
    private final List<String> parameters;
    private Map<Integer, Double> evaluatedVariables;
    private MacroDefinition macro;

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
     * Sets the evaluated macro variables (e.g., $5, $6, etc. with their calculated values)
     * @param evaluatedVariables Map of variable number to evaluated double value
     */
    public void setEvaluatedVariables(final Map<Integer, Double> evaluatedVariables) {
        this.evaluatedVariables = new HashMap<>(evaluatedVariables);
    }

    /**
     * Sets the macro definition to enable origin calculation
     * @param macro The MacroDefinition for this template aperture
     */
    public void setMacro(final MacroDefinition macro) {
        this.macro = macro;
        // Calculate origin when macro is set
        if (macro != null) {
            recalculateOrigin();
        }
    }

    /**
     * Recalculates the aperture origin based on macro primitives and evaluated variables
     */
    private void recalculateOrigin() {
        if (macro != null && !evaluatedVariables.isEmpty()) {
            Point2D.Double calculatedOrigin = (Point2D.Double) ApertureOriginCalculator.calculateOrigin(
                macro, 
                evaluatedVariables, 
                parameters
            );
            setOrigin(calculatedOrigin);
        }
    }

    /**
     * Gets the evaluated variables for this macro instance
     * @return Map of variable number to evaluated value, or empty map if not evaluated
     */
    public Map<Integer, Double> getEvaluatedVariables() {
        return new HashMap<>(evaluatedVariables);
    }

    /**
     * Gets a specific evaluated variable value
     * @param variableNumber The variable number (e.g., 5 for $5)
     * @return The evaluated value, or null if not found
     */
    public Double getEvaluatedVariable(final int variableNumber) {
        return evaluatedVariables.get(variableNumber);
    }
}


