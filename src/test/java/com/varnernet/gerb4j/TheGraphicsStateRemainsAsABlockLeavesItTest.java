package com.varnernet.gerb4j;

import com.varnernet.gerb4j.render.DrawingOperation;
import com.varnernet.gerb4j.render.GerberOperation;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * What a block definition sets is in force after it (the Gerber specification, 4.11.2: "After an AB statement the
 * graphics state remains as it is at the end of the AB definition, except for the current point, which is undefined.
 * (Gerber has no stack of graphics states.)"): what is drawn after a block is drawn with the polarity, mirroring,
 * rotation, scaling and aperture in force where the block ends.
 */
public class TheGraphicsStateRemainsAsABlockLeavesItTest {

    /**
     * D10 chosen and the current point at (5, 5); then block D20, which flashes D10 at (1, 2) and ends with what it is
     * given; then what is given after it.
     */
    private static GerberContext parsed(final String endOfTheBlock, final String afterTheBlock) {
        return GerberParser.parseString(String.join("\n", "%FSLAX46Y46*%", "%MOMM*%",
                "%ADD10C,1.000000*%", "%ADD11R,2.000000X1.000000*%",
                "D10*", "X5000000Y5000000D02*",
                "%ABD20*%", "D10*", "X1000000Y2000000D03*", endOfTheBlock, "%AB*%",
                afterTheBlock, "M02*", ""));
    }

    private static DrawingOperation flashedAfterABlockEndingWith(final String endOfTheBlock) {
        final List<GerberOperation> drawn = parsed(endOfTheBlock, "X3000000Y3000000D03*").getTopLevelOperations();
        return (DrawingOperation) drawn.get(drawn.size() - 1);
    }

    @Test
    public void aPolaritySetInsideABlockIsInForceAfterIt() {
        assertEquals(Polarity.CLEAR, flashedAfterABlockEndingWith("%LPC*%").getPolarity());
    }

    @Test
    public void aMirroringSetInsideABlockIsInForceAfterIt() {
        assertEquals(Mirror.XY, flashedAfterABlockEndingWith("%LMXY*%").getMirroring());
    }

    @Test
    public void aRotationSetInsideABlockIsInForceAfterIt() {
        assertEquals(30.0, flashedAfterABlockEndingWith("%LR30*%").getRotation(), 0.0);
    }

    @Test
    public void aScalingSetInsideABlockIsInForceAfterIt() {
        assertEquals(2.0, flashedAfterABlockEndingWith("%LS2*%").getScaling(), 0.0);
    }

    @Test
    public void anApertureChosenInsideABlockIsTheOneFlashedAfterIt() {
        assertEquals("11", flashedAfterABlockEndingWith("D11*").getApertureId());
    }

    @Test
    public void theCurrentPointIsUndefinedAfterABlock() {
        assertNull(parsed("", "").getCurrentPoint());
    }
}
