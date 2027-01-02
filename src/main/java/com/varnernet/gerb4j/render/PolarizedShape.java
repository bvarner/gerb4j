package com.varnernet.gerb4j.render;

import com.varnernet.gerb4j.Polarity;

import java.awt.Shape;
import java.util.List;
import java.util.Map;

/**
 * A single Gerber shape paired with its polarity, the object attributes of whatever drew it, and the
 * aperture attributes of what it was drawn with.
 *
 * <p>DARK polarity means the shape adds material; CLEAR polarity means it removes material.
 * Consumers such as CAM tool-path planners can use this list to reason about individual features
 * without committing to a single fused {@link java.awt.geom.Area}.
 *
 * @param shape    The geometric shape in Gerber coordinate space (Y-up, no scale).
 * @param polarity DARK (adds material) or CLEAR (removes material).
 * @param objectAttributes The object attributes (%TO) in force when the object that drew it was
 *                         recorded, such as {@code .N} for its net; empty where none were.
 * @param apertureAttributes The aperture attributes (%TA) of what drew it, such as {@code .AperFunction}:
 *                           those attached to its aperture when the aperture was defined, or for a
 *                           region those in force when it began; empty where none were.
 */
public record PolarizedShape(
        Shape shape,
        Polarity polarity,
        Map<String, List<String>> objectAttributes,
        Map<String, List<String>> apertureAttributes) {

    /**
     * A shape drawn with no object or aperture attributes in force.
     *
     * @param shape    the shape
     * @param polarity the polarity it was drawn with
     */
    public PolarizedShape(final Shape shape, final Polarity polarity) {
        this(shape, polarity, Map.of());
    }

    /**
     * A shape drawn with no aperture attributes.
     *
     * @param shape            the shape
     * @param polarity         the polarity it was drawn with
     * @param objectAttributes the object attributes (%TO) in force when it was recorded
     */
    public PolarizedShape(final Shape shape, final Polarity polarity, final Map<String, List<String>> objectAttributes) {
        this(shape, polarity, objectAttributes, Map.of());
    }

    /** Holds its own copy of the attributes. */
    public PolarizedShape {
        objectAttributes = Map.copyOf(objectAttributes);
        apertureAttributes = Map.copyOf(apertureAttributes);
    }
}
