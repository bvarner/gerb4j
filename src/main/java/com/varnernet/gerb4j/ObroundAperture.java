package com.varnernet.gerb4j;

public class ObroundAperture extends Aperture {
    private final String xSize;
    private final String ySize;
    private final String holeDiameter;

    public ObroundAperture(final String id, final String xSize, final String ySize, final String holeDiameter) {
        super(id);
        this.xSize = xSize;
        this.ySize = ySize;
        this.holeDiameter = holeDiameter;
    }

}
