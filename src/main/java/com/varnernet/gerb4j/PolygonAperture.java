package com.varnernet.gerb4j;

import java.awt.geom.Point2D;

public class PolygonAperture extends Aperture {
    private final Double outerDiameter;
    private final Double vertices;
    private final Double rotation;
    private final Double holeDiameter;

    public PolygonAperture(final String id, final String outerDiameter, final String vertices, final String rotation, final String holeDiameter) {
        super(id);
        this.outerDiameter = Double.parseDouble(outerDiameter);
        this.vertices = Double.parseDouble(vertices);
        if (null == rotation) {
            this.rotation = 0d;
        } else {
            this.rotation = Double.parseDouble(rotation);
        }
        if (null == holeDiameter) {
            this.holeDiameter = 0d;
        } else {
            this.holeDiameter = Double.parseDouble(holeDiameter);
        }
        this.setOrigin(new Point2D.Double(this.outerDiameter / 2, this.outerDiameter / 2));
    }

    public Double getDiameter() {
        return outerDiameter;
    }

    public int getNumVertices() {
        return vertices.intValue();
    }

    public Double getRotation() {
        return rotation;
    }

    public Double getHoleDiameter() {
        return holeDiameter;
    }
}
