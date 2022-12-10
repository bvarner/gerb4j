package com.varnernet.gerb4j;

public class RectangleAperture extends Aperture {
    private String xSize;
    private String ySize;
    private String holeDiameter;

    public RectangleAperture(final String id, final String xSize, final String ySize, final String holeDiameter) {
        super(id);
        this.xSize = xSize;
        this.ySize = ySize;
        this.holeDiameter = holeDiameter;
    }

}
