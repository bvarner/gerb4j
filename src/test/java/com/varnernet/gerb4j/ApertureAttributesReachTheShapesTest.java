package com.varnernet.gerb4j;

import com.varnernet.gerb4j.render.PolarizedShape;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * Every shape a context draws carries the aperture attributes (%TA) of what drew it: those attached to
 * its aperture when the aperture was defined, or for a region those in force when the region began. So
 * a reader can tell copper that conducts from copper its Gerber calls a NonConductor, such as lettering.
 */
public class ApertureAttributesReachTheShapesTest {

    private static final Map<String, List<String>> CONDUCTOR = Map.of(".AperFunction", List.of("Conductor"));
    private static final Map<String, List<String>> NON_CONDUCTOR = Map.of(".AperFunction", List.of("NonConductor"));
    private static final Map<String, List<String>> SMD_PAD = Map.of(".AperFunction", List.of("SMDPad", "CuDef"));

    @Test
    public void aFlashCarriesTheAttributesOfItsAperture() {
        final List<PolarizedShape> shapes = GerberParser.parseString(String.join("\n",
                "%FSLAX46Y46*%", "%MOMM*%",
                "%TA.AperFunction,SMDPad,CuDef*%", "%ADD10R,1.000000X0.500000*%", "%TD*%",
                "D10*", "X5000000Y5000000D03*",
                "M02*", "")).toPolarizedShapes();

        assertEquals(1, shapes.size());
        assertEquals(SMD_PAD, shapes.get(0).apertureAttributes());
    }

    @Test
    public void aDrawAndAnArcCarryTheAttributesOfTheirAperture() {
        final List<PolarizedShape> shapes = GerberParser.parseString(String.join("\n",
                "%FSLAX46Y46*%", "%MOMM*%",
                "%TA.AperFunction,Conductor*%", "%ADD11C,0.250000*%", "%TD*%",
                "G01*", "D11*", "X0Y0D02*", "X10000000Y0D01*",
                "G75*", "X14000000Y0D02*", "G03*", "X14000000Y0I-2000000J0D01*", "G01*",
                "M02*", "")).toPolarizedShapes();

        assertEquals(2, shapes.size());
        assertEquals("the draw", CONDUCTOR, shapes.get(0).apertureAttributes());
        assertEquals("the arc", CONDUCTOR, shapes.get(1).apertureAttributes());
    }

    @Test
    public void aRegionCarriesTheAttributesInForceWhenItBegan() {
        final List<PolarizedShape> shapes = GerberParser.parseString(String.join("\n",
                "%FSLAX46Y46*%", "%MOMM*%",
                "%TA.AperFunction,SMDPad,CuDef*%",
                "G36*", "X0Y0D02*", "G01*", "X1000000Y0D01*", "X1000000Y1000000D01*", "X0Y0D01*", "G37*",
                "%TD.AperFunction*%",
                "G36*", "X2000000Y0D02*", "G01*", "X3000000Y0D01*", "X3000000Y1000000D01*", "X2000000Y0D01*", "G37*",
                "M02*", "")).toPolarizedShapes();

        assertEquals(2, shapes.size());
        assertEquals(SMD_PAD, shapes.get(0).apertureAttributes());
        assertEquals("a region begun with none in force carries none", Map.of(), shapes.get(1).apertureAttributes());
    }

    @Test
    public void everyRepeatOfARegionCarriesItsAttributes() {
        final List<PolarizedShape> shapes = GerberParser.parseString(String.join("\n",
                "%FSLAX46Y46*%", "%MOMM*%",
                "%SRX2Y1I5.0J0*%",
                "%TA.AperFunction,Conductor*%",
                "G36*", "X0Y0D02*", "G01*", "X1000000Y0D01*", "X1000000Y1000000D01*", "X0Y0D01*", "G37*",
                "%TD*%",
                "%SR*%",
                "M02*", "")).toPolarizedShapes();

        assertEquals(2, shapes.size());
        assertEquals(CONDUCTOR, shapes.get(0).apertureAttributes());
        assertEquals(CONDUCTOR, shapes.get(1).apertureAttributes());
    }

    @Test
    public void aShapeDrawnWithAnApertureDefinedBeforeAnyAttributeCarriesNone() {
        final List<PolarizedShape> shapes = GerberParser.parseString(String.join("\n",
                "%FSLAX46Y46*%", "%MOMM*%",
                "%ADD10C,1.000000*%",
                "%TA.AperFunction,Conductor*%",
                "D10*", "X0Y0D03*", "G01*", "X0Y0D02*", "X1000000Y0D01*",
                "M02*", "")).toPolarizedShapes();

        assertEquals(2, shapes.size());
        assertEquals("the flash", Map.of(), shapes.get(0).apertureAttributes());
        assertEquals("the draw", Map.of(), shapes.get(1).apertureAttributes());
    }

    /** KiCad draws copper text with an aperture it calls a NonConductor, and tracks with one it calls a Conductor. */
    @Test
    public void copperLetteringIsToldFromATrack() {
        final List<PolarizedShape> shapes = GerberParser.parseString(String.join("\n",
                "%TF.FileFunction,Copper,L1,Top*%",
                "%FSLAX46Y46*%", "%MOMM*%", "%LPD*%", "G01*",
                "%TA.AperFunction,Conductor*%", "%ADD11C,0.250000*%", "%TD*%",
                "%TA.AperFunction,NonConductor*%", "%ADD12C,0.150000*%", "%TD*%",
                "D11*", "%TO.N,GND*%", "X0Y0D02*", "X10000000Y0D01*", "%TD*%",
                "D12*", "X1000000Y2000000D02*", "X1500000Y3000000D01*", "X2000000Y2000000D01*",
                "M02*", "")).toPolarizedShapes();

        assertEquals(2, shapes.size());
        assertEquals("the track", CONDUCTOR, shapes.get(0).apertureAttributes());
        assertEquals("the lettering", NON_CONDUCTOR, shapes.get(1).apertureAttributes());
    }
}
