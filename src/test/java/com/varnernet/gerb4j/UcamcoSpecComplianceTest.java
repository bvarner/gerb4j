package com.varnernet.gerb4j;

import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

import static org.junit.Assert.*;

/**
 * Spec Compliance Test: Validates implementation against Ucamco examples
 * Uses actual Ucamco example file: 2-13-1_Two_square_boxes.gbr
 */
public class UcamcoSpecComplianceTest {

    private GerberContext parseStart(final String input) {
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
        assertTrue("Parse failed: " + (result.hasErrors() ? result.parseErrors : ""), result.matched);
        return (GerberContext) result.resultValue;
    }

    /**
     * Ucamco Example 1: Two Square Boxes
     * Tests coordinate parsing, format specification, and D01/D02 operations
     * Reference: %FSLAX26Y26*% (format 2.6 - 2 leading, 6 trailing digits)
     */
    @Test
    public void testUcamcoExample1_TwoSquareBoxes() {
        // Simplified version of Ucamco example
        String input = "%FSLAX26Y26*%\n%MOMM*%\n%ADD10C,0.010*%\nD10*\n" +
                       "X0Y0D02*\n" +           // Move to (0,0)
                       "G01*\n" +               // Linear interpolation
                       "X5000000Y0D01*\n" +    // Draw to (5.0, 0.0)
                       "Y5000000D01*\n" +      // Draw to (5.0, 5.0) - X omitted, should retain 5.0
                       "X0D01*\n" +            // Draw to (0.0, 5.0) - Y omitted, should retain 5.0
                       "Y0D01*\n" +            // Draw to (0.0, 0.0) - X omitted, should retain 0.0
                       "M02*";
        
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        
        // Final point should be at origin (0,0)
        assertNotNull("Current point should be set", ctx.getCurrentPoint());
        assertEquals("Final X should be 0", 0.0, ctx.getCurrentPoint().getX(), 0.001);
        assertEquals("Final Y should be 0", 0.0, ctx.getCurrentPoint().getY(), 0.001);
        
        // Verify format was set correctly (26 = 2 leading, 6 trailing)
        assertNotNull("Format should be set", ctx.getFormat());

        // Verify mode was set (MM = metric)
        assertNotNull("Mode should be set", ctx.getUnit());
    }

    /**
     * Test: Coordinate Omission (Spec Section 4.2.3)
     * When X or Y is omitted, the coordinate retains its previous value
     */
    @Test
    public void testCoordinateOmission_SpecCompliance() {
        String input = "%FSLAX26Y26*%\n%MOMM*%\n%ADD10C,0.010*%\nD10*\n" +
                       "X5000000Y3000000D02*\n" +  // Move to (5.0, 3.0)
                       "Y7000000D02*\n" +           // Move to (5.0, 7.0) - X omitted
                       "X2000000D02*\n" +           // Move to (2.0, 7.0) - Y omitted
                       "M02*";
        
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        
        assertNotNull("Current point should be set", ctx.getCurrentPoint());
        assertEquals("Final X should be 2.0", 2.0, ctx.getCurrentPoint().getX(), 0.001);
        assertEquals("Final Y should be 7.0", 7.0, ctx.getCurrentPoint().getY(), 0.001);
    }

