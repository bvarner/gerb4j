package com.varnernet.gerb4j.macro;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import com.varnernet.gerb4j.CircleAperture;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.render.GerberOutputTarget;

/**
 * Gerber macro primitive type 20 — Vector Line.
 * Format: {@code 20,exposure,width,startX,startY,endX,endY,rotation}
 *
 * <p>Rendered as a stroked path using a circular aperture whose diameter equals
 * the line width, matching the behaviour of the Gerber spec.</p>
 */
final class VectorLineMacroPrimitive extends AbstractMacroPrimitive {

    private final double width;
    private final double startX, startY;
    private final double endX,   endY;
    private final double rotation;

    VectorLineMacroPrimitive(boolean exposed, double width,
                              double startX, double startY,
                              double endX,   double endY,
                              double rotation) {
        super(exposed);
        this.width    = width;
        this.startX   = startX;
        this.startY   = startY;
        this.endX     = endX;
        this.endY     = endY;
        this.rotation = rotation;
    }

    @Override
    public Rectangle2D getBounds() {
        double[] s = rotatePoint(startX, startY, rotation);
        double[] e = rotatePoint(endX,   endY,   rotation);
        double half = width / 2.0;
        double minX = Math.min(s[0], e[0]) - half;
        double maxX = Math.max(s[0], e[0]) + half;
        double minY = Math.min(s[1], e[1]) - half;
        double maxY = Math.max(s[1], e[1]) + half;
        return new Rectangle2D.Double(minX, minY, maxX - minX, maxY - minY);
    }

    @Override
    public void render(Point2D flashPoint, GerberOutputTarget target, Polarity polarity) {
        double[] s = rotatePoint(startX, startY, rotation);
        double[] e = rotatePoint(endX,   endY,   rotation);
        Path2D.Double path = new Path2D.Double();
        path.moveTo(flashPoint.getX() + s[0], flashPoint.getY() + s[1]);
        path.lineTo(flashPoint.getX() + e[0], flashPoint.getY() + e[1]);
        // Use a zero-id CircleAperture as the stroke; its diameter is the line width.
        target.drawPath(path, new CircleAperture("", String.valueOf(width), null),
                        effectivePolarity(polarity));
    }
}

