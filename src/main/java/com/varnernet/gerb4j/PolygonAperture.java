package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import com.varnernet.gerb4j.render.GerberOutputTarget;

public class PolygonAperture extends Aperture {
    private final double outerDiameter;
    private final int vertices;
    private final double rotation;
    private final double holeDiameter;

    public PolygonAperture(final String id, final String outerDiameter, final String vertices,
                           final String rotation, final String holeDiameter) {
        super(id);
        this.outerDiameter = Double.parseDouble(outerDiameter);
        this.vertices = (int) Double.parseDouble(vertices);
        this.rotation = (rotation == null) ? 0.0 : Double.parseDouble(rotation);
        this.holeDiameter = (holeDiameter == null) ? 0.0 : Double.parseDouble(holeDiameter);
    }

    public double getDiameter() {
        return outerDiameter;
    }

    public int getNumVertices() {
        return vertices;
    }

    public double getRotation() {
        return rotation;
    }

    public double getHoleDiameter() {
        return holeDiameter;
    }

    /** Bounds centred at (0,0) — circumscribed circle of the polygon. */
    @Override
    public Rectangle2D getBounds() {
        double r = outerDiameter / 2.0;
        return new Rectangle2D.Double(-r, -r, outerDiameter, outerDiameter);
    }

    @Override
    public void render(Point2D flashPoint, GerberOutputTarget target, Polarity polarity) {
        target.drawPolygon(flashPoint, vertices, outerDiameter, rotation, polarity);
        if (holeDiameter > 0) {
            target.drawCircle(flashPoint, holeDiameter, 0.0, invertPolarity(polarity));
        }
    }
}
