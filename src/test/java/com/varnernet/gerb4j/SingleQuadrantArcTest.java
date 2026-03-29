package com.varnernet.gerb4j;

import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

import java.awt.geom.Point2D;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Tests for G74 (single-quadrant) arc mode support.
 *
 * <p>Verifies that:
 *
 * <ul>
 *   <li>G74 and G75 commands are parsed at all valid positions
 *   <li>Quadrant mode is tracked correctly in {@link GerberContext}
 *   <li>{@link ArcGeometry} resolves single-quadrant arcs correctly
 *   <li>Single-quadrant arcs inside regions produce correct geometry
 * </ul>
 */
public class SingleQuadrantArcTest {

    // ── Parser tests ──────────────────────────────────────────────────────────

    /**
     * G74 and G75 are accepted at the top level.
     */
    @Test
    public void g74AndG75ParseAtTopLevel() {
        String input =
                """
                        %MOMM*%
                        %FSLAX36Y36*%
                        %ADD10C,0.1*%
                        G74*
                        G02*
                        D10*
                        X10000000Y10000000D02*
                        X10000000Y0I0J-10000000D01*
                        G75*
                        G03*
                        X10000000Y10000000I10000000J0D01*
                        M02*
                        """
                        .replaceAll("\\s", "");

        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
        assertTrue("File with G74 and G75 at top level should parse", result.matched);
    }

    /**
     * G74 and G75 are accepted inside a region contour.
     */
    @Test
    public void g74AndG75ParseInsideRegion() {
        String input =
                """
                        %MOMM*%
                        %FSLAX36Y36*%
                        %ADD10C,0.1*%
                        D10*
                        G36*
                        X0Y10000000D02*
                        G74*
                        G02*
                        X10000000Y0I0J-10000000D01*
                        G75*
                        G01*
                        X0Y10000000D01*
                        G37*
                        M02*
                        """
                        .replaceAll("\\s", "");

        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(input);
        assertTrue("File with G74/G75 inside a region should parse", result.matched);
    }

    // ── GerberContext quadrant mode tracking ──────────────────────────────────

    /**
     * Default quadrant mode is MULTI.
     */
    @Test
    public void defaultQuadrantModeIsMulti() {
        GerberContext ctx = new GerberContext();
        assertEquals(QuadrantMode.MULTI, ctx.getQuadrantMode());
    }

    /**
     * setQuadrantMode/getQuadrantMode round-trips.
     */
    @Test
    public void quadrantModeRoundTrip() {
        GerberContext ctx = new GerberContext();
        ctx.setQuadrantMode(QuadrantMode.SINGLE);
        assertEquals(QuadrantMode.SINGLE, ctx.getQuadrantMode());
        ctx.setQuadrantMode(QuadrantMode.MULTI);
        assertEquals(QuadrantMode.MULTI, ctx.getQuadrantMode());
    }

    // ── ArcGeometry single-quadrant tests ─────────────────────────────────────

    /**
     * Single-quadrant 90 degree CW arc: top of circle to right.
     */
    @Test
    public void singleQuadrant90DegCW() {
        Point2D start = new Point2D.Double(0, 10);
        Point2D end = new Point2D.Double(10, 0);
        Point2D offset = new Point2D.Double(0, -10);

        ArcGeometry arc = new ArcGeometry(start, end, offset, true, QuadrantMode.SINGLE);

        assertEquals("center X", 0, arc.centerX, 1e-6);
        assertEquals("center Y", 0, arc.centerY, 1e-6);
        assertEquals("radius", 10, arc.radius, 1e-6);
        assertEquals("extent", -Math.PI / 2, arc.angularExtent, 1e-4);
    }

    /**
     * Single-quadrant 90 degree CCW arc: right of circle to top.
     */
    @Test
    public void singleQuadrant90DegCCW() {
        Point2D start = new Point2D.Double(10, 0);
        Point2D end = new Point2D.Double(0, 10);
        Point2D offset = new Point2D.Double(-10, 0);

        ArcGeometry arc = new ArcGeometry(start, end, offset, false, QuadrantMode.SINGLE);

        assertEquals("center X", 0, arc.centerX, 1e-6);
        assertEquals("center Y", 0, arc.centerY, 1e-6);
        assertEquals("radius", 10, arc.radius, 1e-6);
        assertEquals("extent", Math.PI / 2, arc.angularExtent, 1e-4);
    }

    /**
     * Single-quadrant 45 degree CW arc.
     */
    @Test
    public void singleQuadrant45DegCW() {
        double r = 10;
        Point2D start = new Point2D.Double(0, r);
        Point2D end = new Point2D.Double(r * Math.cos(Math.PI / 4), r * Math.sin(Math.PI / 4));
        Point2D offset = new Point2D.Double(0, -r);

        ArcGeometry arc = new ArcGeometry(start, end, offset, true, QuadrantMode.SINGLE);

        assertEquals("center X", 0, arc.centerX, 1e-6);
        assertEquals("center Y", 0, arc.centerY, 1e-6);
        assertEquals("extent", -Math.PI / 4, arc.angularExtent, 1e-3);
    }

    /**
     * Single-quadrant arc extent is clamped to 90 degrees or less.
     */
    @Test
    public void singleQuadrantClampedExtent() {
        Point2D start = new Point2D.Double(10, 0);
        Point2D end = new Point2D.Double(-10, 0);
        Point2D offset = new Point2D.Double(-10, 0);

        ArcGeometry arc = new ArcGeometry(start, end, offset, false, QuadrantMode.SINGLE);

        assertTrue(
                "Single-quadrant arc extent must be <= 90 degrees, was "
                        + Math.toDegrees(arc.angularExtent)
                        + " degrees",
                Math.abs(arc.angularExtent) <= Math.PI / 2 + 1e-4);
    }

    /**
     * Multi-quadrant arc is unchanged (backward compatibility).
     */
    @Test
    public void multiQuadrantUnchanged() {
        Point2D start = new Point2D.Double(10, 0);
        Point2D end = new Point2D.Double(10, 0);
        Point2D offset = new Point2D.Double(-10, 0);

        ArcGeometry arc = new ArcGeometry(start, end, offset, false, QuadrantMode.MULTI);

        assertEquals(
                "Multi-quadrant full circle should be 360 degrees", 2 * Math.PI, arc.angularExtent, 1e-4);
    }
}
