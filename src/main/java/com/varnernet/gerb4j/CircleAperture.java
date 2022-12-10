package com.varnernet.gerb4j;

public class CircleAperture extends Aperture {
    private String diameter;
    private String holeDiameter;

    public CircleAperture(final String id, final String diameter, final String holeDiameter) {
        super(id);
        this.diameter = diameter;
        this.holeDiameter = holeDiameter;
    }

}
