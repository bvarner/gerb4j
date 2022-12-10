package com.varnernet.gerb4j;

public class PolygonAperture extends Aperture {
    private final String outerDiameter;
    private final String vertices;
    private final String rotation;
    private final String holeDiameter;

    public PolygonAperture(final String id, final String outerDiameter, final String vertices, final String rotation, final String holeDiameter) {
        super(id);
        this.outerDiameter = outerDiameter;
        this.vertices = vertices;
        this.rotation = rotation;
        this.holeDiameter = holeDiameter;
    }
}
