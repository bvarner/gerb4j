package com.varnernet.gerb4j;

import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

import static org.junit.Assert.assertTrue;

/**
 * Abstract base class for tests that parse Gerber content.
 *
 * <p>Provides a single {@link #parseGerber(String)} convenience method that:</p>
 * <ol>
 *   <li>Strips all whitespace from the input (so callers may use multi-line
 *       text blocks for readability)</li>
 *   <li>Creates a fresh {@link GerberParser} via Parboiled</li>
 *   <li>Runs the {@code Start} rule</li>
 *   <li>Asserts that parsing succeeded</li>
 *   <li>Returns the resulting {@link GerberContext}</li>
 * </ol>
 */
public abstract class GerberParserTestBase {

    /**
     * Parses {@code input} as a complete Gerber file.
     *
     * @param input Gerber source text (whitespace is stripped before parsing)
     * @return the populated {@link GerberContext} produced by a successful parse
     * @throws AssertionError if parsing fails
     */
    protected GerberContext parseGerber(String input) {
        input = input.replaceAll("\\s+", "");
        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
        assertTrue("Gerber input should parse successfully", result.matched);
        return (GerberContext) result.resultValue;
    }
}

