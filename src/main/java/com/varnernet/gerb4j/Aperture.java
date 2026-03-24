package com.varnernet.gerb4j;

import java.awt.geom.Rectangle2D;

/**
 * Base class for all Gerber aperture types.
 *
 * <p>Each subclass knows its own geometry and is responsible for reporting it.
 * {@link #getBounds()} returns the aperture's extent in local aperture coordinates
 * (i.e., centred at the origin, before any flash translation).
 * {@link #getStrokeWidth()} returns the effective pen width when this aperture
 * is used for a linear draw (D01).  Standard apertures for drawing are always
 * circular, so the default is 0.0 (use a hairline); {@link CircleAperture}
 * overrides this to return its diameter.</p>
 */
public abstract class Aperture {
    private final String id;

    protected Aperture(final String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    /**
     * Returns this aperture's bounding box in local aperture coordinates,
     * centred at (0, 0).  Callers translate by the flash point to get
     * world-space extents.
     *
     * <p>Returns {@code null} for aperture types whose bounds cannot be
     * determined without additional context (e.g. {@link BlockAperture}).</p>
     */
    public abstract Rectangle2D getBounds();

    /**
     * Returns the effective stroke width (in Gerber units) when this aperture
     * is used to draw a linear path (D01).  Defaults to 0.0 (hairline).
     */
    public double getStrokeWidth() {
        return 0.0;
    }
}
