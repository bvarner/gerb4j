package com.varnernet.gerb4j;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for the standard file-attribute convenience accessors on {@link GerberContext}.
 */
public class VisualizationHelpersTest extends GerberParserTestBase {

    // ── getFileFunction / getFileFunctionType ─────────────────────────────────

    @Test
    public void fileFunction_copperLayer() {
        GerberContext ctx = parseGerber(gerber("%TF.FileFunction,Copper,L1,Top*%"));
        List<String> ff = ctx.getFileFunction();
        assertNotNull(ff);
        assertEquals(List.of("Copper", "L1", "Top"), ff);
        assertEquals("Copper", ctx.getFileFunctionType());
    }

    @Test
    public void fileFunction_drillFile() {
        GerberContext ctx = parseGerber(gerber("%TF.FileFunction,Plated,1,8,PTH*%"));
        assertEquals(List.of("Plated", "1", "8", "PTH"), ctx.getFileFunction());
        assertEquals("Plated", ctx.getFileFunctionType());
    }

    @Test
    public void fileFunction_null_whenAbsent() {
        GerberContext ctx = parseGerber(gerber(""));
        assertNull(ctx.getFileFunction());
        assertNull(ctx.getFileFunctionType());
    }

    // ── getFileFunctionSide ───────────────────────────────────────────────────

    @Test
    public void fileFunctionSide_copperTop() {
        GerberContext ctx = parseGerber(gerber("%TF.FileFunction,Copper,L1,Top*%"));
        assertEquals("Top", ctx.getFileFunctionSide());
    }

    @Test
    public void fileFunctionSide_copperBottom() {
        GerberContext ctx = parseGerber(gerber("%TF.FileFunction,Copper,L2,Bot*%"));
        assertEquals("Bot", ctx.getFileFunctionSide());
    }

    @Test
    public void fileFunctionSide_copperInner() {
        GerberContext ctx = parseGerber(gerber("%TF.FileFunction,Copper,L3,Inr*%"));
        assertEquals("Inr", ctx.getFileFunctionSide());
    }

    @Test
    public void fileFunctionSide_soldermaskTop() {
        GerberContext ctx = parseGerber(gerber("%TF.FileFunction,Soldermask,Top*%"));
        assertEquals("Top", ctx.getFileFunctionSide());
    }

    @Test
    public void fileFunctionSide_legendBot() {
        GerberContext ctx = parseGerber(gerber("%TF.FileFunction,Legend,Bot*%"));
        assertEquals("Bot", ctx.getFileFunctionSide());
    }

    @Test
    public void fileFunctionSide_profile_null() {
        // Profile layers have no side — second token is "NP", not a side
        GerberContext ctx = parseGerber(gerber("%TF.FileFunction,Profile,NP*%"));
        assertNull(ctx.getFileFunctionSide());
    }

    @Test
    public void fileFunctionSide_null_whenAbsent() {
        GerberContext ctx = parseGerber(gerber(""));
        assertNull(ctx.getFileFunctionSide());
    }

    // ── getCopperLayerNumber ──────────────────────────────────────────────────

    @Test
    public void copperLayerNumber_L1() {
        GerberContext ctx = parseGerber(gerber("%TF.FileFunction,Copper,L1,Top*%"));
        assertEquals(Integer.valueOf(1), ctx.getCopperLayerNumber());
    }

    @Test
    public void copperLayerNumber_L12() {
        GerberContext ctx = new GerberContext();
        ctx.setFileAttribute(".FileFunction", List.of("Copper", "L12", "Inr"));
        assertEquals(Integer.valueOf(12), ctx.getCopperLayerNumber());
    }

    @Test
    public void copperLayerNumber_null_forNonCopper() {
        GerberContext ctx = new GerberContext();
        ctx.setFileAttribute(".FileFunction", List.of("Soldermask", "Top"));
        assertNull(ctx.getCopperLayerNumber());
    }

    @Test
    public void copperLayerNumber_null_whenAbsent() {
        GerberContext ctx = new GerberContext();
        assertNull(ctx.getCopperLayerNumber());
    }

    // ── getFilePolarity ───────────────────────────────────────────────────────

