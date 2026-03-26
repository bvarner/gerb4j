package com.varnernet.gerb4j;

import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

import static org.junit.Assert.*;

/**
 * Negative / edge-case tests for malformed or unusual Gerber input.
 *
 * <p>These tests verify that the parser does not crash (NPE, stack overflow,
 * etc.) on inputs that are invalid or edge-case per the Gerber specification.
 * Some malformed inputs are accepted gracefully due to the lenient PEG grammar
 * (e.g. the unknown-extended-command catch-all); these tests document that
 * behaviour rather than prescribing strict rejection.</p>
 */
public class MalformedInputTest {

    private ParsingResult<?> tryParse(String gerber) {
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        return new ReportingParseRunner<>(parser.Start()).run(gerber);
    }

    // ── Minimal valid file ──────────────────────────────────────────────────────

    @Test
    public void m02Only_parsesSuccessfully() {
        ParsingResult<?> result = tryParse("M02*");
        assertTrue("M02* alone should be a valid (empty) Gerber file", result.matched);
    }

    // ── Flash before aperture selected — no crash ───────────────────────────────

    @Test
    public void flashBeforeApertureSelected_doesNotCrash() {
        String input = "%FSLAX26Y26*%%MOMM*%%ADD10C,0.5*%X100000Y100000D03*M02*";
        try {
            ParsingResult<?> result = tryParse(input);
            if (result.matched) {
                GerberContext ctx = (GerberContext) result.resultValue;
                assertNotNull("Context should still exist", ctx);
            }
        } catch (Exception e) {
            assertFalse("Should not get unguarded NPE",
                    e instanceof NullPointerException ||
                    (e.getCause() != null && e.getCause() instanceof NullPointerException));
        }
    }

    // ── D01 with no coordinates (modal repeat) ──────────────────────────────────

    @Test
    public void d01_noCoordinates_parsesAsModalRepeat() {
        String input = "%FSLAX26Y26*%%MOMM*%%ADD10C,0.5*%D10*X0Y0D02*D01*M02*";
        ParsingResult<?> result = tryParse(input);
        assertTrue("D01* with no coordinates should be valid (modal repeat)", result.matched);
    }

    // ── AD referencing a macro name ─────────────────────────────────────────────

    @Test
    public void adWithMacroName_parsesAsTemplateAperture() {
        String input = "%FSLAX26Y26*%%MOMM*%%AMCUSTOM*1,1,0.5,0,0*%%ADD10CUSTOM*%M02*";
        ParsingResult<?> result = tryParse(input);
        assertTrue("AD referencing a macro should parse", result.matched);
    }

    // ── Graceful handling of unusual inputs — no crash tests ────────────────────

    @Test
    public void emptyInput_noCrash() {
        try {
            ParsingResult<?> result = tryParse("");
            // Whether it matches or not, it should not crash
            assertNotNull(result);
        } catch (Exception e) {
            assertFalse("Empty input should not cause NPE",
                    e instanceof NullPointerException);
        }
    }

    @Test
    public void garbageInput_noCrash() {
        try {
            ParsingResult<?> result = tryParse("this is not gerber at all");
            assertNotNull(result);
        } catch (Exception e) {
            assertFalse("Garbage input should not cause NPE",
                    e instanceof NullPointerException);
        }
    }

    @Test
    public void missingM02_noCrash() {
        String input = "%FSLAX26Y26*%%MOMM*%%ADD10C,0.5*%D10*X100000Y100000D03*";
        try {
            ParsingResult<?> result = tryParse(input);
            assertNotNull(result);
        } catch (Exception e) {
            assertFalse("Missing M02 should not cause NPE",
                    e instanceof NullPointerException);
        }
    }

    @Test
    public void unclosedExtendedCommand_noCrash() {
        String input = "%FSLAX26Y26M02*";
        try {
            ParsingResult<?> result = tryParse(input);
            assertNotNull(result);
        } catch (Exception e) {
            assertFalse("Unclosed extended command should not cause NPE",
                    e instanceof NullPointerException);
        }
    }

    @Test
    public void unclosedRegion_noCrash() {
        String input = "%FSLAX26Y26*%%MOMM*%%ADD10C,0.5*%D10*G36*X0Y0D02*X100000Y0D01*M02*";
        try {
            ParsingResult<?> result = tryParse(input);
            assertNotNull(result);
        } catch (Exception e) {
            assertFalse("Unclosed region should not cause NPE",
                    e instanceof NullPointerException);
        }
    }

    @Test
    public void invalidApertureId_D00_noCrash() {
        String input = "%FSLAX26Y26*%%MOMM*%%ADD00C,0.5*%M02*";
        try {
            ParsingResult<?> result = tryParse(input);
            assertNotNull(result);
        } catch (Exception e) {
            assertFalse("Invalid aperture ID should not cause NPE",
                    e instanceof NullPointerException);
        }
    }

    @Test
    public void invalidFormatDigits_noCrash() {
        String input = "%FSLAX00Y00*%M02*";
        try {
            ParsingResult<?> result = tryParse(input);
            assertNotNull(result);
        } catch (Exception e) {
            assertFalse("Invalid format digits should not cause NPE",
                    e instanceof NullPointerException);
        }
    }

    @Test
    public void invalidUnit_noCrash() {
        String input = "%MOXX*%M02*";
        try {
            ParsingResult<?> result = tryParse(input);
            assertNotNull(result);
        } catch (Exception e) {
            assertFalse("Invalid unit should not cause NPE",
                    e instanceof NullPointerException);
        }
    }

    @Test
    public void duplicateFS_noCrash() {
        String input = "%FSLAX26Y26*%%FSLAX36Y36*%%MOMM*%M02*";
        try {
            ParsingResult<?> result = tryParse(input);
            assertNotNull(result);
        } catch (Exception e) {
            assertFalse("Duplicate FS should not cause NPE",
                    e instanceof NullPointerException);
        }
    }
}
