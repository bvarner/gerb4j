package com.varnernet.gerb4j;

import java.util.List;

public class TemplateAperture extends Aperture {
    private final String templateName;
    private final List<String> parameters;

    public TemplateAperture(final String id, final String templateName, final List<String> parameters) {
        super(id);
        this.templateName = templateName;
        this.parameters = parameters;
    }
}
