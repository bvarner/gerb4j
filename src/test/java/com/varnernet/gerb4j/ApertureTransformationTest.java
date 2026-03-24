package com.varnernet.gerb4j;

import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

import static org.junit.Assert.*;

/**
 * Unit tests for aperture transformation loading commands (LM, LR, LS).
 * Tests compliance with Gerber X2/X3 specification for Load Mirroring, Load Rotation, and Load Scaling.
 */
public class ApertureTransformationTest {

    private GerberContext parseStart(final String input) {
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
        assertTrue("Parse failed: " + (result.hasErrors() ? result.parseErrors : ""), result.matched);
        return (GerberContext) result.resultValue;
    }

    // ==================== Load Mirroring (LM) Tests ====================

    @Test
    public void testLM_NoMirror() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LMN*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Mirror.NONE, ctx.getMirroring());
    }

    @Test
    public void testLM_MirrorX() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LMX*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Mirror.X, ctx.getMirroring());
    }

    @Test
    public void testLM_MirrorY() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LMY*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Mirror.Y, ctx.getMirroring());
    }

    @Test
    public void testLM_MirrorXY() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LMXY*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Mirror.XY, ctx.getMirroring());
    }

    @Test
    public void testLM_Default() {
        // Without LM command, should default to NONE
        String input = "%FSLAX36Y36*%\n%MOMM*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Mirror.NONE, ctx.getMirroring());
    }

    @Test
    public void testLM_MultipleChanges() {
        // Mirroring can be changed multiple times
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LMX*%\n%LMY*%\n%LMXY*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Mirror.XY, ctx.getMirroring());
    }

    // ==================== Load Rotation (LR) Tests ====================

    @Test
    public void testLR_Zero() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LR0*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(0.0), ctx.getRotation());
    }

    @Test
    public void testLR_90Degrees() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LR90*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(90.0), ctx.getRotation());
    }

    @Test
    public void testLR_180Degrees() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LR180*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(180.0), ctx.getRotation());
    }

    @Test
    public void testLR_270Degrees() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LR270*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(270.0), ctx.getRotation());
    }

    @Test
    public void testLR_45_5Degrees() {
        // Arbitrary decimal rotation angle
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LR45.5*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(45.5), ctx.getRotation());
    }

    @Test
    public void testLR_360Degrees() {
        // Full rotation (360 degrees)
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LR360*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(360.0), ctx.getRotation());
    }

    @Test
    public void testLR_Default() {
        // Without LR command, rotation should be null
        String input = "%FSLAX36Y36*%\n%MOMM*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertNull(ctx.getRotation());
    }

    @Test
    public void testLR_NegativeRotation() {
        // Negative rotation angle
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LR-45*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(-45.0), ctx.getRotation());
    }

    @Test
    public void testLR_NegativeDecimalRotation() {
        // Negative decimal rotation angle
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LR-12.5*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(-12.5), ctx.getRotation());
    }

    @Test
    public void testLR_MultipleChanges() {
        // Rotation can be changed multiple times
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LR0*%\n%LR90*%\n%LR45.5*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(45.5), ctx.getRotation());
    }

    // ==================== Load Scaling (LS) Tests ====================

    @Test
    public void testLS_Unity() {
        // Scale factor of 1.0 (no scaling)
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LS1.0*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(1.0), ctx.getScaling());
    }

    @Test
    public void testLS_Half() {
        // Scale factor of 0.5 (50% scaling)
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LS0.5*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(0.5), ctx.getScaling());
    }

    @Test
    public void testLS_Double() {
        // Scale factor of 2.0 (200% scaling)
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LS2.0*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(2.0), ctx.getScaling());
    }

    @Test
    public void testLS_ArbitraryDecimal() {
        // Arbitrary decimal scaling factor
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LS1.5625*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(1.5625), ctx.getScaling());
    }

    @Test
    public void testLS_Default() {
        // Without LS command, scaling should be null
        String input = "%FSLAX36Y36*%\n%MOMM*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertNull(ctx.getScaling());
    }

    @Test
    public void testLS_MultipleChanges() {
        // Scaling can be changed multiple times
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LS1.0*%\n%LS0.5*%\n%LS2.0*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Double.valueOf(2.0), ctx.getScaling());
    }

    // ==================== Combined Transformation Tests ====================

    @Test
    public void testCombined_AllTransformations() {
        // Test all three transformations in a single file
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LMXY*%\n%LR45*%\n%LS1.5*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        
        assertEquals(Mirror.XY, ctx.getMirroring());
        assertEquals(Double.valueOf(45.0), ctx.getRotation());
        assertEquals(Double.valueOf(1.5), ctx.getScaling());
    }

    @Test
    public void testCombined_OrderIndependent() {
        // Transformations can be specified in any order
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LS2.0*%\n%LR90*%\n%LMX*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        
        assertEquals(Mirror.X, ctx.getMirroring());
        assertEquals(Double.valueOf(90.0), ctx.getRotation());
        assertEquals(Double.valueOf(2.0), ctx.getScaling());
    }

    @Test
    public void testCombined_NoTransformations() {
        // File with no transformation commands should have defaults
        String input = "%FSLAX36Y36*%\n%MOMM*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        
        assertEquals(Mirror.NONE, ctx.getMirroring());
        assertNull(ctx.getRotation());
        assertNull(ctx.getScaling());
    }

    @Test
    public void testCombined_PartialTransformations() {
        // Only specify some transformations
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LMXY*%\n%LS1.5*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        
        assertEquals(Mirror.XY, ctx.getMirroring());
        assertNull(ctx.getRotation());
        assertEquals(Double.valueOf(1.5), ctx.getScaling());
    }
}

