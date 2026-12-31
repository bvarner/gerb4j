package com.varnernet.gerb4j;

import com.varnernet.gerb4j.render.GerberOutputTarget;
import com.varnernet.gerb4j.render.PolarizedShape;
import org.junit.Test;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A stroke is drawn under the transformation (LS, LR, LM) that was in force when it was drawn, even
 * when a different one is set before the next object, which flushes it.
 */
public class ATransformationChangesAfterTheStrokeTest {

    private static final double TOLERANCE = 1e-9;

    /** Records each drawPath and drawCircle with the transformation in force when it arrives. */
    private static final class RecordingTarget implements GerberOutputTarget {
        private Double rotationDegrees = 0.0;
        private Double scaleFactor = 1.0;
        private final List<String> arrivals = new ArrayList<>();

        @Override
        public void setTransformation(final Double newRotationDegrees, final Double newScaleFactor,
                                      final Mirror mirroring) {
            rotationDegrees = newRotationDegrees;
            scaleFactor = newScaleFactor;
        }

        @Override
        public void clearTransformation() {
            rotationDegrees = 0.0;
            scaleFactor = 1.0;
        }

        @Override
        public void drawPath(final Path2D.Double path, final Aperture aperture, final Polarity polarity) {
            arrivals.add("path under scale " + scaleFactor + " rotation " + rotationDegrees);
        }

        @Override
        public void drawCircle(final Point2D center, final double diameter, final double rotation,
                               final Polarity polarity) {
            arrivals.add("circle under scale " + scaleFactor + " rotation " + rotationDegrees);
        }

        @Override
        public void drawRectangle(final Point2D center, final double width, final double height,
                                  final double rotation, final Polarity polarity) {
        }

        @Override
        public void drawObround(final Point2D center, final double width, final double height,
                                final double rotation, final Polarity polarity) {
        }

        @Override
        public void drawPolygon(final Point2D center, final int numVertices, final double diameter,
                                final double rotation, final Polarity polarity) {
        }

        @Override
        public void drawArc(final Point2D startPoint, final Point2D endPoint, final Point2D centerOffset,
                            final Aperture aperture, final Polarity polarity, final boolean clockwise,
                            final QuadrantMode quadrantMode) {
        }

        @Override
        public void drawRegion(final Path2D.Double region, final Polarity polarity) {
        }
    }

    private static GerberContext strokeThenFlash(final String transformation) {
        return GerberParser.parseString(String.join("\n",
                "%FSLAX46Y46*%", "%MOMM*%", "%ADD10C,1.000000*%", "%ADD11C,0.100000*%", "G01*", "D11*",
                "X0Y0D02*", "X10000000Y0D01*",
                transformation,
                "D10*", "X5000000Y5000000D03*",
                "M02*", ""));
    }

    @Test
    public void aStrokeArrivesUnderItsOwnScaleAndTheFlashUnderTheNewOne() {
        final RecordingTarget target = new RecordingTarget();

        strokeThenFlash("%LS2*%").render(target);

        assertEquals(List.of("path under scale 1.0 rotation 0.0", "circle under scale 2.0 rotation 0.0"),
                target.arrivals);
    }

    @Test
    public void aStrokeArrivesUnderItsOwnRotationAndTheFlashUnderTheNewOne() {
        final RecordingTarget target = new RecordingTarget();

        strokeThenFlash("%LR90*%").render(target);

        assertEquals(List.of("path under scale 1.0 rotation 0.0", "circle under scale 1.0 rotation 90.0"),
                target.arrivals);
    }

    @Test
    public void aStrokeKeepsItsOwnSizeInTheShapes() {
        final List<PolarizedShape> shapes = strokeThenFlash("%LS2*%").toPolarizedShapes();

        final Rectangle2D stroke = shapes.get(0).shape().getBounds2D();
        assertEquals(10.1, stroke.getWidth(), TOLERANCE + 1e-6);
        assertEquals(0.1, stroke.getHeight(), TOLERANCE + 1e-6);
    }

    @Test
    public void aStrokeKeepsItsOwnSizeInTheArea() {
        final java.awt.geom.Area area = strokeThenFlash("%LS2*%").toArea();

        assertTrue(area.contains(9.9, 0.0));
        assertFalse(area.contains(15.0, 0.0));
    }
}
