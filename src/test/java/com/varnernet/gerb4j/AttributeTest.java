package com.varnernet.gerb4j;

import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for Gerber attribute commands: TF (file), TA (aperture), TO (object), TD (delete).
 *
 * <p>Verifies that the parser correctly captures attribute names and values, stores them in {@link
 * GerberContext}, attaches aperture attributes to apertures at AD time, and clears them via TD.
 *
 * <p>Reference: Ucamco Gerber Format Specification §5.
 */
public class AttributeTest extends GerberParserTestBase {

    // ── GerberContext attribute dictionary tests (no parsing) ─────────────────

    @Test
    public void fileAttributeStorage() {
        GerberContext ctx = new GerberContext();
        assertNotNull(ctx.getFileAttributes());
        assertTrue(ctx.getFileAttributes().isEmpty());

        ctx.setFileAttribute(".FileFunction", List.of("Copper", "L1", "Top"));
        assertEquals(List.of("Copper", "L1", "Top"), ctx.getFileAttribute(".FileFunction"));
    }

    @Test
    public void apertureAttributeStorage() {
        GerberContext ctx = new GerberContext();
        assertNotNull(ctx.getApertureAttributes());
        assertTrue(ctx.getApertureAttributes().isEmpty());

        ctx.setApertureAttribute(".AperFunction", List.of("ViaDrill"));
        assertEquals(List.of("ViaDrill"), ctx.getApertureAttribute(".AperFunction"));
    }

    @Test
    public void objectAttributeStorage() {
        GerberContext ctx = new GerberContext();
        assertNotNull(ctx.getObjectAttributes());
        assertTrue(ctx.getObjectAttributes().isEmpty());

        ctx.setObjectAttribute(".N", List.of("Net1"));
        assertEquals(List.of("Net1"), ctx.getObjectAttribute(".N"));
    }

    @Test
    public void deleteSpecificAttribute() {
        GerberContext ctx = new GerberContext();
        ctx.setFileAttribute(".FileFunction", List.of("Copper"));
        ctx.setApertureAttribute(".AperFunction", List.of("ViaDrill"));
        ctx.setObjectAttribute(".N", List.of("Net1"));

        ctx.deleteAttribute(".FileFunction");
        assertNull(ctx.getFileAttribute(".FileFunction"));

        // The others should remain
        assertNotNull(ctx.getApertureAttribute(".AperFunction"));
        assertNotNull(ctx.getObjectAttribute(".N"));
    }

    @Test
    public void deleteAllAttributes() {
        GerberContext ctx = new GerberContext();
        ctx.setFileAttribute(".FileFunction", List.of("Copper"));
        ctx.setApertureAttribute(".AperFunction", List.of("ViaDrill"));
        ctx.setObjectAttribute(".N", List.of("Net1"));

        // TD with no name clears all aperture and object attributes
        ctx.deleteAllApertureAndObjectAttributes();
        assertTrue(ctx.getApertureAttributes().isEmpty());
        assertTrue(ctx.getObjectAttributes().isEmpty());
        // File attributes are NOT cleared by a bare TD
        assertNotNull(ctx.getFileAttribute(".FileFunction"));
    }

    // ── Aperture attribute snapshot at AD time ───────────────────────────────

    @Test
    public void apertureAttributeSnapshotAtADTime() {
        GerberContext ctx = new GerberContext();
        ctx.setApertureAttribute(".AperFunction", List.of("ViaDrill"));

        Aperture aperture = new CircleAperture("D10", "0.1", null);
        Map<String, List<String>> snapshot = ctx.snapshotApertureAttributes();
        aperture.setAttributes(snapshot);

        assertEquals(List.of("ViaDrill"), aperture.getAttribute(".AperFunction"));

        // Changing the context after snapshot should NOT affect the aperture
        ctx.setApertureAttribute(".AperFunction", List.of("ComponentDrill"));
        assertEquals(List.of("ViaDrill"), aperture.getAttribute(".AperFunction"));
    }

