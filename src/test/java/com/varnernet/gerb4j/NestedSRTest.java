package com.varnernet.gerb4j;

import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParseTreeUtils;
import org.parboiled.support.ParsingResult;

import com.varnernet.gerb4j.render.BlockOperation;
import com.varnernet.gerb4j.render.GerberOperation;

import java.util.List;

import static org.junit.Assert.*;

/**
 * Tests for Step-and-Repeat (SR) inside Block contexts (AB / SR).
 *
 * <p>Per Gerber spec §4.10, SR is valid inside any block context.  The
 * {@code Block()} parser rule must include {@code SRStatement()} as an
 * alternative for nested SR to parse correctly.</p>
 */
public class NestedSRTest {

    private GerberContext parseGerber(String input) {
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
        String tree = ParseTreeUtils.printNodeTree(result);
        System.err.println(tree);
        assertTrue("Gerber input should parse successfully", result.matched);
        return (GerberContext) result.resultValue;
    }

    /**
     * An SR block nested inside an AB block should parse without error.
     * The AB block defines an aperture whose body contains the SR repetitions.
     */
    @Test
    public void srInsideABBlockParses() {
        // AB block D20 contains an SR that repeats a flash 3 times along X
        String input = """
                %FSLAX26Y26*%
                %MOMM*%
                %ADD10C,0.5*%
                %ABD20*%
                %SRX3Y1I1.000000J0.000000*%
                D10*
                X0Y0D03*
                %SR*%
                %AB*%
                D20*
                X5000000Y5000000D03*
                M02*
                """.replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);

        // The AB block should have registered aperture D20
        Aperture d20 = ctx.getAperture("20");
        assertNotNull("Aperture D20 (AB block) should be defined", d20);
        assertTrue("D20 should be a BlockAperture", d20 instanceof BlockAperture);
    }

    /**
     * An SR block nested inside another SR block should parse without error.
     */
    @Test
    public void srInsideSRBlockParses() {
        // Outer SR repeats 2x along Y; inner SR repeats 3x along X
        String input = """
                %FSLAX26Y26*%
                %MOMM*%
                %ADD10C,0.5*%
                %SRX1Y2I0.000000J2.000000*%
                %SRX3Y1I1.000000J0.000000*%
                D10*
                X0Y0D03*
                %SR*%
                %SR*%
                M02*
                """.replaceAll("\\s+", "");

        GerberContext ctx = parseGerber(input);

        // The outer SR should produce a BlockOperation in the top-level ops.
        List<GerberOperation> ops = ctx.getTopLevelOperations();
        assertFalse("Should have at least one top-level operation", ops.isEmpty());

        // Find the outer BlockOperation (SR)
        BlockOperation outerSR = null;
        for (GerberOperation op : ops) {
            if (op instanceof BlockOperation) {
                outerSR = (BlockOperation) op;
                break;
            }
        }
        assertNotNull("Outer SR BlockOperation should exist", outerSR);
        assertEquals("Outer SR repeatY should be 2", Integer.valueOf(2), outerSR.getRepeatY());

        // The outer SR's operations should contain the inner SR BlockOperation
        List<GerberOperation> innerOps = outerSR.getOperations();
        BlockOperation innerSR = null;
        for (GerberOperation op : innerOps) {
            if (op instanceof BlockOperation) {
                innerSR = (BlockOperation) op;
                break;
            }
        }
        assertNotNull("Inner SR BlockOperation should exist inside outer SR", innerSR);
        assertEquals("Inner SR repeatX should be 3", Integer.valueOf(3), innerSR.getRepeatX());
    }
}