    @Test
    public void filePolarity_positive() {
        GerberContext ctx = parseGerber(gerber("%TF.FilePolarity,Positive*%"));
        assertEquals("Positive", ctx.getFilePolarity());
    }

    @Test
    public void filePolarity_negative() {
        GerberContext ctx = new GerberContext();
        ctx.setFileAttribute(".FilePolarity", List.of("Negative"));
        assertEquals("Negative", ctx.getFilePolarity());
    }

    @Test
    public void filePolarity_null_whenAbsent() {
        GerberContext ctx = new GerberContext();
        assertNull(ctx.getFilePolarity());
    }

    // ── getPartType ───────────────────────────────────────────────────────────

    @Test
    public void partType_single() {
        GerberContext ctx = parseGerber(gerber("%TF.Part,Single*%"));
        assertEquals("Single", ctx.getPartType());
    }

    @Test
    public void partType_null_whenAbsent() {
        GerberContext ctx = new GerberContext();
        assertNull(ctx.getPartType());
    }

    // ── getGenerationSoftware ─────────────────────────────────────────────────

    @Test
    public void generationSoftware() {
        GerberContext ctx = parseGerber(gerber("%TF.GenerationSoftware,KiCad,Pcbnew,6.0.0*%"));
        List<String> gs = ctx.getGenerationSoftware();
        assertNotNull(gs);
        assertEquals("KiCad", gs.get(0));
        assertEquals("Pcbnew", gs.get(1));
        assertEquals("6.0.0", gs.get(2));
    }

    @Test
    public void generationSoftware_null_whenAbsent() {
        GerberContext ctx = new GerberContext();
        assertNull(ctx.getGenerationSoftware());
    }

    // ── getCreationDate ───────────────────────────────────────────────────────

    @Test
    public void creationDate() {
        GerberContext ctx = parseGerber(gerber("%TF.CreationDate,2024-01-15T10:30:00Z*%"));
        assertEquals("2024-01-15T10:30:00Z", ctx.getCreationDate());
    }

    @Test
    public void creationDate_null_whenAbsent() {
        GerberContext ctx = new GerberContext();
        assertNull(ctx.getCreationDate());
    }

    // ── getProjectId ──────────────────────────────────────────────────────────

    @Test
    public void projectId() {
        GerberContext ctx = parseGerber(gerber("%TF.ProjectId,MyBoard,{guid},rev1*%"));
        List<String> pid = ctx.getProjectId();
        assertNotNull(pid);
        assertEquals("MyBoard", pid.get(0));
    }

    @Test
    public void projectId_null_whenAbsent() {
        GerberContext ctx = new GerberContext();
        assertNull(ctx.getProjectId());
    }

    // ── hasSameCoordinates / getSameCoordinatesId ─────────────────────────────

    @Test
    public void sameCoordinates_false_whenAbsent() {
        GerberContext ctx = new GerberContext();
        assertFalse(ctx.hasSameCoordinates());
        assertNull(ctx.getSameCoordinatesId());
    }

    @Test
    public void sameCoordinates_true_whenPresent() {
        GerberContext ctx = new GerberContext();
        ctx.setFileAttribute(".SameCoordinates", List.of("original"));
        assertTrue(ctx.hasSameCoordinates());
        assertEquals("original", ctx.getSameCoordinatesId());
    }

    // ── getMD5 ────────────────────────────────────────────────────────────────

    @Test
    public void md5_null_whenAbsent() {
        GerberContext ctx = new GerberContext();
        assertNull(ctx.getMD5());
    }

    @Test
    public void md5_value() {
        GerberContext ctx = new GerberContext();
        ctx.setFileAttribute(".MD5", List.of("abc123"));
        assertEquals("abc123", ctx.getMD5());
    }

    // ── helper ────────────────────────────────────────────────────────────────

    /**
     * Wraps an optional {@code %TF…*%} line in a minimal valid Gerber file.
     */
    private static String gerber(String extraCommand) {
        return (extraCommand
                + "%FSLAX26Y26*%"
                + "%MOMM*%"
                + "%ADD10C,0.1*%"
                + "D10*"
                + "X0Y0D03*"
                + "M02*");
    }
}
