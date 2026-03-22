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
        // For template apertures, it looks like it's the geometric center of the bounds of the template primitives?
        // But that doesn't make sense. Something tells me template apertures may be fairly ... rare?
    }
}
