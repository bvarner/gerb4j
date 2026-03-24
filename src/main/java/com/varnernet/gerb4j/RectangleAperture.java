package com.varnernet.gerb4j;

import java.awt.geom.Point2D;

public class RectangleAperture extends Aperture {
    private final Double xSize;
    private final Double ySize;
    private final Double holeDiameter;

    public RectangleAperture(final String id, final String xSize, final String ySize, final String holeDiameter) {
        super(id);
        this.xSize = Double.parseDouble(xSize);
        this.ySize = Double.parseDouble(ySize);
        if (null == holeDiameter) {
            this.holeDiameter = 0d;
        } else {
            this.holeDiameter = Double.parseDouble(holeDiameter);
        }
        this.setOrigin(new Point2D.Double(this.xSize / 2, this.ySize / 2));
    }

    public Double getWidth() {
        return xSize;
    }

    public Double getHeight() {
        return ySize;
    }

    public Double getHoleDiameter() {
        return holeDiameter;
    }
}
