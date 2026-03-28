package com.varnernet.gerb4j.render;

import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import com.varnernet.gerb4j.Aperture;
import com.varnernet.gerb4j.ApertureTransform;
import com.varnernet.gerb4j.ArcGeometry;
import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.QuadrantMode;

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
     * @param maxY Maximum Y coordinate in Gerber space
     */
    public Graphics2DTarget(Graphics2D g2d, double scale, Color darkColor, Color clearColor, 
                           double maxY) {
        this(g2d, scale, darkColor, clearColor,
             Double.POSITIVE_INFINITY, maxY);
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
             bounds.getMinX(), bounds.getMaxY());
    }

    /**
     * Internal constructor — all others delegate here.
     */
    private Graphics2DTarget(Graphics2D g2d, double scale, Color darkColor, Color clearColor,
                            double minX, double maxY) {
        this.g2d = g2d;
        this.scale = scale;
        this.darkColor = darkColor;
        this.clearColor = clearColor;
        this.minX = minX;
        this.maxY = maxY;
        
        // Save the base transform with Y-axis flip applied
        this.baseTransform = g2d.getTransform();
        this.currentTransform = new AffineTransform(baseTransform);
        
        // Apply coordinate transformation if we have valid bounds
        if (maxY > Double.NEGATIVE_INFINITY) {
            applyCoordinateTransform();
        }
        
        // Set up rendering hints for quality output
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                             RenderingHints.VALUE_ANTIALIAS_ON);
        // STROKE_PURE prevents Java2D from normalising stroke coordinates to
        // integer pixel boundaries, which would defeat antialiasing on thin lines.
        g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                             RenderingHints.VALUE_STROKE_PURE);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING,
                             RenderingHints.VALUE_RENDER_QUALITY);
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
        // Spec §4.4.2: the short-side ends are perfect semicircles whose diameter equals
        // the short side.  RoundRectangle2D arcw/arch parameters are the FULL width and
        // height of the corner arc ellipse, so arcw = arch = min(w, h) gives diameter=short side.
        double cornerRadius = Math.min(scaledWidth, scaledHeight);
        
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
        Shape apertureShape = aperture.getApertureShape();

        if (apertureShape != null) {
            // Swept-region approach: the exact Minkowski sum of the aperture
            // cross-section with each line segment is computed and filled.
            // This is the fully correct solution per Gerber spec §4.8.4.
            drawPathSweptRegion(path, apertureShape, polarity);
        } else {
            // BasicStroke approach — correct for circle apertures where the
            // swept cross-section is simply a thick round-capped stroke.
            drawPathStroked(path, aperture, polarity);
        }
    }

    /**
     * Stroke-based path rendering (used for circle apertures where
     * BasicStroke with CAP_ROUND already produces the correct result).
     */
    private void drawPathStroked(Path2D.Double path, Aperture aperture, Polarity polarity) {
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);
        
        setColor(g2d, polarity);
        
        float strokeWidth = (float) (aperture.getStrokeWidth() * scale);

        g2d.setStroke(new BasicStroke(
            strokeWidth > 0 ? strokeWidth : 1.0f,
            aperture.getCapStyle(),
            aperture.getJoinStyle()
        ));
        
        // Scale the path
        AffineTransform pathTransform = new AffineTransform();
        pathTransform.scale(scale, scale);
        Path2D.Double scaledPath = new Path2D.Double(path, pathTransform);
        
        g2d.draw(scaledPath);
        
        g2d.setTransform(originalTransform);
    }

    /**
     * Swept-region path rendering for non-circular apertures.
     *
     * <p>For each line segment in the path, computes the Minkowski sum of the
     * aperture cross-section with the segment.  Since both the aperture (a
     * convex shape) and a line segment are convex, their Minkowski sum is
     * the convex hull of the aperture vertices translated to both endpoints
     * of the segment.</p>
     *
     * <p>Each segment's swept region is filled individually.  Because adjacent
     * segments share an endpoint, the aperture stamp at the shared vertex is
     * included in both hulls, ensuring correct coverage at joins.</p>
     */
    private void drawPathSweptRegion(Path2D.Double path, Shape apertureShape, Polarity polarity) {
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);
        setColor(g2d, polarity);

        // Extract boundary vertices of the aperture shape (in Gerber units).
        // The flatness parameter controls curve discretisation for obrounds.
        List<double[]> apertureVertices = getShapeVertices(apertureShape, 0.01);

        // Iterate over path segments
        PathIterator pathIter = path.getPathIterator(null);
        double[] coords = new double[6];
        double lastX = 0, lastY = 0;

        while (!pathIter.isDone()) {
            int type = pathIter.currentSegment(coords);
            if (type == PathIterator.SEG_MOVETO) {
                lastX = coords[0];
                lastY = coords[1];
            } else if (type == PathIterator.SEG_LINETO) {
                double x = coords[0], y = coords[1];
                fillSweptSegment(apertureVertices, lastX, lastY, x, y);
                lastX = x;
                lastY = y;
            }
            pathIter.next();
        }

        g2d.setTransform(originalTransform);
    }

    /**
     * Fills the Minkowski sum of the aperture vertices with the line segment
     * from (x1,y1) to (x2,y2).  The result is the convex hull of the
     * aperture translated to both endpoints, scaled to pixel coordinates.
     */
    private void fillSweptSegment(List<double[]> apertureVertices,
                                   double x1, double y1, double x2, double y2) {
        int n = apertureVertices.size();
        double[][] points = new double[2 * n][2];
        for (int i = 0; i < n; i++) {
            double ax = apertureVertices.get(i)[0];
            double ay = apertureVertices.get(i)[1];
            points[i][0]     = (ax + x1) * scale;
            points[i][1]     = (ay + y1) * scale;
            points[n + i][0] = (ax + x2) * scale;
            points[n + i][1] = (ay + y2) * scale;
        }

        Path2D.Double hull = convexHull(points);
        g2d.fill(hull);
    }

    /**
     * Extracts the boundary vertices of a {@link Shape}, flattening any
     * curves to line segments with the given flatness tolerance.
     */
    private static List<double[]> getShapeVertices(Shape shape, double flatness) {
        List<double[]> vertices = new ArrayList<>();
        PathIterator pi = shape.getPathIterator(null, flatness);
        double[] coords = new double[6];
        while (!pi.isDone()) {
            int type = pi.currentSegment(coords);
            if (type == PathIterator.SEG_MOVETO || type == PathIterator.SEG_LINETO) {
                vertices.add(new double[]{coords[0], coords[1]});
            }
            pi.next();
        }
        return vertices;
    }

    // ── Convex hull (Andrew's monotone chain) ────────────────────────────────

    /**
     * Computes the convex hull of a set of 2D points using Andrew's monotone
     * chain algorithm and returns it as a filled {@link Path2D.Double}.
     */
    static Path2D.Double convexHull(double[][] points) {
        int n = points.length;
        if (n < 2) {
            Path2D.Double p = new Path2D.Double();
            if (n == 1) {
                p.moveTo(points[0][0], points[0][1]);
            }
            p.closePath();
            return p;
        }

        // Sort by x, break ties by y
        Arrays.sort(points, (a, b) -> {
            int cmp = Double.compare(a[0], b[0]);
            return cmp != 0 ? cmp : Double.compare(a[1], b[1]);
        });

        double[][] hull = new double[2 * n][2];
        int k = 0;

        // Lower hull
        for (int i = 0; i < n; i++) {
            while (k >= 2 && cross(hull[k - 2], hull[k - 1], points[i]) <= 0) k--;
            hull[k++] = points[i];
        }

        // Upper hull
        int lower = k + 1;
        for (int i = n - 2; i >= 0; i--) {
            while (k >= lower && cross(hull[k - 2], hull[k - 1], points[i]) <= 0) k--;
            hull[k++] = points[i];
        }

        // k-1 because the last point equals the first
        Path2D.Double path = new Path2D.Double();
        path.moveTo(hull[0][0], hull[0][1]);
        for (int i = 1; i < k - 1; i++) {
            path.lineTo(hull[i][0], hull[i][1]);
        }
        path.closePath();
        return path;
    }

    /** 2D cross product of vectors OA and OB. */
    private static double cross(double[] O, double[] A, double[] B) {
        return (A[0] - O[0]) * (B[1] - O[1]) - (A[1] - O[1]) * (B[0] - O[0]);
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
        // Delegate the "compose mirror → rotation → scaling" logic to ApertureTransform
        // so there is a single canonical implementation shared with the bounds calculator.
        ApertureTransform t = new ApertureTransform(mirroring, rotationDegrees, scaleFactor);
        currentTransform = new AffineTransform(baseTransform);
        currentTransform.concatenate(t.toAffineTransform());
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
    
    @Override
    public void drawArc(Point2D startPoint, Point2D endPoint, Point2D centerOffset,
                       Aperture aperture, Polarity polarity, boolean clockwise,
                       QuadrantMode quadrantMode) {
        Shape apertureShape = aperture.getApertureShape();

        if (apertureShape != null) {
            // Swept-region approach: approximate the arc as a polyline and
            // sweep the aperture cross-section along each segment.
            drawArcSweptRegion(startPoint, endPoint, centerOffset,
                    apertureShape, polarity, clockwise, quadrantMode);
        } else {
            // Stroke-based approach (circle apertures).
            drawArcStroked(startPoint, endPoint, centerOffset,
                    aperture, polarity, clockwise, quadrantMode);
        }
    }

    private void drawArcStroked(Point2D startPoint, Point2D endPoint, Point2D centerOffset,
                                Aperture aperture, Polarity polarity, boolean clockwise,
                                QuadrantMode quadrantMode) {
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);
        
        setColor(g2d, polarity);
        
        // Delegate all arc math to ArcGeometry (handles both single- and multi-quadrant)
        ArcGeometry arcGeom = new ArcGeometry(startPoint, endPoint, centerOffset, clockwise, quadrantMode);
        
        // ── Convert Gerber angles to Arc2D angles ─────────────────────────────
        double arc2dStart  = -arcGeom.startAngle;
        double arc2dExtent = -arcGeom.angularExtent;
        
        double arcRadius  = arcGeom.radius * scale;
        double arcCenterX = arcGeom.centerX * scale;
        double arcCenterY = arcGeom.centerY * scale;
        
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
            aperture.getCapStyle(),
            aperture.getJoinStyle()
        ));
        
        g2d.draw(arc);
        
        g2d.setTransform(originalTransform);
    }

    /**
     * Swept-region arc rendering for non-circular apertures.
     *
     * <p>Approximates the arc as a series of short line segments (via
     * {@link ArcGeometry#approximationSegments()}) and sweeps the aperture
     * cross-section along each segment, filling the Minkowski sum.</p>
     */
    private void drawArcSweptRegion(Point2D startPoint, Point2D endPoint, Point2D centerOffset,
                                     Shape apertureShape, Polarity polarity, boolean clockwise,
                                     QuadrantMode quadrantMode) {
        AffineTransform originalTransform = g2d.getTransform();
        g2d.setTransform(currentTransform);
        setColor(g2d, polarity);

        ArcGeometry arcGeom = new ArcGeometry(startPoint, endPoint, centerOffset, clockwise, quadrantMode);

        List<double[]> apertureVertices = getShapeVertices(apertureShape, 0.01);

        int segments = arcGeom.approximationSegments();
        double angleStep = arcGeom.angularExtent / segments;

        double prevX = startPoint.getX();
        double prevY = startPoint.getY();

        for (int i = 1; i <= segments; i++) {
            double angle = arcGeom.startAngle + i * angleStep;
            double curX = arcGeom.centerX + arcGeom.radius * Math.cos(angle);
            double curY = arcGeom.centerY + arcGeom.radius * Math.sin(angle);

            fillSweptSegment(apertureVertices, prevX, prevY, curX, curY);

            prevX = curX;
            prevY = curY;
        }

        g2d.setTransform(originalTransform);
    }
}
