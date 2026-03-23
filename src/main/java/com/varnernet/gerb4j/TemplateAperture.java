package com.varnernet.gerb4j;

import java.util.List;

public class TemplateAperture extends Aperture {
    private final String templateName;
    private final List<String> parameters;

    public TemplateAperture(final String id, final String templateName, final List<String> parameters) {
        super(id);
        this.templateName = templateName;
        this.parameters = parameters;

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
}
