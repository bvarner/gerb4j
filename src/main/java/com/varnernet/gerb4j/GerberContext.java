package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.util.HashMap;

public class GerberContext {
    Mode unit;
    FormatSpecification format;

    Point2D currentPoint;
    Object currentAperture;
    Object plotState;

    Polarity polarity;
    Object mirroring;
    Object rotation;
    Object scaling;

    HashMap<String, Aperture> apertureDictionary;

    boolean inRegion = false;

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    /**
     * Creates a Default GerberContext in a default state.
     *
     * @see Page 14 of Ucamco NV Format Specification.
     */
    public GerberContext() {
        this.format = null;
        this.unit = null;
        this.currentPoint = null;
        this.currentAperture = null;
        this.plotState = null;
        this.polarity = Polarity.DARK;
        this.mirroring = null; // TODO: NO Mirror
        this.rotation = null; // TODO: No rotation
        this.scaling = null; // TODO: No scaling
        this.apertureDictionary = new HashMap<>();
    }

    public void setMode(final Mode unit) {
        if (this.unit != null) {
            throw new IllegalStateException("Mode may not be changed once set.");
        }
        this.unit = unit;
    }

    public void setFormat(final FormatSpecification fs) {
        if (this.format != null) {
            throw new IllegalStateException("FormatSpecification may not be changed once set.");
        }
        this.format = fs;
    }
}
