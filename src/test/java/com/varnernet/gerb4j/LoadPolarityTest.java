package com.varnernet.gerb4j;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Unit tests for Load Polarity (LP) command parsing. Tests compliance with Gerber X2/X3
 * specification for Load Polarity transformations.
 */
public class LoadPolarityTest extends GerberParserTestBase {
    @Test
    public void testLP_Dark() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LPD*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseGerber(input);
        assertEquals(Polarity.DARK, ctx.getPolarity());
    }

    @Test
    public void testLP_Clear() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LPC*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseGerber(input);
        assertEquals(Polarity.CLEAR, ctx.getPolarity());
    }

    @Test
    public void testLP_Default() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseGerber(input);
        assertEquals(Polarity.DARK, ctx.getPolarity());
    }

    @Test
    public void testLP_MultipleChanges() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LPD*%\n%LPC*%\n%LPD*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseGerber(input);
        assertEquals(Polarity.DARK, ctx.getPolarity());
    }

    @Test
    public void testLP_WithOtherTransformations() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LMX*%\n%LPC*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseGerber(input);
        assertEquals(Polarity.CLEAR, ctx.getPolarity());
        assertEquals(Mirror.X, ctx.getMirroring());
    }

    @Test
    public void testLP_AllTransformations() {
        String input =
                "%FSLAX36Y36*%\n%MOMM*%\n%LMXY*%\n%LR45*%\n%LS1.5*%\n%LPC*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseGerber(input);
        assertEquals(Polarity.CLEAR, ctx.getPolarity());
        assertEquals(Mirror.XY, ctx.getMirroring());
        assertEquals(Double.valueOf(45.0), ctx.getRotation());
        assertEquals(Double.valueOf(1.5), ctx.getScaling());
    }
}
