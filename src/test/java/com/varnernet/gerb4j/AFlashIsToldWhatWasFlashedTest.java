package com.varnernet.gerb4j;

import com.varnernet.gerb4j.render.GerberOutputTarget;
import org.junit.Test;

import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

/**
 * A target is told each flash with the aperture that was flashed, not only the shapes it draws, so a
 * circle with a hole flashed dark is not mistaken for a dark circle followed by a clear one.
 */
public class AFlashIsToldWhatWasFlashedTest {

    private static final String HEADER = String.join("\n", "%FSLAX46Y46*%", "%MOMM*%",
            "%ADD10C,1.000000X0.400000*%", "%ADD11R,2.000000X1.000000*%",
            "%ADD12O,2.000000X1.000000*%", "%ADD13P,2.000000X5*%", "");

    /** Notes every call it is told, in order; draws nothing. */
    private static class RecordingTarget implements GerberOutputTarget {
        final List<String> calls = new ArrayList<>();

        @Override
        public void drawCircle(final Point2D center, final double diameter, final double rotationDegrees,
                final Polarity polarity) {
            calls.add("circle " + diameter + " " + polarity);
        }

        @Override
        public void drawRectangle(final Point2D center, final double width, final double height,
                final double rotationDegrees, final Polarity polarity) {
            calls.add("rectangle " + polarity);
        }

        @Override
        public void drawObround(final Point2D center, final double width, final double height,
                final double rotationDegrees, final Polarity polarity) {
            calls.add("obround " + polarity);
        }

        @Override
        public void drawPolygon(final Point2D center, final int numVertices, final double diameter,
                final double rotationDegrees, final Polarity polarity) {
            calls.add("polygon " + polarity);
        }

        @Override
        public void drawPath(final Path2D.Double path, final Aperture aperture, final Polarity polarity) {
            calls.add("path");
        }

        @Override
        public void drawArc(final Point2D startPoint, final Point2D endPoint, final Point2D centerOffset,
                final Aperture aperture, final Polarity polarity, final boolean clockwise,
                final QuadrantMode quadrantMode) {
            calls.add("arc");
        }

        @Override
        public void drawRegion(final Path2D.Double region, final Polarity polarity) {
            calls.add("region");
        }

        @Override
        public void setTransformation(final Double rotationDegrees, final Double scaleFactor,
                final com.varnernet.gerb4j.Mirror mirroring) {
        }

        @Override
        public void clearTransformation() {
        }
    }

    /** Also notes each flash, then draws it as before. */
    private static final class FlashRecordingTarget extends RecordingTarget {
        final List<Aperture> apertures = new ArrayList<>();
        final List<Polarity> polarities = new ArrayList<>();

        @Override
        public void drawFlash(final Aperture aperture, final Point2D point, final ApertureTransform transform,
                final Polarity polarity) {
            apertures.add(aperture);
            polarities.add(polarity);
            calls.add("flash " + point.getX() + " " + point.getY());
            super.drawFlash(aperture, point, transform, polarity);
        }
    }

    private static GerberContext holeFlashedDarkThenClear() {
        return GerberParser.parseString(HEADER + String.join("\n",
                "%LPD*%", "D10*", "X1000000Y1000000D03*",
                "%LPC*%", "X5000000Y1000000D03*", "M02*", ""));
    }

    @Test
    public void aCircleWithAHoleFlashedDarkAndClearIsToldAsOneFlashEach() {
        final GerberContext context = holeFlashedDarkThenClear();
        final FlashRecordingTarget target = new FlashRecordingTarget();

        context.render(target);

        assertEquals(2, target.apertures.size());
        assertSame(context.getAperture("10"), target.apertures.get(0));
        assertSame(context.getAperture("10"), target.apertures.get(1));
        assertEquals(List.of(Polarity.DARK, Polarity.CLEAR), target.polarities);
    }

    @Test
    public void aTargetThatDoesNotOverrideItIsToldWhatItWasToldBefore() {
        final RecordingTarget plain = new RecordingTarget();
        final FlashRecordingTarget told = new FlashRecordingTarget();

        holeFlashedDarkThenClear().render(plain);
        holeFlashedDarkThenClear().render(told);

        assertEquals(List.of(
                "circle 1.0 DARK", "circle 0.4 CLEAR",
                "circle 1.0 CLEAR", "circle 0.4 DARK"), plain.calls);
        final List<String> withoutTheFlashes = new ArrayList<>(told.calls);
        withoutTheFlashes.removeIf(call -> call.startsWith("flash"));
        assertEquals(plain.calls, withoutTheFlashes);
    }

    @Test
    public void everyApertureKindDrawsAsItDid() {
        final GerberContext context = GerberParser.parseString(HEADER + String.join("\n",
                "%LPD*%",
                "D10*", "X0Y0D03*", "D11*", "X5000000Y0D03*", "D12*", "X10000000Y0D03*",
                "D13*", "X15000000Y0D03*", "M02*", ""));

        final Area area = context.toArea();

        assertTrue(area.contains(0.4, 0.0));
        assertFalse(area.contains(0.0, 0.0));
        assertTrue(area.contains(5.0, 0.0));
        assertTrue(area.contains(10.0, 0.0));
        assertTrue(area.contains(15.0, 0.0));
        assertEquals(-0.5, area.getBounds2D().getMinX(), 1e-9);
    }
}
