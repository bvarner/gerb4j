package com.varnernet.gerb4j.render;

import com.varnernet.gerb4j.ApertureTransform;
import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;

import java.awt.geom.Path2D;
import java.util.List;
import java.util.Map;

/**
 * Represents a region path from G36/G37 (region boundary statements). Captures the region path and
 * the graphics-state snapshot at the time it was closed.
 *
 * <p>All fields are immutable (final). The graphics-state snapshot is grouped into an {@link
 * ApertureTransform}.
 */
public final class RegionPath implements GerberOperation {

    private final Path2D.Double path;
    private final Polarity polarity;
    private final ApertureTransform transform;

    /** The object attributes (%TO) in force when this region was recorded; empty where none were. */
    private final Map<String, List<String>> objectAttributes;

    /** The aperture attributes (%TA) in force when this region began; empty where none were. */
    private final Map<String, List<String>> apertureAttributes;

    /**
     * Constructs a RegionPath with separate transform components.
     *
     * @param path      the region path
     * @param polarity  the polarity
     * @param mirroring the mirroring
     * @param rotation  the rotation
     * @param scaling   the scaling
     */
    public RegionPath(
            final Path2D.Double path, final Polarity polarity, final Mirror mirroring, final Double rotation, final Double scaling) {
        this(path, polarity, new ApertureTransform(mirroring, rotation, scaling));
    }

    /**
     * Primary constructor.
     *
     * @param path      the region path
     * @param polarity  the polarity
     * @param transform the aperture transform
     */
    public RegionPath(final Path2D.Double path, final Polarity polarity, final ApertureTransform transform) {
        this(path, polarity, transform, Map.of());
    }

    /**
     * Constructs a region path carrying the object attributes in force when it was recorded.
     *
     * @param path             the path
     * @param polarity         the polarity
     * @param transform        the aperture transform
     * @param objectAttributes the object attributes (%TO) in force
     */
    public RegionPath(
            final Path2D.Double path,
            final Polarity polarity,
            final ApertureTransform transform,
            final Map<String, List<String>> objectAttributes) {
        this(path, polarity, transform, objectAttributes, Map.of());
    }

    /**
     * Constructs a region path carrying the object attributes in force when it was recorded and the
     * aperture attributes in force when it began.
     *
     * @param path               the path
     * @param polarity           the polarity
     * @param transform          the aperture transform
     * @param objectAttributes   the object attributes (%TO) in force
     * @param apertureAttributes the aperture attributes (%TA) in force at its G36
     */
    public RegionPath(
            final Path2D.Double path,
            final Polarity polarity,
            final ApertureTransform transform,
            final Map<String, List<String>> objectAttributes,
            final Map<String, List<String>> apertureAttributes) {
        this.objectAttributes = Map.copyOf(objectAttributes);
        this.apertureAttributes = Map.copyOf(apertureAttributes);
        this.path = path;
        this.polarity = polarity;
        this.transform = transform != null ? transform : ApertureTransform.IDENTITY;
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    /**
     * Returns the region path.
     *
     * @return the path
     */
    public Path2D.Double getPath() {
        return path;
    }

    /**
     * Returns the polarity.
     *
     * @return the polarity
     */
    public Polarity getPolarity() {
        return polarity;
    }

    /**
     * Returns the full aperture-transform snapshot for this region.
     *
     * @return the aperture transform
     */
    public ApertureTransform getApertureTransform() {
        return transform;
    }

    /**
     * The object attributes (%TO) in force when this region was recorded, such as {@code .N}.
     *
     * @return an unmodifiable map, empty where none were in force
     */
    public Map<String, List<String>> getObjectAttributes() {
        return objectAttributes;
    }

    /**
     * The aperture attributes (%TA) in force when this region began, such as {@code .AperFunction}.
     * A region has no aperture: it takes those in force at its G36.
     *
     * @return an unmodifiable map, empty where none were in force
     */
    public Map<String, List<String>> getApertureAttributes() {
        return apertureAttributes;
    }

    // ── Legacy accessors ──────────────────────────────────────────────────────

    /**
     * Returns the mirroring.
     *
     * @return the mirroring
     */
    public Mirror getMirroring() {
        return transform.mirroring();
    }

    /**
     * Returns the rotation.
     *
     * @return the rotation
     */
    public Double getRotation() {
        return transform.rotation();
    }

    /**
     * Returns the scaling.
     *
     * @return the scaling
     */
    public Double getScaling() {
        return transform.scaling();
    }
}
