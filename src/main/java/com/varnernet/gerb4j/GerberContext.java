package com.varnernet.gerb4j;

import java.awt.geom.Point2D;
import java.util.HashMap;

public class GerberContext {
    Mode unit;
    FormatSpecification format;

    Point2D currentPoint;
    String currentApertureId;
    Object plotState;

    Polarity polarity;
    Mirror mirroring;
    Double rotation;
    Double scaling;

    HashMap<String, Aperture> apertureDictionary;
    HashMap<String, MacroDefinition> macroDictionary;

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
        this.currentApertureId = null;
        this.plotState = null;
        this.polarity = Polarity.DARK;
        this.mirroring = Mirror.NONE;
        this.rotation = null;
        this.scaling = null;
        this.apertureDictionary = new HashMap<>();
        this.macroDictionary = new HashMap<>();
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

    public void setMirroring(final Mirror mirror) {
        this.mirroring = mirror;
    }

    public void setRotation(final Double angle) {
        this.rotation = angle;
    }

    public void setScaling(final Double factor) {
        this.scaling = factor;
    }

    public void setPolarity(final Polarity polarity) {
        this.polarity = polarity;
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

    public Polarity getPolarity() {
        return polarity;
    }

    public void setCurrentApertureId(final String apertureId) {
        this.currentApertureId = apertureId;
    }

    public String getCurrentApertureId() {
        return currentApertureId;
    }

    public Point2D getCurrentPoint() {
        return currentPoint != null ? (Point2D) currentPoint.clone() : null;
    }

    public void setCurrentPoint(final double x, final double y) {
        if (this.currentPoint == null) {
            this.currentPoint = new Point2D.Double(x, y);
        } else {
            this.currentPoint.setLocation(x, y);
        }
    }

    /**
     * Gets a macro definition by name
     * @param macroName The name of the macro (e.g., "BOXR")
     * @return The MacroDefinition or null if not found
     */
    public MacroDefinition getMacro(final String macroName) {
        return macroDictionary.get(macroName);
    }

    /**
     * Stores a macro definition
     * @param macroName The name of the macro (e.g., "BOXR")
     * @param macro The MacroDefinition to store
     */
    public void addMacro(final String macroName, final MacroDefinition macro) {
        macroDictionary.put(macroName, macro);
    }
}
