package com.varnernet.gerb4j;

import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests for §3.4 forward-compatibility: unknown extended commands ({@code %XX…*%}) should be
 * accepted and silently ignored rather than causing a parse failure.
 */
public class UnknownExtendedCommandTest {

    private ParsingResult<?> parse(String input) {
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        return new ReportingParseRunner<>(parser.Start()).run(input);
    }

    @Test
    public void unknownExtendedCommand_isAcceptedAndIgnored() {
        // A minimal valid file with an unknown %ZZ…*% command inserted.
        String input = "%FSLAX26Y26*%%MOMM*%%ZZSomeUnknownContent*%M02*";

        ParsingResult<?> result = parse(input);
        assertTrue("File with unknown extended command should parse successfully", result.matched);
    }

    @Test
    public void unknownExtendedCommand_doesNotAffectParsedState() {
        // Verify that the unknown command is truly ignored — context is unchanged.
        String input =
                "%FSLAX26Y26*%%MOMM*%%ADD10C,0.5*%D10*%XYArbitraryData123*%X100000Y100000D03*M02*";

        ParsingResult<?> result = parse(input);
        assertTrue("Parse should succeed", result.matched);

        GerberContext ctx = (GerberContext) result.resultValue;
        assertNotNull("Format should be set", ctx.getFormat());
        assertNotNull("Aperture D10 should be defined", ctx.getAperture("10"));
    }

    @Test
    public void multipleUnknownExtendedCommands_areAccepted() {
        String input = "%FSLAX26Y26*%%MOMM*%%QQfoo*%%RRbar*%%WWbaz*%M02*";

        ParsingResult<?> result = parse(input);
        assertTrue("Multiple unknown extended commands should parse successfully", result.matched);
    }
}
