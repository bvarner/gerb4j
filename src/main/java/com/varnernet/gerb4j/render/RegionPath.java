package com.varnernet.gerb4j.render;

import java.awt.geom.Path2D;
import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;

/**
 * Represents a region path from G36/G37 (region boundary statements).
 * Captures the region path and the state at the time it was defined.
 */
public class RegionPath {
    
    private Path2D.Double path;
    private Polarity polarity;
    private Mirror mirroring;
    private Double rotation;
    private Double scaling;
    
    public RegionPath(Path2D.Double path, Polarity polarity, Mirror mirroring,
                     Double rotation, Double scaling) {
        this.path = path;
        this.polarity = polarity;
        this.mirroring = mirroring;
        this.rotation = rotation;
        this.scaling = scaling;
    }
    
    // Getters
    public Path2D.Double getPath() {
        return path;
    }
    
    public Polarity getPolarity() {
        return polarity;
    }
    
    public Mirror getMirroring() {
        return mirroring;
    }
    
    public Double getRotation() {
        return rotation;
    }
    
    public Double getScaling() {
        return scaling;
    }
}

