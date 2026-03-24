package com.varnernet.gerb4j;

import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.Rule;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParseTreeUtils;
import org.parboiled.support.ParsingResult;
import org.parboiled.support.Var;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Unit test for simple App.
 */
public class GerberParserTest {
    private String loadfile(final String name) {
        try (InputStream in = getClass().getResourceAsStream(name);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int length = 0;
            while ((length = in.read(buffer)) != -1) {
                out.write(buffer, 0, length);
            }
            return out.toString(StandardCharsets.UTF_8).replaceAll("\\s+", "");
        } catch (final IOException ioe) {
            // We're testing, so toss this one waaaaay up.
            throw new RuntimeException(ioe);
        }
    }

    private GerberContext parseAs(final String input, final Rule baseRule) {
        ParsingResult<GerberContext> result = new ReportingParseRunner(baseRule).run(input);
        String parseTreePrintout = ParseTreeUtils.printNodeTree(result);
        System.err.println(parseTreePrintout);
        assertTrue(result.matched);
        return result.resultValue;
    }


    /**
     * Tests the ability of the parser to properly parse the basic example on page 10 of the Gerber X2 spec.
     */
    @Test
    public void CanParseSimpleExample() {
        String input = """
                %FSLAX26Y26*%
                %MOMM*%
                %ADD100C,1.5*%
                D100*
                X0Y0D03*
                M02*
                """.replaceAll("\\s+", "");

        GerberContext gerber = parseAs(input, Parboiled.createParser(GerberParser.class).Start());
        assertEquals(Mode.MM, gerber.getUnit());
        assertEquals(2, gerber.getFormat().xLeading);
        assertEquals(6, gerber.getFormat().xTrailing);
        assertEquals(2, gerber.getFormat().yLeading);
        assertEquals(6, gerber.getFormat().yTrailing);

        assertEquals(1, gerber.getApertureCount());
    }

    /**
     * Tests the ability of the parser to properly parse the Annotated Two Square Boxes example from page 24-25 of the
     * Gerber X2 Spec.
     */
    @Test
    public void TwoSquareBoxes() {
        String input = loadfile("/layers/2-13-1_Two_square_boxes.gbr");

        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }

    @Test
    public void PolaritiesAndApertures() {
        String input = loadfile("/layers/2-13-2_Polarities_and_Apertures.gbr");

        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }

    @Test
    public void NestedBlocks() {
        String input = loadfile("/layers/4-6-4_Nested_blocks.gbr");
        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }

    @Test
    public void BlockWithDifferentOrientations() {
        String input = loadfile("/layers/4-11-6_Block_with_different_orientations.gbr");
        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }

    @Test
    public void ADrillFile() {
        String input = loadfile("/layers/6-1-6-2_A_drill_file.gbr");
        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }

    @Test
    public void MacroVariable() {
        String[] input = new String[]{
                "$5",
                "$10",
                "$010234"
        };

        for (String i : input) {
            parseAs(i, Parboiled.createParser(GerberParser.class).MacroVariable());
        }
    }

    public void Term() {
        String[] input = new String[]{
                "$4",
                "8",
                "8.0",
                "0.567",
                "$2/3",
        };

        for (String i : input) {
            parseAs(i, Parboiled.createParser(GerberParser.class).Term());
        }
    }

    @Test
    public void VariableDefinition() {
        String[] input = new String[]{
                "$4=3*",
                "$3=$5*",
                "$6=$3/4*",
                "$5=$1/2-$3*"
        };

        for (String i : input) {
            parseAs(i, Parboiled.createParser(GerberParser.class).VariableDefinition());
        }
    }

    @Test
    public void Expr() {
        String[] input = new String[]{
                "$2/2-$3+$5",
                "$1/2-3/2x$3+$4"
        };
        for (String i : input) {
            parseAs(i, Parboiled.createParser(GerberParser.class).Expr());
        }
    }

    @Test
    public void UnsignedDecimal() {
        String[] input = new String[]{
                "4",
                "8.",
                "5.0",
                "0456.8745",
                ".8675"
        };

        for (String i : input) {
            Var<String> result = new Var<>();
            parseAs(i, Parboiled.createParser(GerberParser.class).UnsignedDecimal(result));
            assertEquals(i, result.get());
        }
    }

    @Test
    public void Decimal() {
        String[] input = new String[]{
                "4",
                "8.",
                "5.0",
                "0456.8745",
                ".8675",
                "-5.0",
                "+3.14",
                "-0.5",
                "+100",
                "-.25"
        };

        for (String i : input) {
            Var<String> result = new Var();
            parseAs(i, Parboiled.createParser(GerberParser.class).Decimal(result));
            assertEquals(i, result.get());
        }
    }


    @Test
    public void Factor() {
        String[] input = new String[]{
                // Unsigned Decimals.
                "8.",
                "5.0",
                "0456.8745",
                ".8675",
                // Macro Variables
                "$5",
                "$0234",
                "$01",
                "$1",
                // Expressions
                "(2-1)",
                "(5x6)"
        };

        for (String i : input) {
            parseAs(i, Parboiled.createParser(GerberParser.class).Factor());
        }
    }

    @Test
    public void SampleMacro() {
        String input = loadfile("/layers/sample_macro.gbr");

        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }

    @Test
    public void SampleMacroX1() {
        String input = loadfile("/layers/sample_macro_X1.gbr");

        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }

    @Test
    public void SMDPrim20() {
        String input = loadfile("/layers/SMD_prim_20.gbr");

        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }

    @Test
    public void SMDPrim20X1() {
        String input = loadfile("/layers/SMD_prim_20_X1.gbr");

        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }

    @Test
    public void SMDPrim21() {
        String input = loadfile("/layers/SMD_prim_21.gbr");

        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }

    @Test
    public void SMDPrim21X1() {
        String input = loadfile("/layers/SMD_prim_21_X1.gbr");

        parseAs(input, Parboiled.createParser(GerberParser.class).Start());
    }
}
