package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import com.varnernet.gerb4j.render.GerberOutputTarget;

public class CircleAperture extends Aperture {
    private final double diameter;
    private final double holeDiameter;

    public CircleAperture(final String id, final String diameter, final String holeDiameter) {
        super(id);
        this.diameter = Double.parseDouble(diameter);
        this.holeDiameter = (holeDiameter == null) ? 0.0 : Double.parseDouble(holeDiameter);
    }

    public double getDiameter() {
        return diameter;
    }

    public double getHoleDiameter() {
        return holeDiameter;
    }

    /** Bounds centred at (0,0): a square enclosing the full diameter. */
    @Override
    public Rectangle2D getBounds() {
        double r = diameter / 2.0;
        return new Rectangle2D.Double(-r, -r, diameter, diameter);
    }

    /** Circle apertures are the standard drawing aperture; stroke width = diameter. */
    @Override
    public double getStrokeWidth() {
        return diameter;
    }

    @Override
    public void render(Point2D flashPoint, GerberOutputTarget target, Polarity polarity) {
        target.drawCircle(flashPoint, diameter, 0.0, polarity);
        if (holeDiameter > 0) {
            target.drawCircle(flashPoint, holeDiameter, 0.0, invertPolarity(polarity));
        }
    }
}
