package com.varnernet.gerb4j.macro;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.render.GerberOutputTarget;

/**
 * Gerber macro primitive type 7 — Thermal relief.
 * Format: {@code 7,centerX,centerY,outerDiameter,innerDiameter,gapThickness,rotation}
 *
 * <p>Rendered as an outer DARK circle with an inner CLEAR hole.
 * Gap cutouts are noted for future work.</p>
 */
final class ThermalMacroPrimitive implements MacroPrimitive {

    private final double centerX, centerY;
    private final double outerDiameter;
    private final double innerDiameter;
    // gapThickness and rotation stored for future gap-cutout rendering
    @SuppressWarnings("unused")
    private final double gapThickness;
    @SuppressWarnings("unused")
    private final double rotation;

    ThermalMacroPrimitive(double centerX, double centerY,
                           double outerDiameter, double innerDiameter,
                           double gapThickness, double rotation) {
        this.centerX      = centerX;
        this.centerY      = centerY;
        this.outerDiameter = outerDiameter;
        this.innerDiameter = innerDiameter;
        this.gapThickness = gapThickness;
        this.rotation     = rotation;
    }

    @Override
    public Rectangle2D getBounds() {
        double r = outerDiameter / 2.0;
        return new Rectangle2D.Double(centerX - r, centerY - r, outerDiameter, outerDiameter);
    }

    @Override
    public void render(Point2D flashPoint, GerberOutputTarget target, Polarity polarity) {
        Point2D center = new Point2D.Double(
                flashPoint.getX() + centerX,
                flashPoint.getY() + centerY);
        // Outer ring (inherits caller's polarity)
        target.drawCircle(center, outerDiameter, 0.0, polarity);
        // Inner cutout (always the opposite polarity)
        Polarity clearPolarity = polarity == Polarity.DARK ? Polarity.CLEAR : Polarity.DARK;
        target.drawCircle(center, innerDiameter, 0.0, clearPolarity);
        // TODO: render gap cutouts using gapThickness and rotation
    }
}

