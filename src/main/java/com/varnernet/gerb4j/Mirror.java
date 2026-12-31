package com.varnernet.gerb4j;

/**
 * Mirror transformation options for apertures and blocks. Defined by the Load Mirroring (LM)
 * command in the Gerber specification.
 */
public enum Mirror {
    /**
     * No mirroring applied.
     */
    NONE("N"),
    /**
     * Mirror about X-axis.
     */
    X("X"),
    /**
     * Mirror about Y-axis.
     */
    Y("Y"),
    /**
     * Mirror about both X and Y axes.
     */
    XY("XY");

    private final String code;

    Mirror(final String code) {
        this.code = code;
    }

    /**
     * Get the Gerber specification code for this mirror value.
     *
     * @return the code (N, X, Y, or XY)
     */
    public String getCode() {
        return code;
    }

    /**
     * This mirroring and another, one after the other. The signs of the x coordinates are inverted when one of them
     * inverts them and the other does not, and so are the signs of the y coordinates: mirroring along X twice is no
     * mirroring.
     *
     * @param other the other mirroring
     * @return the one mirroring that does both
     */
    public Mirror combinedWith(final Mirror other) {
        final boolean invertsX = (this == X || this == XY) != (other == X || other == XY);
        final boolean invertsY = (this == Y || this == XY) != (other == Y || other == XY);
        if (invertsX) {
            return invertsY ? XY : X;
        }
        return invertsY ? Y : NONE;
    }

    /**
     * Parse a mirror value from the Gerber specification code.
     *
     * @param code the Gerber code (N, X, Y, or XY)
     * @return the corresponding Mirror enum value
     * @throws IllegalArgumentException if the code is not recognized
     */
    public static Mirror fromCode(final String code) {
        return switch (code) {
            case "N" -> NONE;
            case "X" -> X;
            case "Y" -> Y;
            case "XY" -> XY;
            default -> throw new IllegalArgumentException("Invalid mirror code: " + code);
        };
    }
}
