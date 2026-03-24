package com.varnernet.gerb4j;

import java.awt.geom.Point2D;

public class CircleAperture extends Aperture {
    private final Double diameter;
    private final Double holeDiameter;

    public CircleAperture(final String id, final String diameter, final String holeDiameter) {
        super(id);
        this.diameter = Double.parseDouble(diameter);
        if (null == holeDiameter) {
            this.holeDiameter = 0d;
        } else {
            this.holeDiameter = Double.parseDouble(holeDiameter);
        }
        this.setOrigin(new Point2D.Double(this.diameter / 2, this.diameter / 2));
    }

    public Double getDiameter() {
        return diameter;
    }

    public Double getHoleDiameter() {
        return holeDiameter;
    }
}
