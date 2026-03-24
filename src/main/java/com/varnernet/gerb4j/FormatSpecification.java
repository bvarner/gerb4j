package com.varnernet.gerb4j;

public class FormatSpecification {
    int xLeading;
    int xTrailing;
    int yLeading;
    int yTrailing;

    /**
     * Default no-arg to facilitate testing
     */
    FormatSpecification() {
    }

    /**
     * Constructs a FormatSpecification from known format specs.
     *
     * @param xFmt The X coordinate format
     * @param yFmt The Y coordinate format
     */
    public FormatSpecification(final String xFmt, final String yFmt) {
        if (!xFmt.matches("[1-6][56]")) {
            throw new IllegalArgumentException("Invalid format specification for Gerber X coordinates.");
        }
        if (!yFmt.matches("[1-6][56]")) {
            throw new IllegalArgumentException("Invalid format specification for Gerber Y coordinates.");
        }
        setXFormat(xFmt.charAt(0), xFmt.charAt(1));
        setYFormat(yFmt.charAt(0), yFmt.charAt(1));
    }

    void setXFormat(char leading, char trailing) {
        this.xLeading = Integer.parseInt("" + leading);
        this.xTrailing = Integer.parseInt("" + trailing);
    }

    void setYFormat(char leading, char trailing) {
        this.yLeading = Integer.parseInt("" + leading);
        this.yTrailing = Integer.parseInt("" + trailing);
    }

    public double getX(final String val) {
        // Strip optional sign before checking digit count
        int digitLen = (val.startsWith("-") || val.startsWith("+")) ? val.length() - 1 : val.length();
        if (digitLen > xLeading + xTrailing) {
            throw new IllegalArgumentException("Coordinate Length cannot be longer than the configured scale and precision");
        }
        return Double.parseDouble(format(val, xLeading, xTrailing));
    }

    public double getY(final String val) {
        // Strip optional sign before checking digit count
        int digitLen = (val.startsWith("-") || val.startsWith("+")) ? val.length() - 1 : val.length();
        if (digitLen > yLeading + yTrailing) {
            throw new IllegalArgumentException("Coordinate Length cannot be longer than the configured scale and precision");
        }
        return Double.parseDouble(format(val, yLeading, yTrailing));
    }

    private String format(final String val, int leading, int trailing) {
        // Extract and preserve the sign so it is not included in digit padding
        boolean negative = val.startsWith("-");
        boolean positive = val.startsWith("+");
        String digits = (negative || positive) ? val.substring(1) : val;

        String padded = String.format("%" + (leading + trailing) + "s", digits).replace(' ', '0');
        String formatted = padded.substring(0, leading) + "." + padded.substring(leading);
        return negative ? "-" + formatted : formatted;
    }
}
