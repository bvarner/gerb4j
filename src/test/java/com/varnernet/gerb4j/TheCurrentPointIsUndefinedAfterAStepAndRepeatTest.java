package com.varnernet.gerb4j;

import org.junit.Test;

import static org.junit.Assert.assertNull;

/**
 * The current point is undefined after an SR statement (the Gerber specification, 4.12: "The current point is
 * undefined after an SR statement."), neither where it was before the statement nor where the last operation in it
 * left it.
 */
public class TheCurrentPointIsUndefinedAfterAStepAndRepeatTest {

    @Test
    public void theCurrentPointIsUndefinedAfterAStepAndRepeat() {
        final GerberContext parsed = GerberParser.parseString(String.join("\n", "%FSLAX46Y46*%", "%MOMM*%",
                "%ADD10C,1.000000*%", "D10*", "X5000000Y5000000D02*",
                "%SRX2Y1I3.0J0*%", "X1000000Y2000000D03*", "%SR*%",
                "M02*", ""));

        assertNull(parsed.getCurrentPoint());
    }
}