    // ── Parser integration tests ─────────────────────────────────────────────

    @Test
    public void parseTFFileFunction() {
        String input =
                """
                        %TF.FileFunction,Copper,L1,Top*%
                        %FSLAX26Y26*%
                        %MOMM*%
                        %ADD10C,0.1*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);
        List<String> values = ctx.getFileAttribute(".FileFunction");
        assertNotNull("TF.FileFunction should be stored", values);
        assertEquals(3, values.size());
        assertEquals("Copper", values.get(0));
        assertEquals("L1", values.get(1));
        assertEquals("Top", values.get(2));
    }

    @Test
    public void parseTFGenerationSoftware() {
        String input =
                """
                        %TF.GenerationSoftware,KiCad,Pcbnew,7.0.0*%
                        %FSLAX26Y26*%
                        %MOMM*%
                        %ADD10C,0.1*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);
        List<String> values = ctx.getFileAttribute(".GenerationSoftware");
        assertNotNull("TF.GenerationSoftware should be stored", values);
        assertEquals(3, values.size());
        assertEquals("KiCad", values.get(0));
        assertEquals("Pcbnew", values.get(1));
        assertEquals("7.0.0", values.get(2));
    }

    @Test
    public void parseTAAttachedToAperture() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %TA.AperFunction,ViaDrill*%
                        %ADD10C,0.3*%
                        %TA.AperFunction,ComponentDrill*%
                        %ADD11C,0.8*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);

        Aperture a10 = ctx.getAperture("10");
        assertNotNull("Aperture D10 should exist", a10);
        assertEquals(List.of("ViaDrill"), a10.getAttribute(".AperFunction"));

        Aperture a11 = ctx.getAperture("11");
        assertNotNull("Aperture D11 should exist", a11);
        assertEquals(List.of("ComponentDrill"), a11.getAttribute(".AperFunction"));
    }

    @Test
    public void parseTOObjectAttribute() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %ADD10C,0.1*%
                        %TO.N,VCC*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);
        List<String> net = ctx.getObjectAttribute(".N");
        assertNotNull("TO.N should be stored", net);
        assertEquals(1, net.size());
        assertEquals("VCC", net.get(0));
    }

    @Test
    public void parseTDDeletesSpecificAttribute() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %ADD10C,0.1*%
                        %TO.N,VCC*%
                        %TD.N*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);
        assertNull("TD.N should have cleared .N", ctx.getObjectAttribute(".N"));
    }

    @Test
    public void parseTDBareDeletesAllApertureAndObjectAttributes() {
        String input =
                """
                        %FSLAX26Y26*%
                        %MOMM*%
                        %TF.FileFunction,Copper,L1,Top*%
                        %TA.AperFunction,ViaDrill*%
                        %TO.N,VCC*%
                        %TD*%
                        %ADD10C,0.1*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);
        // Bare TD clears aperture and object attributes
        assertTrue(
                "Aperture attributes should be empty after bare TD", ctx.getApertureAttributes().isEmpty());
        assertTrue(
                "Object attributes should be empty after bare TD", ctx.getObjectAttributes().isEmpty());
        // File attributes are NOT cleared by bare TD
        assertNotNull("TF should survive bare TD", ctx.getFileAttribute(".FileFunction"));
    }

    @Test
    public void parseTFWithNoValues() {
        // Some TF commands have just a name with no comma-separated values
        String input =
                """
                        %TF.SameCoordinates*%
                        %FSLAX26Y26*%
                        %MOMM*%
                        %ADD10C,0.1*%
                        D10*
                        X0Y0D03*
                        M02*
                        """
                        .replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);
        List<String> values = ctx.getFileAttribute(".SameCoordinates");
        assertNotNull("TF.SameCoordinates should be stored", values);
        assertTrue("Values should be empty for a valueless TF", values.isEmpty());
    }
}
