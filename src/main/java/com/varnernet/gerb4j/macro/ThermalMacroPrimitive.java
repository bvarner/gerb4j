package com.varnernet.gerb4j.macro;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.render.GerberOutputTarget;

/**
 * Gerber macro primitive type 7 — Thermal relief.
 * Format: {@code 7,centerX,centerY,outerDiameter,innerDiameter,gapThickness,rotation}
 *
 * <p>Per spec §4.5.1.7, a thermal relief is an annular ring (outer circle minus
 * inner circle) with <em>four gap cutouts</em> arranged in a cross pattern.
 * The cutouts are rendered as two overlapping CLEAR rectangles — one at
 * {@code rotation} degrees and one at {@code rotation + 90°} — each spanning
 * the full outer diameter with height {@code gapThickness}.</p>
 */
final class ThermalMacroPrimitive implements MacroPrimitive {

    private final double centerX, centerY;
    private final double outerDiameter;
    private final double innerDiameter;
    private final double gapThickness;
    private final double rotation;

    ThermalMacroPrimitive(double centerX, double centerY,
                           double outerDiameter, double innerDiameter,
                           double gapThickness, double rotation) {
        this.centerX       = centerX;
        this.centerY       = centerY;
        this.outerDiameter = outerDiameter;
        this.innerDiameter = innerDiameter;
        this.gapThickness  = gapThickness;
        this.rotation      = rotation;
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

        // 1. Outer disc
        target.drawCircle(center, outerDiameter, 0.0, polarity);

        // All cutouts use the opposite polarity
        Polarity clearPolarity = (polarity == Polarity.DARK) ? Polarity.CLEAR : Polarity.DARK;

        // 2. Inner hole
        target.drawCircle(center, innerDiameter, 0.0, clearPolarity);

        // 3. Four gap cutouts — two CLEAR rectangles crossing at 90°.
        //    Each spans the full outer diameter and is gapThickness wide.
        drawGapRect(center, outerDiameter, gapThickness, rotation,        target, clearPolarity);
        drawGapRect(center, outerDiameter, gapThickness, rotation + 90.0, target, clearPolarity);
    }

    /**
     * Draw a filled rectangle of size {@code length × gap} centred at {@code centre},
     * rotated CCW by {@code rotDeg} degrees.
     */
    private static void drawGapRect(Point2D centre, double length, double gap, double rotDeg,
                                     GerberOutputTarget target, Polarity polarity) {
        double hw = length / 2.0;
        double hg = gap    / 2.0;

        // Four corners in un-rotated local space
        double[][] local = {
            { -hw, -hg },
            {  hw, -hg },
            {  hw,  hg },
            { -hw,  hg },
        };

        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < 4; i++) {
            double[] rot = rotatePoint(local[i][0], local[i][1], rotDeg);
            double wx = centre.getX() + rot[0];
            double wy = centre.getY() + rot[1];
            if (i == 0) path.moveTo(wx, wy);
            else        path.lineTo(wx, wy);
        }
        path.closePath();
        target.drawRegion(path, polarity);
    }

    /** Rotate point (x,y) CCW by {@code degrees} about the origin. */
    private static double[] rotatePoint(double x, double y, double degrees) {
        if (degrees == 0.0) return new double[]{x, y};
        double r = Math.toRadians(degrees);
        double c = Math.cos(r), s = Math.sin(r);
        return new double[]{x * c - y * s, x * s + y * c};
    }
}


