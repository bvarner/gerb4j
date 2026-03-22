package com.varnernet.gerb4j;
import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;
import static org.junit.Assert.*;
/**
 * Unit tests for Load Polarity (LP) command parsing.
 * Tests compliance with Gerber X2/X3 specification for Load Polarity transformations.
 */
public class LoadPolarityTest {
    private GerberContext parseStart(final String input) {
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
        assertTrue("Parse failed: " + (result.hasErrors() ? result.parseErrors : ""), result.matched);
        return (GerberContext) result.resultValue;
    }
    @Test
    public void testLP_Dark() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LPD*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Polarity.DARK, ctx.getPolarity());
    }
    @Test
    public void testLP_Clear() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LPC*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Polarity.CLEAR, ctx.getPolarity());
    }
    @Test
    public void testLP_Default() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Polarity.DARK, ctx.getPolarity());
    }
    @Test
    public void testLP_MultipleChanges() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LPD*%\n%LPC*%\n%LPD*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Polarity.DARK, ctx.getPolarity());
    }
    @Test
    public void testLP_WithOtherTransformations() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LMX*%\n%LPC*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Polarity.CLEAR, ctx.getPolarity());
        assertEquals(Mirror.X, ctx.getMirroring());
    }
    @Test
    public void testLP_AllTransformations() {
        String input = "%FSLAX36Y36*%\n%MOMM*%\n%LMXY*%\n%LR45*%\n%LS1.5*%\n%LPC*%\nM02*".replaceAll("\\s+", "");
        GerberContext ctx = parseStart(input);
        assertEquals(Polarity.CLEAR, ctx.getPolarity());
        assertEquals(Mirror.XY, ctx.getMirroring());
        assertEquals(Double.valueOf(45.0), ctx.getRotation());
        assertEquals(Double.valueOf(1.5), ctx.getScaling());
    }
}
