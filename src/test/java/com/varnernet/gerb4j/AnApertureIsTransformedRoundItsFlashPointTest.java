package com.varnernet.gerb4j;

import org.junit.Test;

import java.awt.geom.Rectangle2D;

import static org.junit.Assert.assertEquals;

/**
 * "The apertures are mirrored/rotated/scaled around the flash point according to the transformation parameters and
 * then used as such in flashes, draws and arcs. Mirroring is performed before rotation. As the current aperture does
 * not affect regions, the mirror/rotate/scale parameters do not affect the region either." (the Gerber specification,
 * 4.9.1). The shapes are told by {@link GerberContext#toPolarizedShapes()}.
 */
public class AnApertureIsTransformedRoundItsFlashPointTest {

    private static final double TOLERANCE = 1e-6;

    private static Rectangle2D drawn(final String body) {
        return GerberParser.parseString(String.join("\n", "%FSLAX46Y46*%", "%MOMM*%", body, "M02*", ""))
                .toPolarizedShapes().get(0).shape().getBounds2D();
    }

    private static void assertBounds(final double minX, final double minY, final double maxX, final double maxY,
                                     final Rectangle2D drawn) {
        assertEquals("from x", minX, drawn.getMinX(), TOLERANCE);
        assertEquals("from y", minY, drawn.getMinY(), TOLERANCE);
        assertEquals("to x", maxX, drawn.getMaxX(), TOLERANCE);
        assertEquals("to y", maxY, drawn.getMaxY(), TOLERANCE);
    }

    @Test
    public void aRectangleFlashedRotatedTurnsWhereItIsFlashed() {
        assertBounds(4.5, -1.0, 5.5, 1.0, drawn("%ADD10R,2.000000X1.000000*%\n%LR90*%\nD10*\nX5000000Y0D03*"));
    }

    @Test
    public void aCircleFlashedScaledGrowsWhereItIsFlashed() {
        assertBounds(4.0, -1.0, 6.0, 1.0, drawn("%ADD10C,1.000000*%\n%LS2*%\nD10*\nX5000000Y0D03*"));
    }

    @Test
    public void aFlashIsBoundedByItsApertureAsTransformed() {
        final Rectangle2D bounds = GerberParser.parseString(String.join("\n", "%FSLAX46Y46*%", "%MOMM*%",
                "%ADD10R,2.000000X1.000000*%", "%LR90*%", "%LS2*%", "D10*", "X5000000Y0D03*", "M02*", "")).getBounds();

        assertBounds(4.0, -2.0, 6.0, 2.0, bounds);
    }

    @Test
    public void aTriangleFlashedMirroredPointsTheOtherWayWhereItIsFlashed() {
        // A triangle of diameter 2 with a corner at 0 degrees, pointing +x; mirrored in X it points -x.
        assertBounds(4.0, -Math.sqrt(3) / 2, 5.5, Math.sqrt(3) / 2,
                drawn("%ADD10P,2.000000X3*%\n%LMX*%\nD10*\nX5000000Y0D03*"));
    }

    @Test
    public void aMacroFlashedRotatedTurnsWhereItIsFlashed() {
        assertBounds(4.5, -1.0, 5.5, 1.0, drawn("%AMBAR*21,1,2,1,0,0,0*%\n%ADD20BAR*%\n%LR90*%\nD20*\nX5000000Y0D03*"));
    }

    @Test
    public void aStrokeUnderAScaleKeepsItsPathAndIsDrawnWithTheScaledAperture() {
        final Rectangle2D stroke = drawn("%ADD10C,0.100000*%\n%LS2*%\nD10*\nG01*\nX5000000Y0D02*\nX6000000Y0D01*");

        assertBounds(4.9, -0.1, 6.1, 0.1, stroke);
    }

    @Test
    public void aStrokeUnderARotationKeepsItsPathAndIsDrawnWithTheTurnedAperture() {
        // A rectangle 0.4 wide and 0.1 high, turned to 0.1 wide and 0.4 high, swept from (5, 0) to (6, 0).
        final Rectangle2D stroke = drawn("%ADD10R,0.400000X0.100000*%\n%LR90*%\nD10*\nG01*\nX5000000Y0D02*\n"
                + "X6000000Y0D01*");

        assertBounds(4.95, -0.2, 6.05, 0.2, stroke);
    }

    @Test
    public void aRegionIsNotTransformed() {
        assertBounds(0.0, 0.0, 1.0, 1.0, drawn("%LMX*%\n%LR90*%\n%LS2*%\nG36*\nX0Y0D02*\nG01*\nX1000000Y0D01*\n"
                + "X1000000Y1000000D01*\nX0Y1000000D01*\nX0Y0D01*\nG37*"));
    }
}
