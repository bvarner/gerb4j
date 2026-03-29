package com.varnernet.gerb4j.macro;

import com.varnernet.gerb4j.Aperture;
import com.varnernet.gerb4j.Mirror;
import com.varnernet.gerb4j.Polarity;
import com.varnernet.gerb4j.QuadrantMode;
import com.varnernet.gerb4j.render.GerberOutputTarget;
import org.junit.Test;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for individual {@link MacroPrimitive} implementations.
 *
 * <p>Covers: {@code getBounds()}, {@code render()} call delegation, and exposure /
 * polarity-inversion for each concrete type.
 */
public class MacroPrimitiveImplTest {

    private static final double TOL = 1e-6;
    private static final Point2D ORIGIN = new Point2D.Double(0, 0);
    private static final Point2D OFFSET = new Point2D.Double(10, 20);

    // ═══════════════════════════════════════════════════════════════════════════
    // Recording target — captures render calls for verification
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Simple recording target that captures the type and polarity of each call.
     */
    static class RecordingTarget implements GerberOutputTarget {
        final List<String> calls = new ArrayList<>();
        final List<Polarity> polarities = new ArrayList<>();

        @Override
        public void drawCircle(Point2D c, double d, double r, Polarity p) {
            calls.add("circle");
            polarities.add(p);
        }

        @Override
        public void drawRectangle(Point2D c, double w, double h, double r, Polarity p) {
            calls.add("rectangle");
            polarities.add(p);
        }

        @Override
        public void drawObround(Point2D c, double w, double h, double r, Polarity p) {
            calls.add("obround");
            polarities.add(p);
        }

        @Override
        public void drawPolygon(Point2D c, int n, double d, double r, Polarity p) {
            calls.add("polygon");
            polarities.add(p);
        }

        @Override
        public void drawPath(Path2D.Double path, Aperture a, Polarity p) {
            calls.add("path");
            polarities.add(p);
        }

        @Override
        public void drawArc(
                Point2D s, Point2D e, Point2D c, Aperture a, Polarity p, boolean cw, QuadrantMode q) {
            calls.add("arc");
            polarities.add(p);
        }

        @Override
        public void drawRegion(Path2D.Double region, Polarity p) {
            calls.add("region");
            polarities.add(p);
        }

        @Override
        public void setTransformation(Double r, Double s, Mirror m) {
        }

