package com.varnernet.gerb4j.render;

import java.awt.*;
import java.awt.geom.*;
import com.varnernet.gerb4j.Aperture;
import com.varnernet.gerb4j.CircleAperture;
import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;

/**
 * Graphics2D implementation of GerberOutputTarget.
 * Renders Gerber output to a Java2D Graphics2D context.
 */
public class Graphics2DTarget implements GerberOutputTarget {
    
    private Graphics2D g2d;
    private double scale;
    private Color darkColor;
    private Color clearColor;
    
    private AffineTransform baseTransform;
    private AffineTransform currentTransform;
    
    // Store bounds for coordinate transformation
    private double minX = Double.POSITIVE_INFINITY;
    private double minY = Double.POSITIVE_INFINITY;
    private double maxY = Double.NEGATIVE_INFINITY;
    
    public Graphics2DTarget(Graphics2D g2d, double scale) {
        this(g2d, scale, Color.BLACK, Color.WHITE);
    }
    
    public Graphics2DTarget(Graphics2D g2d, double scale, Color darkColor, Color clearColor) {
        this(g2d, scale, darkColor, clearColor, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY);
    }
    
    /**
     * Constructor with explicit Y-axis bounds for coordinate transformation.
     * 
     * Gerber uses a coordinate system where Y increases upward (mathematical convention),
     * but Java Graphics2D uses screen coordinates where Y increases downward.
     * To properly render, we need to flip the Y axis.
     * 
     * @param g2d The Graphics2D context
     * @param scale The scale factor (pixels per unit)
     * @param darkColor Color for DARK polarity
     * @param clearColor Color for CLEAR polarity
     * @param minY Minimum Y coordinate in Gerber space
     * @param maxY Maximum Y coordinate in Gerber space
     */
    public Graphics2DTarget(Graphics2D g2d, double scale, Color darkColor, Color clearColor, 
                           double minY, double maxY) {
        this(g2d, scale, darkColor, clearColor,
             Double.POSITIVE_INFINITY, minY, maxY);
    }

    /**
     * Constructor with full Gerber-space bounds for coordinate transformation.
     *
     * <p>Translates the Gerber coordinate origin so that {@code (minX, minY)}
     * maps to the bottom-left of the Graphics2D viewport, and flips the Y axis
     * so that Gerber Y-up becomes screen Y-down.</p>
     *
     * @param g2d        The Graphics2D context (caller should pre-translate for margins)
     * @param scale      Scale factor (pixels per Gerber unit)
     * @param darkColor  Color for DARK polarity
     * @param clearColor Color for CLEAR polarity
     * @param bounds     Gerber-space bounding rectangle
     */
    public Graphics2DTarget(Graphics2D g2d, double scale, Color darkColor, Color clearColor,
                           Rectangle2D bounds) {
        this(g2d, scale, darkColor, clearColor,
             bounds.getMinX(), bounds.getMinY(), bounds.getMaxY());
    }

