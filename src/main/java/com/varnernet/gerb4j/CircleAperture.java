package com.varnernet.gerb4j;

public class CircleAperture extends Aperture {
    private final String diameter;
    private final String holeDiameter;

    public CircleAperture(final String id, final String diameter, final String holeDiameter) {
        super(id);
        this.diameter = diameter;
        this.holeDiameter = holeDiameter;
    }

}