        @Override
        public void clearTransformation() {
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Type 1: Circle
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    public void circle_getBounds_centeredAtOrigin() {
        CircleMacroPrimitive c = new CircleMacroPrimitive(true, 2.0, 0, 0, 0);
        Rectangle2D b = c.getBounds();
        assertEquals(-1.0, b.getMinX(), TOL);
        assertEquals(-1.0, b.getMinY(), TOL);
        assertEquals(2.0, b.getWidth(), TOL);
        assertEquals(2.0, b.getHeight(), TOL);
    }

    @Test
    public void circle_getBounds_offCenter() {
        CircleMacroPrimitive c = new CircleMacroPrimitive(true, 1.0, 3, 4, 0);
        Rectangle2D b = c.getBounds();
        assertEquals(2.5, b.getMinX(), TOL);
        assertEquals(3.5, b.getMinY(), TOL);
    }

    @Test
    public void circle_getBounds_withRotation() {
        // Circle at (1,0), rotated 90° → center moves to (0,1)
        CircleMacroPrimitive c = new CircleMacroPrimitive(true, 0.5, 1, 0, 90);
        Rectangle2D b = c.getBounds();
        assertEquals(-0.25, b.getMinX(), TOL);
        assertEquals(0.75, b.getMinY(), TOL);
    }

    @Test
    public void circle_render_callsDrawCircle() {
        CircleMacroPrimitive c = new CircleMacroPrimitive(true, 1.0, 0, 0, 0);
        RecordingTarget t = new RecordingTarget();
        c.render(ORIGIN, t, Polarity.DARK);
        assertEquals(List.of("circle"), t.calls);
        assertEquals(List.of(Polarity.DARK), t.polarities);
    }

    @Test
    public void circle_render_atFlashOffset() {
        CircleMacroPrimitive c = new CircleMacroPrimitive(true, 1.0, 2, 3, 0);
        // Capture the center passed to drawCircle
        final Point2D[] captured = new Point2D[1];
        RecordingTarget t =
                new RecordingTarget() {
                    @Override
                    public void drawCircle(Point2D center, double d, double r, Polarity p) {
                        super.drawCircle(center, d, r, p);
                        captured[0] = center;
                    }
                };
        c.render(OFFSET, t, Polarity.DARK);
        assertEquals(12.0, captured[0].getX(), TOL); // 10 + 2
        assertEquals(23.0, captured[0].getY(), TOL); // 20 + 3
    }

    @Test
    public void circle_exposure0_invertsDarkToClear() {
        CircleMacroPrimitive c = new CircleMacroPrimitive(false, 1.0, 0, 0, 0);
        RecordingTarget t = new RecordingTarget();
        c.render(ORIGIN, t, Polarity.DARK);
        assertEquals(Polarity.CLEAR, t.polarities.get(0));
    }

    @Test
    public void circle_exposure0_invertsClearToDark() {
        CircleMacroPrimitive c = new CircleMacroPrimitive(false, 1.0, 0, 0, 0);
        RecordingTarget t = new RecordingTarget();
        c.render(ORIGIN, t, Polarity.CLEAR);
        assertEquals(Polarity.DARK, t.polarities.get(0));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Type 20: Vector Line
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    public void vectorLine_getBounds_horizontal() {
        VectorLineMacroPrimitive v = new VectorLineMacroPrimitive(true, 0.4, 0, 0, 2, 0, 0);
        Rectangle2D b = v.getBounds();
        assertEquals(-0.2, b.getMinY(), TOL);
        assertEquals(0.4, b.getHeight(), TOL);
        assertEquals(0.0, b.getMinX(), 0.21); // ~-0.2
        assertEquals(2.0, b.getWidth(), 0.5); // ~2.4
    }

    @Test
    public void vectorLine_render_callsDrawRegion() {
        VectorLineMacroPrimitive v = new VectorLineMacroPrimitive(true, 0.2, 0, 0, 1, 0, 0);
        RecordingTarget t = new RecordingTarget();
        v.render(ORIGIN, t, Polarity.DARK);
        assertEquals(List.of("region"), t.calls);
        assertEquals(Polarity.DARK, t.polarities.get(0));
    }

    @Test
    public void vectorLine_exposure0_invertsDarkToClear() {
        VectorLineMacroPrimitive v = new VectorLineMacroPrimitive(false, 0.2, 0, 0, 1, 0, 0);
        RecordingTarget t = new RecordingTarget();
        v.render(ORIGIN, t, Polarity.DARK);
        assertEquals(Polarity.CLEAR, t.polarities.get(0));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Type 21: Center Line
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    public void centerLine_getBounds_noRotation() {
        CenterLineMacroPrimitive cl = new CenterLineMacroPrimitive(true, 2.0, 1.0, 0, 0, 0);
        Rectangle2D b = cl.getBounds();
        assertEquals(-1.0, b.getMinX(), TOL);
        assertEquals(-0.5, b.getMinY(), TOL);
        assertEquals(2.0, b.getWidth(), TOL);
        assertEquals(1.0, b.getHeight(), TOL);
    }

    @Test
    public void centerLine_getBounds_rotated90() {
        // 2×1 rectangle rotated 90° → width/height swap
        CenterLineMacroPrimitive cl = new CenterLineMacroPrimitive(true, 2.0, 1.0, 0, 0, 90);
        Rectangle2D b = cl.getBounds();
        assertEquals(1.0, b.getWidth(), TOL);
        assertEquals(2.0, b.getHeight(), TOL);
    }

    @Test
    public void centerLine_render_callsDrawRegion() {
        CenterLineMacroPrimitive cl = new CenterLineMacroPrimitive(true, 1, 1, 0, 0, 0);
        RecordingTarget t = new RecordingTarget();
        cl.render(ORIGIN, t, Polarity.DARK);
        assertEquals(List.of("region"), t.calls);
    }

    @Test
    public void centerLine_exposure0_invertsDarkToClear() {
        CenterLineMacroPrimitive cl = new CenterLineMacroPrimitive(false, 1, 1, 0, 0, 0);
        RecordingTarget t = new RecordingTarget();
        cl.render(ORIGIN, t, Polarity.DARK);
        assertEquals(Polarity.CLEAR, t.polarities.get(0));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Type 4: Outline
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    public void outline_getBounds_unitSquare() {
        // Four corners of a unit square
        double[] xs = {0, 1, 1, 0, 0};
        double[] ys = {0, 0, 1, 1, 0};
        OutlineMacroPrimitive o = new OutlineMacroPrimitive(true, xs, ys, 0);
        Rectangle2D b = o.getBounds();
        assertEquals(0.0, b.getMinX(), TOL);
        assertEquals(0.0, b.getMinY(), TOL);
        assertEquals(1.0, b.getWidth(), TOL);
        assertEquals(1.0, b.getHeight(), TOL);
    }

    @Test
    public void outline_getBounds_rotated45() {
        // Unit square rotated 45° — bounds should expand
        double[] xs = {0, 1, 1, 0, 0};
        double[] ys = {0, 0, 1, 1, 0};
        OutlineMacroPrimitive o = new OutlineMacroPrimitive(true, xs, ys, 45);
        Rectangle2D b = o.getBounds();
        // Rotated square is a diamond; bounding box is larger than 1×1
        assertTrue(b.getWidth() > 1.0);
        assertTrue(b.getHeight() > 1.0);
    }

    @Test
    public void outline_render_callsDrawRegion() {
        double[] xs = {0, 1, 1, 0, 0};
        double[] ys = {0, 0, 1, 1, 0};
        OutlineMacroPrimitive o = new OutlineMacroPrimitive(true, xs, ys, 0);
        RecordingTarget t = new RecordingTarget();
        o.render(ORIGIN, t, Polarity.DARK);
        assertEquals(List.of("region"), t.calls);
    }

    @Test
    public void outline_exposure0_invertsDarkToClear() {
        double[] xs = {0, 1, 1, 0, 0};
        double[] ys = {0, 0, 1, 1, 0};
        OutlineMacroPrimitive o = new OutlineMacroPrimitive(false, xs, ys, 0);
        RecordingTarget t = new RecordingTarget();
        o.render(ORIGIN, t, Polarity.DARK);
        assertEquals(Polarity.CLEAR, t.polarities.get(0));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Type 5: Polygon
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    public void polygon_getBounds_centeredAtOrigin() {
        PolygonMacroPrimitive p = new PolygonMacroPrimitive(true, 6, 0, 0, 2.0, 0);
        Rectangle2D b = p.getBounds();
        assertEquals(-1.0, b.getMinX(), TOL);
        assertEquals(-1.0, b.getMinY(), TOL);
        assertEquals(2.0, b.getWidth(), TOL);
        assertEquals(2.0, b.getHeight(), TOL);
    }

    @Test
    public void polygon_render_callsDrawPolygon() {
        PolygonMacroPrimitive p = new PolygonMacroPrimitive(true, 4, 0, 0, 1.0, 0);
        RecordingTarget t = new RecordingTarget();
        p.render(ORIGIN, t, Polarity.DARK);
        assertEquals(List.of("polygon"), t.calls);
    }

    @Test
    public void polygon_render_atFlashOffset() {
        PolygonMacroPrimitive p = new PolygonMacroPrimitive(true, 4, 1, 2, 1.0, 0);
        final Point2D[] captured = new Point2D[1];
        RecordingTarget t =
                new RecordingTarget() {
                    @Override
                    public void drawPolygon(Point2D center, int n, double d, double r, Polarity pol) {
                        super.drawPolygon(center, n, d, r, pol);
                        captured[0] = center;
                    }
                };
        p.render(OFFSET, t, Polarity.DARK);
        assertEquals(11.0, captured[0].getX(), TOL); // 10 + 1
        assertEquals(22.0, captured[0].getY(), TOL); // 20 + 2
    }

    @Test
    public void polygon_exposure0_invertsDarkToClear() {
        PolygonMacroPrimitive p = new PolygonMacroPrimitive(false, 4, 0, 0, 1.0, 0);
        RecordingTarget t = new RecordingTarget();
        p.render(ORIGIN, t, Polarity.DARK);
        assertEquals(Polarity.CLEAR, t.polarities.get(0));
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // Type 7: Thermal
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    public void thermal_getBounds() {
        ThermalMacroPrimitive th = new ThermalMacroPrimitive(0, 0, 0.8, 0.55, 0.125, 45);
        Rectangle2D b = th.getBounds();
        assertEquals(-0.4, b.getMinX(), TOL);
        assertEquals(-0.4, b.getMinY(), TOL);
        assertEquals(0.8, b.getWidth(), TOL);
        assertEquals(0.8, b.getHeight(), TOL);
    }

    @Test
    public void thermal_render_producesCompositeRegion() {
        ThermalMacroPrimitive th = new ThermalMacroPrimitive(0, 0, 0.8, 0.55, 0.125, 0);
        RecordingTarget t = new RecordingTarget();
        th.render(ORIGIN, t, Polarity.DARK);

        // Single composite region (outer − inner − gap1 − gap2) rendered as one drawRegion call
        assertEquals(1, t.calls.size());
        assertEquals("region", t.calls.get(0));
        assertEquals(Polarity.DARK, t.polarities.get(0));
    }

    @Test
    public void thermal_render_clearPolarity_inverts() {
        ThermalMacroPrimitive th = new ThermalMacroPrimitive(0, 0, 0.8, 0.55, 0.125, 0);
        RecordingTarget t = new RecordingTarget();
        th.render(ORIGIN, t, Polarity.CLEAR);

        // When base polarity is CLEAR, the composite region is rendered with CLEAR
        assertEquals(1, t.calls.size());
        assertEquals(Polarity.CLEAR, t.polarities.get(0));
    }

    @Test
    public void thermal_render_atFlashOffset() {
        // centerX=1, centerY=2 relative to flash point; OFFSET = (10, 20)
        // → absolute center should be (11, 22)
        ThermalMacroPrimitive th = new ThermalMacroPrimitive(1, 2, 0.8, 0.55, 0.125, 0);
        final Path2D.Double[] captured = new Path2D.Double[1];
        RecordingTarget t =
                new RecordingTarget() {
                    @Override
                    public void drawRegion(Path2D.Double region, Polarity p) {
                        super.drawRegion(region, p);
                        if (captured[0] == null) captured[0] = region;
                    }
                };
        th.render(OFFSET, t, Polarity.DARK);

        // The composite region's bounding box should be centred at (11, 22)
        Rectangle2D bounds = captured[0].getBounds2D();
        double regionCenterX = bounds.getCenterX();
        double regionCenterY = bounds.getCenterY();
        assertEquals(11.0, regionCenterX, 0.01); // 10 + 1
        assertEquals(22.0, regionCenterY, 0.01); // 20 + 2
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // AbstractMacroPrimitive — effectivePolarity & rotatePoint
    // ═══════════════════════════════════════════════════════════════════════════

    @Test
    public void effectivePolarity_exposed_passesDarkThrough() {
        CircleMacroPrimitive c = new CircleMacroPrimitive(true, 1, 0, 0, 0);
        RecordingTarget t = new RecordingTarget();
        c.render(ORIGIN, t, Polarity.DARK);
        assertEquals(Polarity.DARK, t.polarities.get(0));
    }

    @Test
    public void effectivePolarity_exposed_passesClearThrough() {
        CircleMacroPrimitive c = new CircleMacroPrimitive(true, 1, 0, 0, 0);
        RecordingTarget t = new RecordingTarget();
        c.render(ORIGIN, t, Polarity.CLEAR);
        assertEquals(Polarity.CLEAR, t.polarities.get(0));
    }

    @Test
    public void effectivePolarity_notExposed_invertsDark() {
        CircleMacroPrimitive c = new CircleMacroPrimitive(false, 1, 0, 0, 0);
        RecordingTarget t = new RecordingTarget();
        c.render(ORIGIN, t, Polarity.DARK);
        assertEquals(Polarity.CLEAR, t.polarities.get(0));
    }

    @Test
    public void effectivePolarity_notExposed_invertsClear() {
        CircleMacroPrimitive c = new CircleMacroPrimitive(false, 1, 0, 0, 0);
        RecordingTarget t = new RecordingTarget();
        c.render(ORIGIN, t, Polarity.CLEAR);
        assertEquals(Polarity.DARK, t.polarities.get(0));
    }
}
