package com.varnernet.gerb4j.render;

import java.awt.geom.Point2D;
import com.varnernet.gerb4j.Aperture;
import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.QuadrantMode;

/**
 * Abstract interface for rendering Gerber output.
 * Allows rendering to different targets (Graphics2D, Print, SVG, etc.)
 * without duplicating rendering logic.
 *
 * Implements the Visitor pattern where GerberContext visits this target
 * to perform rendering operations.
 */
public interface GerberOutputTarget {
    
    /**
     * Draw a circular aperture
     */
    void drawCircle(Point2D center, double diameter, double rotationDegrees, Polarity polarity);
    
    /**
     * Draw a rectangular aperture
     */
    void drawRectangle(Point2D center, double width, double height, double rotationDegrees, Polarity polarity);
    
    /**
     * Draw an obround aperture
     */
    void drawObround(Point2D center, double width, double height, double rotationDegrees, Polarity polarity);
    
    /**
     * Draw a polygon aperture.
     * @param rotationDegrees Initial rotation offset (degrees, CCW) applied before vertex generation.
     */
    void drawPolygon(Point2D center, int numVertices, double diameter, double rotationDegrees, Polarity polarity);
    
    /**
     * Draw a path/line using an aperture as the stroke
     */
    void drawPath(java.awt.geom.Path2D.Double path, Aperture aperture, Polarity polarity);
    
    /**
     * Draw an arc using an aperture as the stroke
     * @param startPoint Current point (arc starts here)
     * @param endPoint Where arc ends (X,Y destination)
     * @param centerOffset Relative offset from startPoint to arc center (I,J parameters)
     * @param aperture Aperture defining stroke width and shape
     * @param polarity DARK or CLEAR
     * @param clockwise true for G02 (clockwise), false for G03 (counterclockwise)
     * @param quadrantMode G74 (SINGLE) or G75 (MULTI) quadrant mode
     */
    void drawArc(Point2D startPoint, Point2D endPoint, Point2D centerOffset, 
                 Aperture aperture, Polarity polarity, boolean clockwise,
                 QuadrantMode quadrantMode);
    
    /**
     * Draw a filled region
     */
    void drawRegion(java.awt.geom.Path2D.Double region, Polarity polarity);
    
    /**
     * Set current transformation state for subsequent draws
     */
    void setTransformation(Double rotationDegrees, Double scaleFactor, Mirror mirroring);
    
    /**
     * Clear transformations (reset to identity)
     */
    void clearTransformation();
}
