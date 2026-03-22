package com.varnernet.gerb4j;

import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

import static org.junit.Assert.*;

/**
 * Unit tests for Dnn() - Set Current Aperture command parsing.
 * Tests compliance with Gerber X2/X3 specification for aperture selection.
 */
public class SetCurrentApertureTest {

    private GerberContext parseStart(final String input) {
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
        assertTrue("Parse failed: " + (result.hasErrors() ? result.parseErrors : ""), result.matched);
        return (GerberContext) result.resultValue;
    }

    @Test
    public void testDnn_SelectAperture10() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%ADD10C,0.1*%\nD10*\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals("10", ctx.getCurrentApertureId());
    }

    @Test
    public void testDnn_SelectAperture11() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%ADD11R,0.2X0.1*%\nD11*\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals("11", ctx.getCurrentApertureId());
    }

    @Test
    public void testDnn_SelectAperture20() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%ADD20O,0.3X0.2*%\nD20*\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals("20", ctx.getCurrentApertureId());
    }

    @Test
    public void testDnn_Default() {
        // Without Dnn, current aperture should be null
        String input = "%FSLAX36Y36*%\n%MOMM*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertNull(ctx.getCurrentApertureId());
    }

    @Test
    public void testDnn_MultipleChanges() {
        // Aperture can be changed multiple times
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%ADD10C,0.1*%\n%ADD11R,0.2X0.1*%\nD10*\nD11*\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals("11", ctx.getCurrentApertureId());
    }

    @Test
    public void testDnn_WithTransformations() {
        // Aperture selection works with transformation commands
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%ADD10C,0.1*%\n%LMX*%\nD10*\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals("10", ctx.getCurrentApertureId());
        assertEquals(Mirror.X, ctx.getMirroring());
    }

    @Test
    public void testDnn_BeforeAndAfterTransformations() {
        // Aperture selection can be interspersed with transformation commands
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%ADD10C,0.1*%\n%ADD11R,0.2X0.1*%\nD10*\n%LPC*%\nD11*\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals("11", ctx.getCurrentApertureId());
        assertEquals(Polarity.CLEAR, ctx.getPolarity());
    }

    @Test
    public void testDnn_TwoDigitId() {
        // Test two-digit aperture IDs (standard format)
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%ADD99C,0.1*%\nD99*\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals("99", ctx.getCurrentApertureId());
    }

    @Test
    public void testDnn_SequentialSelection() {
        // Test selecting different apertures sequentially
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%ADD10C,0.1*%\n%ADD15C,0.05*%\n%ADD20R,0.2X0.1*%\nD10*\nD15*\nD20*\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals("20", ctx.getCurrentApertureId());
    }

    @Test
    public void testDnn_AllTransformationsIncluded() {
        // Aperture selection with all transformations
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%ADD10C,0.1*%\n%LPD*%\n%LMXY*%\n%LR45*%\n%LS1.5*%\nD10*\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        
        assertEquals("10", ctx.getCurrentApertureId());
        assertEquals(Polarity.DARK, ctx.getPolarity());
        assertEquals(Mirror.XY, ctx.getMirroring());
        assertEquals(Double.valueOf(45.0), ctx.getRotation());
        assertEquals(Double.valueOf(1.5), ctx.getScaling());
    }
}