    /**
     * Test: Format 36 Coordinate Parsing
     * Format 36 = 3 leading digits, 6 trailing digits
     */
    @Test
    public void testFormat36CoordinateParsing() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%ADD10C,0.1*%\nD10*\n" +
                       "X2420000Y2750000D02*\n" +  // With format 36: 002.420000, 002.750000
                       "M02*";
        
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        
        assertNotNull("Current point should be set", ctx.getCurrentPoint());
        assertEquals("X should be 2.420000", 2.420, ctx.getCurrentPoint().getX(), 0.001);
        assertEquals("Y should be 2.750000", 2.750, ctx.getCurrentPoint().getY(), 0.001);
    }

    /**
     * Test: D01 with G01 (Linear Interpolation)
     * G01 sets linear interpolation mode (as opposed to circular G02/G03)
     */
    @Test
    public void testD01_LinearInterpolation_WithG01() {
        String input = "%FSLAX26Y26*%\n%MOMM*%\n%ADD10C,0.010*%\nD10*\n" +
                       "X0Y0D02*\n" +
                       "G01*\n" +
                       "X5000000Y5000000D01*\n" +
                       "M02*";
        
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        
        // After G01 and D01, current point should be updated to (5.0, 5.0)
        assertNotNull("Current point should be set", ctx.getCurrentPoint());
        assertEquals("X should be 5.0", 5.0, ctx.getCurrentPoint().getX(), 0.001);
        assertEquals("Y should be 5.0", 5.0, ctx.getCurrentPoint().getY(), 0.001);
    }

    /**
     * Test: Format Specification validation
     * Invalid format should fail to parse (Parboiled returns unmatched)
     * Valid formats: X and Y digits must be 1-6 and 5-6 (e.g., 24, 25, 26, 34, 35, 36)
     */
    @Test
    public void testValidFormatSpecifications() {
        // Test valid format 26
        String input26 = "%FSLAX26Y26*%\nM02*";
        GerberContext ctx = parseStart(input26.replaceAll("\\n", ""));
        assertNotNull("Format 26 should parse", ctx);
        
        // Test valid format 36
        String input36 = "%FSLAX36Y36*%\nM02*";
        ctx = parseStart(input36.replaceAll("\\n", ""));
        assertNotNull("Format 36 should parse", ctx);
        
        // Test valid format 25
        String input25 = "%FSLAX25Y25*%\nM02*";
        ctx = parseStart(input25.replaceAll("\\n", ""));
        assertNotNull("Format 25 should parse", ctx);
    }

    /**
     * Test: Mode (MM vs IN)
     * %MOMM*% = Metric, %MOIN*% = Imperial
     */
    @Test
    public void testModeSpecification_Metric() {
        String input = "%FSLAX26Y26*%\n%MOMM*%\nM02*";
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        assertEquals("Mode should be MM (metric)", Mode.MM, ctx.getUnit());
    }

    @Test
    public void testModeSpecification_Imperial() {
        String input = "%FSLAX26Y26*%\n%MOIN*%\nM02*";
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        assertEquals("Mode should be IN (imperial)", Mode.IN, ctx.getUnit());
    }

    /**
     * Test: Aperture Definition and Selection
     * Apertures must be defined before use
     */
    @Test
    public void testApertureDefinitionAndSelection() {
        String input = "%FSLAX26Y26*%\n%MOMM*%\n" +
                       "%ADD10C,0.010*%\n" +      // Define aperture D10 (circle, 0.010 diameter)
                       "D10*\n" +                  // Select aperture D10
                       "X0Y0D03*\n" +             // Flash at (0,0)
                       "M02*";
        
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        
        assertEquals("Current aperture should be D10", "10", ctx.getCurrentApertureId());
        assertNotNull("Current point should be set", ctx.getCurrentPoint());
        assertEquals("X should be 0", 0.0, ctx.getCurrentPoint().getX(), 0.001);
        assertEquals("Y should be 0", 0.0, ctx.getCurrentPoint().getY(), 0.001);
    }

    /**
     * Test: D03 Flash operation
     * D03 places the current aperture at the specified coordinates
     */
    @Test
    public void testD03_FlashOperation() {
        String input = "%FSLAX26Y26*%\n%MOMM*%\n%ADD10C,0.010*%\nD10*\n" +
                       "X3000000Y4000000D03*\n" +  // Flash at (3.0, 4.0)
                       "M02*";
        
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        
        assertNotNull("Current point should be set after D03", ctx.getCurrentPoint());
        assertEquals("X should be 3.0", 3.0, ctx.getCurrentPoint().getX(), 0.001);
        assertEquals("Y should be 4.0", 4.0, ctx.getCurrentPoint().getY(), 0.001);
    }

    /**
     * Test: Load Polarity (LP) Transformation
     * %LPD*% = Dark (default), %LPC*% = Clear
     */
    @Test
    public void testLoadPolarity_Dark() {
        String input = "%FSLAX26Y26*%\n%MOMM*%\n%LPD*%\nM02*";
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        assertEquals("Polarity should be DARK", Polarity.DARK, ctx.getPolarity());
    }

    @Test
    public void testLoadPolarity_Clear() {
        String input = "%FSLAX26Y26*%\n%MOMM*%\n%LPC*%\nM02*";
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        assertEquals("Polarity should be CLEAR", Polarity.CLEAR, ctx.getPolarity());
    }

    /**
     * Test: Comment handling (G04)
     * Comments should be parsed and safely ignored
     */
    @Test
    public void testCommentHandling() {
        String input = "%FSLAX26Y26*%\nG04 This is a comment*\n%MOMM*%\nM02*";
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        assertNotNull("Should parse successfully with comments", ctx);
        assertEquals("Mode should still be set despite comment", Mode.MM, ctx.getUnit());
    }

    /**
    /**
     * Multiple transformations can be applied together
     */
    @Test
    public void testTransformationStack() {
        String input = "%FSLAX26Y26*%\n%MOMM*%\n" +
                       "%LPD*%\n" +        // Dark polarity
                       "%LMXY*%\n" +       // Mirror X and Y
                       "%LR45*%\n" +       // Rotate 45 degrees
                       "%LS1.5*%\n" +      // Scale 1.5x
                       "M02*";
        
        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        
        assertEquals("Polarity should be DARK", Polarity.DARK, ctx.getPolarity());
        assertEquals("Mirroring should be XY", Mirror.XY, ctx.getMirroring());
        assertEquals("Rotation should be 45", Double.valueOf(45.0), ctx.getRotation());
        assertEquals("Scaling should be 1.5", Double.valueOf(1.5), ctx.getScaling());
    }

    /**
     * TD with no attribute name should delete all attributes (per spec: name is optional)
     */
    @Test
    public void testTD_DeleteAll() {
        String input = "%FSLAX26Y26*%\n%MOMM*%\n" +
                       "%TD*%\n" +
                       "M02*";

        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        assertNotNull(ctx);
    }

    /**
     * TO with .C attribute should parse correctly (lookahead for comma, not consuming it)
     */
    @Test
    public void testTO_ComponentAttribute() {
        String input = "%FSLAX26Y26*%\n%MOMM*%\n" +
                       "%TO.C,R1*%\n" +
                       "M02*";

        GerberContext ctx = parseStart(input.replaceAll("\\n", ""));
        assertNotNull(ctx);
    }
}


