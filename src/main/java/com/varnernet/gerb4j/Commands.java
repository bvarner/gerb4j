package com.varnernet.gerb4j;

/**
 * Commands from Gerber X1/X2 Format Spec Section 2.10.
 * Page 18
 */
public enum Commands {
    G04("Comment"),
    MO("Mode"),
    FS("Format Specification"),
    AD("Aperture define"),
    AM("Aperture macro"),
    D,
    D01("Plot Operation"){
        @Override
        public boolean isValid(final GerberContext gc) {
            // Page 15 - Relevance of graphics state parameters
            return gc.format != null &&
                    gc.unit != null &&
                    gc.currentPoint != null &&
                    gc.plotState != null &&
                    gc.polarity != null &&
                    gc.mirroring != null &&
                    gc.rotation != null &&
                    gc.scaling != null &&
                    (gc.inRegion ? gc.currentAperture != null : true);
        }
    },
    D02("Move Operation") {
        @Override
        public boolean isValid(GerberContext gc) {
            return gc.format != null && gc.unit != null;
        }
    },
    D03("Flash Operation") {
        @Override
        public boolean isValid(final GerberContext gc) {
            // Page 15 - Relevance of graphics state parameters
            return gc.format != null &&
                    gc.unit != null &&
                    gc.polarity != null &&
                    gc.mirroring != null &&
                    gc.rotation != null &&
                    gc.scaling != null &&
                    gc.currentAperture != null;
        }
    },
    G01,
    G02,
    G03,
    G75,
    LP("Load polarity"),
    LM("Load mirroring"),
    LR("Load rotation"),
    LS("Load scaling"),
    G36,
    G37,
    AB("Aperture block"),
    SR("Step and repeat"),
    TF("Attribute on file"),
    TA("Attribute on aperture"),
    TO("Attribute on object"),
    TD("Attribute delete"),
    M02;

    private String longName;

    Commands() {
        this(null);
    }

    Commands(final String longName) {
        this.longName = longName;
    }

    public String getLongName() {
        if (null != this.longName) {
            return longName;
        }
        return this.name();
    }

    public boolean isValid(final GerberContext gc) {
        return true;
    }
}
