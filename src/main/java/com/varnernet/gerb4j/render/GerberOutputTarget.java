package com.varnernet.gerb4j.render;

import com.varnernet.gerb4j.Aperture;
import com.varnernet.gerb4j.ApertureTransform;
import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.QuadrantMode;

import java.awt.geom.Point2D;

/**
 * Abstract interface for rendering Gerber output. Allows rendering to different targets
 * (Graphics2D, Print, SVG, etc.) without duplicating rendering logic.
 *
 * <p>Implements the Visitor pattern where GerberContext visits this target to perform rendering
 * operations.
 */
public interface GerberOutputTarget {

    /**
     * Told the object attributes (%TO) in force for the operations that follow, before each is drawn.
     *
     * <p>Does nothing unless a target keeps them.
     *
     * @param attributes the attributes in force, empty where none are
     */
    default void setObjectAttributes(final java.util.Map<String, java.util.List<String>> attributes) {
    }

    /**
     * Told the aperture attributes (%TA) of what is drawn next, before each is drawn: those attached to
     * the aperture it is drawn with, or for a region those in force when it began.
     *
     * <p>Does nothing unless a target keeps them.
     *
     * @param attributes the attributes, empty where there are none
     */
    default void setApertureAttributes(final java.util.Map<String, java.util.List<String>> attributes) {
    }

    /**
     * Draw a circular aperture.
     *
     * @param center          the center point
     * @param diameter        the diameter
     * @param rotationDegrees the rotation in degrees
     * @param polarity        the polarity
     */
    void drawCircle(Point2D center, double diameter, double rotationDegrees, Polarity polarity);

    /**
     * Draw a rectangular aperture.
     *
     * @param center          the center point
     * @param width           the width
     * @param height          the height
     * @param rotationDegrees the rotation in degrees
     * @param polarity        the polarity
     */
    void drawRectangle(
            Point2D center, double width, double height, double rotationDegrees, Polarity polarity);

    /**
     * Draw an obround aperture.
     *
     * @param center          the center point
     * @param width           the width
     * @param height          the height
     * @param rotationDegrees the rotation in degrees
     * @param polarity        the polarity
     */
    void drawObround(
            Point2D center, double width, double height, double rotationDegrees, Polarity polarity);

    /**
     * Draw a polygon aperture.
     *
     * @param center          the center point
     * @param numVertices     the number of vertices
     * @param diameter        the diameter
     * @param rotationDegrees Initial rotation offset (degrees, CCW) applied before vertex generation.
     * @param polarity        the polarity
     */
    void drawPolygon(
            Point2D center, int numVertices, double diameter, double rotationDegrees, Polarity polarity);

    /**
     * Told each flash with what was flashed, so a target can tell which aperture it was, not only the
     * shapes that aperture draws.
     *
     * <p>Draws the aperture as the shapes it is made of, unless a target says otherwise.
     *
     * @param aperture  the aperture flashed
     * @param point     where it is flashed
     * @param transform the aperture transform recorded with the flash
     * @param polarity  the polarity
     */
    default void drawFlash(
            final Aperture aperture,
            final Point2D point,
            final ApertureTransform transform,
            final Polarity polarity) {
        aperture.renderFlash(point, this, polarity, transform);
    }

    /**
     * Draw a path/line using an aperture as the stroke.
     *
     * @param path     the path to draw
     * @param aperture the aperture to use as stroke
     * @param polarity the polarity
     */
    void drawPath(java.awt.geom.Path2D.Double path, Aperture aperture, Polarity polarity);

    /**
     * Draw an arc using an aperture as the stroke.
     *
     * @param startPoint   Current point (arc starts here)
     * @param endPoint     Where arc ends (X,Y destination)
     * @param centerOffset Relative offset from startPoint to arc center (I,J parameters)
     * @param aperture     Aperture defining stroke width and shape
     * @param polarity     DARK or CLEAR
     * @param clockwise    true for G02 (clockwise), false for G03 (counterclockwise)
     * @param quadrantMode G74 (SINGLE) or G75 (MULTI) quadrant mode
     */
    void drawArc(
            Point2D startPoint,
            Point2D endPoint,
            Point2D centerOffset,
            Aperture aperture,
            Polarity polarity,
            boolean clockwise,
            QuadrantMode quadrantMode);

    /**
     * Draw a filled region.
     *
     * @param region   the region path
     * @param polarity the polarity
     */
    void drawRegion(java.awt.geom.Path2D.Double region, Polarity polarity);

    /**
     * Set current transformation state for subsequent draws: the mirroring, rotation and scaling of
     * the aperture, round the point it is flashed at and along a stroke. A region is not transformed
     * (the Gerber specification, 4.9.1). Inside a block flashed under a transformation, it is the
     * block's transformation applied to the one the object was made under.
     *
     * @param rotationDegrees the rotation in degrees
     * @param scaleFactor     the scale factor
     * @param mirroring       the mirroring
     */
    void setTransformation(Double rotationDegrees, Double scaleFactor, Mirror mirroring);

    /**
     * Clear transformations (reset to identity).
     */
    void clearTransformation();
}
