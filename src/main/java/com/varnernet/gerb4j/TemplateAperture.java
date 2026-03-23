package com.varnernet.gerb4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TemplateAperture extends Aperture {
    private final String templateName;
    private final List<String> parameters;
    private Map<Integer, Double> evaluatedVariables;

    public TemplateAperture(final String id, final String templateName, final List<String> parameters) {
        super(id);
        this.templateName = templateName;
        this.parameters = parameters;
        this.evaluatedVariables = new HashMap<>();

        // TODO: Handle origins for blocks and template apertures.
        // For template apertures, the origin (0,0) would be calculated based on the geometric center
        // of the expanded macro primitives with the given parameters substituted.
        // Since macro primitives are complex, origin calculation requires evaluating the macro expression
        // with substituted parameters and computing the bounding box of all resulting geometric shapes.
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


