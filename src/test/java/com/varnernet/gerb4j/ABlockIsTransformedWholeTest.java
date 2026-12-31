package com.varnernet.gerb4j;

import com.varnernet.gerb4j.render.GerberOutputTarget;
import org.junit.Test;

import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * A block flashed mirrored, rotated or scaled is transformed whole (the Gerber specification, 4.11.1: "when a block
 * aperture is flashed, it is first transformed according to the graphics state transformation parameters"): where each
 * object it holds lands, and the shape each is drawn with. An object made under a transformation of its own inside the
 * block is transformed by that first and by the block's after it, mirroring before rotation (4.9.1).
 */
public class ABlockIsTransformedWholeTest {

    /** An oval at (1, 0), a rectangle at (0, 1) made under a rotation of its own of 10 degrees, and a stroke. */
    private static final String BLOCK = String.join("\n", "%FSLAX46Y46*%", "%MOMM*%",
            "%ADD10O,2.000000X1.000000*%", "%ADD11R,2.000000X1.000000*%", "%ADD12C,0.100000*%",
            "%ABD20*%",
            "D10*", "X1000000Y0D03*",
            "%LR10*%", "D11*", "X0Y1000000D03*", "%LR0*%",
            "G01*", "D12*", "X0Y0D02*", "X1000000Y0D01*",
            "%AB*%", "");

    /** Notes each flash and stroke with where it is and the transformation it is told. */
    private static final class RecordingTarget implements GerberOutputTarget {
        private ApertureTransform inForce = ApertureTransform.IDENTITY;
        private final List<String> told = new ArrayList<>();

        @Override
        public void setTransformation(final Double rotationDegrees, final Double scaleFactor, final Mirror mirroring) {
            inForce = new ApertureTransform(mirroring, rotationDegrees, scaleFactor);
        }

        @Override
        public void clearTransformation() {
            inForce = ApertureTransform.IDENTITY;
        }

        @Override
        public void drawFlash(final Aperture aperture, final Point2D point, final ApertureTransform transform,
                              final Polarity polarity) {
            told.add("flash " + aperture.getId() + " at " + at(point) + " " + under(transform));
            GerberOutputTarget.super.drawFlash(aperture, point, transform, polarity);
        }

        @Override
        public void drawObround(final Point2D center, final double width, final double height,
                                final double rotationDegrees, final Polarity polarity) {
            told.add("oval at " + at(center) + " " + under(inForce));
        }

        @Override
        public void drawRectangle(final Point2D center, final double width, final double height,
                                  final double rotationDegrees, final Polarity polarity) {
            told.add("rectangle at " + at(center) + " " + under(inForce));
        }

        @Override
        public void drawPath(final Path2D.Double path, final Aperture aperture, final Polarity polarity) {
            final List<String> points = new ArrayList<>();
            final double[] segment = new double[6];
            for (PathIterator each = path.getPathIterator(null); !each.isDone(); each.next()) {
                each.currentSegment(segment);
                points.add(at(new Point2D.Double(segment[0], segment[1])));
            }
            told.add("stroke " + String.join(" to ", points) + " " + under(inForce));
        }

        @Override
        public void drawCircle(final Point2D center, final double diameter, final double rotationDegrees,
                               final Polarity polarity) {
            told.add("circle at " + at(center) + " " + under(inForce));
        }

        @Override
        public void drawPolygon(final Point2D center, final int numVertices, final double diameter,
                                final double rotationDegrees, final Polarity polarity) {
        }

        @Override
        public void drawArc(final Point2D startPoint, final Point2D endPoint, final Point2D centerOffset,
                            final Aperture aperture, final Polarity polarity, final boolean clockwise,
                            final QuadrantMode quadrantMode) {
        }

        @Override
        public void drawRegion(final Path2D.Double region, final Polarity polarity) {
        }

        private static String at(final Point2D point) {
            return rounded(point.getX()) + "," + rounded(point.getY());
        }

        private static String under(final ApertureTransform transform) {
            return "under " + transform.mirroring() + " " + rounded(transform.rotation()) + " "
                    + rounded(transform.scaling());
        }

        private static String rounded(final double value) {
            return String.format("%.4f", Math.round(value * 1e4) / 1e4 + 0.0);
        }
    }

    private static List<String> toldFlashingTheBlockUnder(final String transformation) {
        final RecordingTarget target = new RecordingTarget();
        GerberParser.parseString(BLOCK + transformation + "\nD20*\nX5000000Y5000000D03*\nM02*\n").render(target);
        return target.told;
    }

    @Test
    public void aBlockFlashedRotatedRotatesEachShapeItHolds() {
        assertEquals(List.of(
                        "flash 20 at 5.0000,5.0000 under NONE 30.0000 1.0000",
                        "flash D10 at 5.8660,5.5000 under NONE 30.0000 1.0000",
                        "oval at 5.8660,5.5000 under NONE 30.0000 1.0000",
                        "flash D11 at 4.5000,5.8660 under NONE 40.0000 1.0000",
                        "rectangle at 4.5000,5.8660 under NONE 40.0000 1.0000",
                        "stroke 5.0000,5.0000 to 5.8660,5.5000 under NONE 30.0000 1.0000"),
                toldFlashingTheBlockUnder("%LR30*%"));
    }

    @Test
    public void aBlockFlashedMirroredInXMirrorsEachShapeItHoldsAndTurnsTheirOwnRotationTheOtherWay() {
        assertEquals(List.of(
                        "flash 20 at 5.0000,5.0000 under X 0.0000 1.0000",
                        "flash D10 at 4.0000,5.0000 under X 0.0000 1.0000",
                        "oval at 4.0000,5.0000 under X 0.0000 1.0000",
                        "flash D11 at 5.0000,6.0000 under X -10.0000 1.0000",
                        "rectangle at 5.0000,6.0000 under X -10.0000 1.0000",
                        "stroke 5.0000,5.0000 to 4.0000,5.0000 under X 0.0000 1.0000"),
                toldFlashingTheBlockUnder("%LMX*%"));
    }

    @Test
    public void aBlockFlashedMirroredInYMirrorsEachShapeItHoldsAndTurnsTheirOwnRotationTheOtherWay() {
        assertEquals(List.of(
                        "flash 20 at 5.0000,5.0000 under Y 0.0000 1.0000",
                        "flash D10 at 6.0000,5.0000 under Y 0.0000 1.0000",
                        "oval at 6.0000,5.0000 under Y 0.0000 1.0000",
                        "flash D11 at 5.0000,4.0000 under Y -10.0000 1.0000",
                        "rectangle at 5.0000,4.0000 under Y -10.0000 1.0000",
                        "stroke 5.0000,5.0000 to 6.0000,5.0000 under Y 0.0000 1.0000"),
                toldFlashingTheBlockUnder("%LMY*%"));
    }

    @Test
    public void aBlockFlashedMirroredInBothMirrorsEachShapeItHoldsAndKeepsTheirOwnRotation() {
        assertEquals(List.of(
                        "flash 20 at 5.0000,5.0000 under XY 0.0000 1.0000",
                        "flash D10 at 4.0000,5.0000 under XY 0.0000 1.0000",
                        "oval at 4.0000,5.0000 under XY 0.0000 1.0000",
                        "flash D11 at 5.0000,4.0000 under XY 10.0000 1.0000",
                        "rectangle at 5.0000,4.0000 under XY 10.0000 1.0000",
                        "stroke 5.0000,5.0000 to 4.0000,5.0000 under XY 0.0000 1.0000"),
                toldFlashingTheBlockUnder("%LMXY*%"));
    }

    @Test
    public void aBlockFlashedScaledScalesEachShapeItHolds() {
        assertEquals(List.of(
                        "flash 20 at 5.0000,5.0000 under NONE 0.0000 2.0000",
                        "flash D10 at 7.0000,5.0000 under NONE 0.0000 2.0000",
                        "oval at 7.0000,5.0000 under NONE 0.0000 2.0000",
                        "flash D11 at 5.0000,7.0000 under NONE 10.0000 2.0000",
                        "rectangle at 5.0000,7.0000 under NONE 10.0000 2.0000",
                        "stroke 5.0000,5.0000 to 7.0000,5.0000 under NONE 0.0000 2.0000"),
                toldFlashingTheBlockUnder("%LS2*%"));
    }

    @Test
    public void aBlockFlashedMirroredRotatedAndScaledIsMirroredFirst() {
        assertEquals(List.of(
                        "flash 20 at 5.0000,5.0000 under X 30.0000 2.0000",
                        "flash D10 at 3.2679,4.0000 under X 30.0000 2.0000",
                        "oval at 3.2679,4.0000 under X 30.0000 2.0000",
                        "flash D11 at 4.0000,6.7321 under X 20.0000 2.0000",
                        "rectangle at 4.0000,6.7321 under X 20.0000 2.0000",
                        "stroke 5.0000,5.0000 to 3.2679,4.0000 under X 30.0000 2.0000"),
                toldFlashingTheBlockUnder("%LMX*%\n%LR30*%\n%LS2*%"));
    }

    @Test
    public void aBlockFlashedRotatedInsideABlockFlashedMirroredIsTransformedByBoth() {
        final RecordingTarget target = new RecordingTarget();

        GerberParser.parseString(String.join("\n", "%FSLAX46Y46*%", "%MOMM*%", "%ADD10O,2.000000X1.000000*%",
                "%ABD22*%", "D10*", "X1000000Y0D03*", "%AB*%",
                "%ABD21*%", "%LR10*%", "D22*", "X2000000Y0D03*", "%AB*%",
                "%LMX*%", "%LR0*%", "D21*", "X5000000Y5000000D03*", "M02*", "")).render(target);

        assertEquals(List.of(
                        "flash 21 at 5.0000,5.0000 under X 0.0000 1.0000",
                        "flash 22 at 3.0000,5.0000 under X -10.0000 1.0000",
                        "flash D10 at 2.0152,5.1736 under X -10.0000 1.0000",
                        "oval at 2.0152,5.1736 under X -10.0000 1.0000"),
                target.told);
    }

    @Test
    public void aBlockFlashedRotatedInsideABlockFlashedMirroredIsBoundedWhereItIsDrawn() {
        final Rectangle2D bounds = GerberParser.parseString(String.join("\n", "%FSLAX46Y46*%", "%MOMM*%",
                "%ADD10C,1.000000*%",
                "%ABD32*%", "D10*", "X0Y1000000D03*", "%AB*%",
                "%ABD31*%", "%LR90*%", "D32*", "X2000000Y0D03*", "%AB*%",
                "%LMX*%", "%LR0*%", "D31*", "X5000000Y5000000D03*", "M02*", "")).getBounds();

        // The circle at (0, 1) turned to (-1, 0) and flashed at (2, 0) is at (1, 0) in D31, mirrored to (-1, 0)
        assertEquals(3.5, bounds.getMinX(), 1e-9);
        assertEquals(4.5, bounds.getMinY(), 1e-9);
        assertEquals(4.5, bounds.getMaxX(), 1e-9);
        assertEquals(5.5, bounds.getMaxY(), 1e-9);
    }

    @Test
    public void aRectangleInABlockFlashedRotatedIsTurnedWhereItLands() {
        final Rectangle2D drawn = GerberParser.parseString(String.join("\n", "%FSLAX46Y46*%", "%MOMM*%",
                        "%ADD11R,2.000000X1.000000*%", "%ABD20*%", "D11*", "X1000000Y0D03*", "%AB*%",
                        "%LR90*%", "D20*", "X5000000Y0D03*", "M02*", ""))
                .toPolarizedShapes().get(0).shape().getBounds2D();

        assertEquals(5.0, drawn.getCenterX(), 1e-9);
        assertEquals(1.0, drawn.getCenterY(), 1e-9);
        assertEquals(1.0, drawn.getWidth(), 1e-9);
        assertEquals(2.0, drawn.getHeight(), 1e-9);
    }
}