    /**
     * Internal constructor — all others delegate here.
     */
    private Graphics2DTarget(Graphics2D g2d, double scale, Color darkColor, Color clearColor,
                            double minX, double minY, double maxY) {
        this.g2d = g2d;
        this.scale = scale;
        this.darkColor = darkColor;
        this.clearColor = clearColor;
        this.minX = minX;
        this.minY = minY;
        this.maxY = maxY;
        
        // Save the base transform with Y-axis flip applied
        this.baseTransform = g2d.getTransform();
        this.currentTransform = new AffineTransform(baseTransform);
        
        // Apply coordinate transformation if we have valid bounds
        if (minY < Double.POSITIVE_INFINITY && maxY > Double.NEGATIVE_INFINITY) {
            applyCoordinateTransform();
        }
        
        // Set up rendering hints
        // Disable anti-aliasing for pixel-perfect rendering in tests
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, 
                            RenderingHints.VALUE_ANTIALIAS_OFF);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, 
                            RenderingHints.VALUE_RENDER_SPEED);
    }
    
    /**
     * Apply coordinate transformation from Gerber space to screen space.
     *
     * <ul>
     *   <li>Translates so that {@code (minX, maxY)} maps to screen {@code (0, 0)}</li>
     *   <li>Flips Y so that Gerber Y-up becomes screen Y-down</li>
     * </ul>
     */
    private void applyCoordinateTransform() {
        AffineTransform t = new AffineTransform();
        
        // Translate: shift minX to 0, shift maxY to 0 (before the Y-flip)
        double dx = (minX < Double.POSITIVE_INFINITY) ? -minX * scale : 0;
        t.translate(dx, maxY * scale);
        
        // Flip Y: scale Y by -1 to reverse direction
        t.scale(1, -1);
        
        // Compose with the existing base transform
        AffineTransform newBaseTransform = new AffineTransform(baseTransform);
        newBaseTransform.concatenate(t);
        
        baseTransform = newBaseTransform;
        currentTransform = new AffineTransform(newBaseTransform);
        g2d.setTransform(baseTransform);
    }
    
    @Override
    public void drawCircle(Point2D center, double diameter, double rotationDegrees, Polarity polarity) {
        // Save current state
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);

        setColor(g2d, polarity);
        
        // Apply rotation if any
        AffineTransform shapeTransform = new AffineTransform();
        if (rotationDegrees != 0) {
            shapeTransform.rotate(Math.toRadians(rotationDegrees), center.getX() * scale, center.getY() * scale);
        }
        g2d.transform(shapeTransform);
        
        double radius = diameter * scale / 2.0;
        Shape circle = new Ellipse2D.Double(
            (center.getX() * scale) - radius,
            (center.getY() * scale) - radius,
            diameter * scale,
            diameter * scale
        );
        g2d.fill(circle);

        // Restore original transform
        g2d.setTransform(originalTransform);
    }
    
    @Override
    public void drawRectangle(Point2D center, double width, double height, double rotationDegrees, Polarity polarity) {
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);
        
        setColor(g2d, polarity);
        
        // Apply rotation if any
        AffineTransform shapeTransform = new AffineTransform();
        if (rotationDegrees != 0) {
            shapeTransform.rotate(Math.toRadians(rotationDegrees), center.getX() * scale, center.getY() * scale);
        }
        g2d.transform(shapeTransform);
        
        double scaledWidth = width * scale;
        double scaledHeight = height * scale;
        Shape rect = new Rectangle2D.Double(
            (center.getX() * scale) - scaledWidth / 2.0,
            (center.getY() * scale) - scaledHeight / 2.0,
            scaledWidth,
            scaledHeight
        );
        g2d.fill(rect);
        
        g2d.setTransform(originalTransform);
    }
    
    @Override
    public void drawObround(Point2D center, double width, double height, double rotationDegrees, Polarity polarity) {
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);
        
        setColor(g2d, polarity);
        
        // Apply rotation if any
        AffineTransform shapeTransform = new AffineTransform();
        if (rotationDegrees != 0) {
            shapeTransform.rotate(Math.toRadians(rotationDegrees), center.getX() * scale, center.getY() * scale);
        }
        g2d.transform(shapeTransform);
        
        double scaledWidth = width * scale;
        double scaledHeight = height * scale;
        double cornerRadius = Math.min(scaledWidth, scaledHeight) / 2.0;
        
        Shape obround = new RoundRectangle2D.Double(
            (center.getX() * scale) - scaledWidth / 2.0,
            (center.getY() * scale) - scaledHeight / 2.0,
            scaledWidth,
            scaledHeight,
            cornerRadius,
            cornerRadius
        );
        g2d.fill(obround);
        
        g2d.setTransform(originalTransform);
    }
    
    @Override
    public void drawPolygon(Point2D center, int numVertices, double diameter, double rotationDegrees, Polarity polarity) {
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);

        setColor(g2d, polarity);

        double radius = diameter * scale / 2.0;
        double startAngle = Math.toRadians(rotationDegrees);
        Path2D.Double path = new Path2D.Double();

        for (int i = 0; i < numVertices; i++) {
            double angle = startAngle + 2 * Math.PI * i / numVertices;
            double x = (center.getX() * scale) + radius * Math.cos(angle);
            double y = (center.getY() * scale) + radius * Math.sin(angle);
            if (i == 0) path.moveTo(x, y);
            else        path.lineTo(x, y);
        }
        path.closePath();
        g2d.fill(path);

        g2d.setTransform(originalTransform);
    }
    
    @Override
    public void drawPath(Path2D.Double path, Aperture aperture, Polarity polarity) {
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);
        
        setColor(g2d, polarity);
        
        float strokeWidth = (float) (aperture.getStrokeWidth() * scale);
        g2d.setStroke(new BasicStroke(
            strokeWidth > 0 ? strokeWidth : 1.0f,
            BasicStroke.CAP_ROUND,
            BasicStroke.JOIN_ROUND
        ));
        
        // Scale the path
        AffineTransform pathTransform = new AffineTransform();
        pathTransform.scale(scale, scale);
        Path2D.Double scaledPath = new Path2D.Double(path, pathTransform);
        
        g2d.draw(scaledPath);
        
        g2d.setTransform(originalTransform);
    }
    
    @Override
    public void drawRegion(Path2D.Double region, Polarity polarity) {
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);
        
        setColor(g2d, polarity);
        
        // Scale the region
        AffineTransform regionTransform = new AffineTransform();
        regionTransform.scale(scale, scale);
        Path2D.Double scaledRegion = new Path2D.Double(region, regionTransform);
        
        g2d.fill(scaledRegion);
        
        g2d.setTransform(originalTransform);
    }
    
    @Override
    public void setTransformation(Double rotationDegrees, Double scaleFactor, Mirror mirroring) {
        currentTransform = new AffineTransform(baseTransform);
        
        // Apply rotation
        if (rotationDegrees != null && rotationDegrees != 0) {
            currentTransform.rotate(Math.toRadians(rotationDegrees));
        }
        
        // Apply scaling
        if (scaleFactor != null && scaleFactor != 1.0) {
            currentTransform.scale(scaleFactor, scaleFactor);
        }
        
        // Apply mirroring
        if (mirroring != null && mirroring != Mirror.NONE) {
            if (mirroring == Mirror.X) {
                currentTransform.scale(-1, 1);
            } else if (mirroring == Mirror.Y) {
                currentTransform.scale(1, -1);
            } else if (mirroring == Mirror.XY) {
                currentTransform.scale(-1, -1);
            }
        }
    }
    
    @Override
    public void clearTransformation() {
        currentTransform = new AffineTransform(baseTransform);
    }
    
    /**
     * Set color based on polarity
     */
    private void setColor(Graphics2D g2d, Polarity polarity) {
        if (polarity == Polarity.DARK) {
            g2d.setColor(darkColor);
        } else if (polarity == Polarity.CLEAR) {
            g2d.setColor(clearColor);
        }
    }
    
    /**
     * Set the scale factor for coordinate conversion
     */
    public void setScale(double scale) {
        this.scale = scale;
    }
    
    /**
     * Set the color for dark polarity
     */
    public void setDarkColor(Color color) {
        this.darkColor = color;
    }
    
    /**
     * Set the color for clear polarity
     */
    public void setClearColor(Color color) {
        this.clearColor = color;
    }
    
    @Override
    public void drawArc(Point2D startPoint, Point2D endPoint, Point2D centerOffset,
                       Aperture aperture, Polarity polarity, boolean clockwise) {
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);
        
        setColor(g2d, polarity);
        
        // Arc centre = startPoint + centerOffset (offset is relative to start)
        Point2D arcCenter = new Point2D.Double(
            startPoint.getX() + centerOffset.getX(),
            startPoint.getY() + centerOffset.getY()
        );
        
        // Radius from startPoint to centre
        double radius = startPoint.distance(arcCenter);
        
        // ── Angles in Gerber space (Y-up, CCW positive) ──────────────────────
        // atan2 gives the correct mathematical angle in a Y-up coordinate system.
        double startAngle_gerber = Math.atan2(startPoint.getY() - arcCenter.getY(),
                                              startPoint.getX() - arcCenter.getX());
        double endAngle_gerber   = Math.atan2(endPoint.getY()   - arcCenter.getY(),
                                              endPoint.getX()   - arcCenter.getX());
        
        // Compute the signed angular extent in Gerber Y-up space
        double gerberExtent;
        if (clockwise) {
            // G02: CW → decreasing angle → negative extent
            gerberExtent = endAngle_gerber - startAngle_gerber;
            if (gerberExtent >= 0) gerberExtent -= 2 * Math.PI;
            if (gerberExtent == 0)  gerberExtent = -2 * Math.PI;  // full-circle CW
        } else {
            // G03: CCW → increasing angle → positive extent
            gerberExtent = endAngle_gerber - startAngle_gerber;
            if (gerberExtent <= 0) gerberExtent += 2 * Math.PI;
            if (gerberExtent == 0)  gerberExtent = 2 * Math.PI;   // full-circle CCW
        }
        
        // ── Convert Gerber angles to Arc2D angles ─────────────────────────────
        // The Graphics2D context has a Y-flip transform applied (translate + scale Y by -1).
        // Arc2D generates path points in the pre-transform coordinate space.  Because the
        // Y-flip negates the Y axis, the visual direction of an angle θ in the pre-transform
        // space is the OPPOSITE of direction θ in Gerber (Y-up) space.  Negating both the
        // start angle and the extent compensates for this, so that after the flip the arc
        // ends up at the correct visual positions with the correct rotation direction.
        double arc2dStart  = -startAngle_gerber;
        double arc2dExtent = -gerberExtent;
        
        double arcRadius  = radius * scale;
        double arcCenterX = arcCenter.getX() * scale;
        double arcCenterY = arcCenter.getY() * scale;
        
        Arc2D.Double arc = new Arc2D.Double(
            arcCenterX - arcRadius,
            arcCenterY - arcRadius,
            2 * arcRadius,
            2 * arcRadius,
            Math.toDegrees(arc2dStart),
            Math.toDegrees(arc2dExtent),
            Arc2D.OPEN
        );
        
        // Stroke width from aperture
        float strokeWidth = (float) (aperture.getStrokeWidth() * scale);
        g2d.setStroke(new BasicStroke(
            strokeWidth > 0 ? strokeWidth : 1.0f,
            BasicStroke.CAP_ROUND,
            BasicStroke.JOIN_ROUND
        ));
        
        g2d.draw(arc);
        
        g2d.setTransform(originalTransform);
    }
}
