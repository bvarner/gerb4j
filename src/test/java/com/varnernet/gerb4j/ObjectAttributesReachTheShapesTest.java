package com.varnernet.gerb4j;

import com.varnernet.gerb4j.render.PolarizedShape;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * Every shape a context draws carries the object attributes (%TO) that were in force when the object
 * that drew it was recorded, so a reader can tell which net, or which named part, each shape is.
 */
public class ObjectAttributesReachTheShapesTest {

    @Test
    public void eachShapeCarriesTheAttributesOfTheObjectThatDrewIt() {
        final GerberContext context = GerberParser.parseString(String.join("\n",
                "%FSLAX46Y46*%", "%MOMM*%",
                "%ADD10C,1.000000*%", "%ADD11C,0.100000*%",
                "%LPD*%",
                "%TO.N,GND*%",
                "G36*", "X0Y0D02*", "G01*", "X10000000Y0D01*", "X10000000Y10000000D01*",
                "X0Y10000000D01*", "X0Y0D01*", "G37*",
                "%TD*%",
                "%TOCoupon,MARK*%",
                "D11*", "X1000000Y1000000D02*", "X2000000Y1000000D01*", "X2000000Y2000000D01*",
                "%TD*%",
                "%TO.N,RING*%",
                "G75*", "D11*", "X7000000Y5000000D02*", "G03*", "X7000000Y5000000I-2000000J0D01*", "G01*",
                "%TD*%",
                "%TO.N,PAD*%",
                "D10*", "X5000000Y5000000D03*",
                "%TD*%",
                "D10*", "X9000000Y9000000D03*",
                "M02*", ""));

        final List<PolarizedShape> shapes = context.toPolarizedShapes();

        assertEquals(5, shapes.size());
        assertEquals(Map.of(".N", List.of("GND")), shapes.get(0).objectAttributes());
        assertEquals(Map.of("Coupon", List.of("MARK")), shapes.get(1).objectAttributes());
        assertEquals(Map.of(".N", List.of("RING")), shapes.get(2).objectAttributes());
        assertEquals(Map.of(".N", List.of("PAD")), shapes.get(3).objectAttributes());
        assertEquals(Map.of(), shapes.get(4).objectAttributes());
    }

    @Test
    public void twoTracksOfOneApertureInTwoNetsAreTwoShapes() {
        final GerberContext context = GerberParser.parseString(String.join("\n",
                "%FSLAX46Y46*%", "%MOMM*%", "%ADD11C,0.100000*%", "G01*", "D11*",
                "%TO.N,A*%", "X0Y0D02*", "X1000000Y0D01*",
                "%TO.N,B*%", "X2000000Y0D01*",
                "M02*", ""));

        final List<PolarizedShape> shapes = context.toPolarizedShapes();

        assertEquals(2, shapes.size());
        assertEquals(Map.of(".N", List.of("A")), shapes.get(0).objectAttributes());
        assertEquals(Map.of(".N", List.of("B")), shapes.get(1).objectAttributes());
    }

    @Test
    public void whatIsDrawnAfterABlockIsFlashedCarriesItsOwnAttributes() {
        final GerberContext context = GerberParser.parseString(String.join("\n",
                "%FSLAX46Y46*%", "%MOMM*%", "%ADD10C,1.000000*%",
                "%ABD20*%", "%TO.N,INNER*%", "D10*", "X0Y0D03*", "%TD*%", "%AB*%",
                "%TO.N,OUTER*%",
                "D10*", "X5000000Y0D03*",
                "D20*", "X10000000Y0D03*",
                "D10*", "X15000000Y0D03*",
                "M02*", ""));

        final List<PolarizedShape> shapes = context.toPolarizedShapes();

        assertEquals(3, shapes.size());
        assertEquals(Map.of(".N", List.of("OUTER")), shapes.get(0).objectAttributes());
        assertEquals("what the block holds", Map.of(".N", List.of("INNER")), shapes.get(1).objectAttributes());
        assertEquals("the flash after the block", Map.of(".N", List.of("OUTER")), shapes.get(2).objectAttributes());
    }

    @Test
    public void everyRepeatOfABlockCarriesTheAttributesOfWhatWasRepeated() {
        final GerberContext context = GerberParser.parseString(String.join("\n",
                "%FSLAX46Y46*%", "%MOMM*%", "%ADD10C,1.000000*%", "%LPD*%",
                "%SRX2Y1I5.0J0*%",
                "%TO.N,PAD*%", "D10*", "X0Y0D03*",
                "%TO.N,POUR*%",
                "G36*", "X0Y2000000D02*", "G01*", "X1000000Y2000000D01*", "X1000000Y3000000D01*",
                "X0Y2000000D01*", "G37*",
                "%TD*%",
                "%SR*%",
                "M02*", ""));

        final List<PolarizedShape> shapes = context.toPolarizedShapes();

        assertEquals(4, shapes.size());
        for (final String net : List.of("PAD", "POUR")) {
            assertEquals(net + " is drawn once for each repeat", 2, shapes.stream()
                    .filter(shape -> shape.objectAttributes().equals(Map.of(".N", List.of(net)))).count());
        }
    }
}
