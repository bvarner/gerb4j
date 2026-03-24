package com.varnernet.gerb4j.render;

import java.awt.geom.Path2D;
import com.varnernet.gerb4j.ApertureTransform;
import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;

/**
 * Represents a region path from G36/G37 (region boundary statements).
 * Captures the region path and the graphics-state snapshot at the time it was closed.
 *
 * <p>All fields are immutable (final).  The graphics-state snapshot is grouped
 * into an {@link ApertureTransform}.</p>
 */
public final class RegionPath implements GerberOperation {

    private final Path2D.Double path;
    private final Polarity polarity;
    private final ApertureTransform transform;

    public RegionPath(Path2D.Double path, Polarity polarity, Mirror mirroring,
                      Double rotation, Double scaling) {
        this(path, polarity, new ApertureTransform(mirroring, rotation, scaling));
    }

    /** Primary constructor. */
    public RegionPath(Path2D.Double path, Polarity polarity, ApertureTransform transform) {
        this.path      = path;
        this.polarity  = polarity;
        this.transform = transform != null ? transform : ApertureTransform.IDENTITY;
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public Path2D.Double getPath() { return path; }

    public Polarity getPolarity() { return polarity; }

    /** Returns the full aperture-transform snapshot for this region. */
    public ApertureTransform getApertureTransform() { return transform; }

    // ── Legacy accessors ──────────────────────────────────────────────────────

    public Mirror getMirroring() { return transform.getMirroring(); }

    public Double getRotation() { return transform.getRotation(); }

    public Double getScaling()  { return transform.getScaling(); }
}
