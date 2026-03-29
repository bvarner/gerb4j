package com.varnernet.gerb4j;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Tests for deprecated Gerber commands (§8) that must be accepted for backward compatibility with
 * legacy (pre-X2) files.
 */
public class DeprecatedCommandsTest extends GerberParserTestBase {

    // ── G54 — legacy select-aperture prefix ──────────────────────────────────

    @Test
    public void g54SelectAperture() {
        // G54Dnn* is the legacy form of Dnn*
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %ADD10C,0.5*%
                        G54D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);
        // Should have selected aperture 10
        assertEquals("10", ctx.getCurrentApertureId());
    }

    // ── G70 / G71 — legacy unit commands ─────────────────────────────────────

    @Test
    public void g70SetsImperialUnits() {
        String input =
                """
                        %FSLAX26Y26*%
                        G70*
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);
        assertEquals(Mode.IN, ctx.getUnit());
    }

    @Test
    public void g71SetsMetricUnits() {
        String input =
                """
                        %FSLAX26Y26*%
                        G71*
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);
        assertEquals(Mode.MM, ctx.getUnit());
    }

    // ── G90 / G91 — absolute / incremental mode ─────────────────────────────

    @Test
    public void g90AbsoluteModeAccepted() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        G90*
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input); // Should not throw
    }

    @Test
    public void g91IncrementalModeAccepted() {
        // G91 is deprecated and should warn, but still parse
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        G91*
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input); // Should not throw
    }

    // ── M00 / M01 — legacy program stop ──────────────────────────────────────

    @Test
    public void m00ProgramStopAccepted() {
        // M00 should be treated as equivalent to M02 (end of file)
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M00*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input);
    }

    @Test
    public void m01OptionalStopAccepted() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M01*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input);
    }

    // ── %IP — image polarity ─────────────────────────────────────────────────

    @Test
    public void ipImagePolarityAccepted() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %IPPOS*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input);
    }

    @Test
    public void ipImagePolarityNegative() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %IPNEG*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input);
    }

    // ── %AS — axis select ────────────────────────────────────────────────────

    @Test
    public void asAxisSelectAccepted() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %ASAXBY*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input);
    }

    // ── %OF — offset ─────────────────────────────────────────────────────────

    @Test
    public void ofOffsetAccepted() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %OFA0B0*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input);
    }

    // ── %MI — mirror image ───────────────────────────────────────────────────

    @Test
    public void miMirrorImageAccepted() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %MIA0B0*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input);
    }

    // ── %SF — scale factor ───────────────────────────────────────────────────

    @Test
    public void sfScaleFactorAccepted() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %SFA1.0B1.0*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input);
    }

    // ── %IN — image name ─────────────────────────────────────────────────────

    @Test
    public void inImageNameAccepted() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %INmy_layer_name*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input);
    }

    // ── %LN — layer name ─────────────────────────────────────────────────────

    @Test
    public void lnLayerNameAccepted() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %LNtop_copper*%
                        %ADD10C,0.5*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        parseGerber(input);
    }
}
