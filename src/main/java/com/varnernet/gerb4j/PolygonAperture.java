package com.varnernet.gerb4j;

public class PolygonAperture extends Aperture {
    private String outerDiameter;
    private String vertices;
    private String rotation;
    private String holeDiameter;

    public PolygonAperture(final String id, final String outerDiameter, final String vertices, final String rotation, final String holeDiameter) {
        super(id);
        this.outerDiameter = outerDiameter;
        this.vertices = vertices;
        this.rotation = rotation;
        this.holeDiameter = holeDiameter;
    }
}
