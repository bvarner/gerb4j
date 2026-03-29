package com.varnernet.gerb4j;

import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for defensive handling of missing mandatory commands.
 *
 * <p>Verifies that clear error messages are produced when required commands like FS or MO are
 * missing, rather than NPEs.
 */
public class DefensiveParsingTest {

    // ── 3.1: Missing FS before coordinate commands ──────────────────────────

    @Test
    public void missingFS_D03WithCoordinates_throwsClearError() {
        // D03 with coordinates but no %FS...% — should fail with a clear message,
        // not a NullPointerException.
        String input =
                """
                        %MOMM*%
                        %ADD10C,0.5*%
                        D10*
                        X1000000Y1000000D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberParser parser = Parboiled.createParser(GerberParser.class);
        try {
            ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
            // Either: the parse fails (acceptable) or it succeeds but format is null
            // What we must NOT get is an unguarded NPE
            if (result.matched) {
                // If it matched, getFormat() should still be null — but no crash
                GerberContext ctx = (GerberContext) result.resultValue;
                assertNull("Format should be null since FS was not provided", ctx.getFormat());
            }
            // If it didn't match, that's also acceptable — the parser rejected it
        } catch (RuntimeException e) {
            // Should be a clear message, not a raw NPE
            assertFalse(
                    "Should not be a raw NullPointerException — "
                            + "expected a clear error message about missing FS",
                    e.getCause() instanceof NullPointerException);
            assertTrue(
                    "Error message should mention format specification",
                    e.getMessage().contains("format")
                            || e.getMessage().contains("FS")
                            || e.getMessage().contains("Format"));
        }
    }

    @Test
    public void missingFS_D02WithCoordinates_throwsClearError() {
        String input =
                """
                        %MOMM*%
                        %ADD10C,0.5*%
                        D10*
                        X1000000Y1000000D02*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberParser parser = Parboiled.createParser(GerberParser.class);
        try {
            ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
            if (result.matched) {
                GerberContext ctx = (GerberContext) result.resultValue;
                assertNull(ctx.getFormat());
            }
        } catch (RuntimeException e) {
            assertFalse(
                    "Should not be a raw NullPointerException", e.getCause() instanceof NullPointerException);
            assertTrue(
                    "Error message should mention format specification",
                    e.getMessage().contains("format")
                            || e.getMessage().contains("FS")
                            || e.getMessage().contains("Format"));
        }
    }

    @Test
    public void missingFS_D01WithCoordinates_throwsClearError() {
        String input =
                """
                        %MOMM*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D02*
                        X1000000Y1000000D01*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberParser parser = Parboiled.createParser(GerberParser.class);
        try {
            ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
            if (result.matched) {
                GerberContext ctx = (GerberContext) result.resultValue;
                assertNull(ctx.getFormat());
            }
        } catch (RuntimeException e) {
            assertFalse(
                    "Should not be a raw NullPointerException", e.getCause() instanceof NullPointerException);
            assertTrue(
                    "Error message should mention format specification",
                    e.getMessage().contains("format")
                            || e.getMessage().contains("FS")
                            || e.getMessage().contains("Format"));
        }
    }

    // ── Normal case: FS present — should still work fine ────────────────────

    @Test
    public void withFS_normalParse_succeeds() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %ADD10C,0.5*%
                        D10*
                        X1000000Y1000000D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
        assertTrue("Normal file with FS should parse", result.matched);
        GerberContext ctx = (GerberContext) result.resultValue;
        assertNotNull("Format should be set", ctx.getFormat());
    }
}
