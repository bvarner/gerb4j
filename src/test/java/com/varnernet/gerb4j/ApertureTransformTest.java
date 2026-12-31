package com.varnernet.gerb4j;

import org.junit.Test;

import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link ApertureTransform}.
 *
 * <p>Covers: IDENTITY constant, constructor null-defaults, accessors, {@code isIdentity()}, {@code
 * toAffineTransform()} geometry, {@code shouldFlipArcDirection()}, {@code equals()}/{@code
 * hashCode()}, and {@code toString()}.
 */
public class ApertureTransformTest {

    private static final double TOL = 1e-9;

    // ── IDENTITY constant ───────────────────────────────────────────────────────

    @Test
    public void identity_hasNoMirrorNoRotationNoScale() {
        ApertureTransform id = ApertureTransform.IDENTITY;
        assertEquals(Mirror.NONE, id.mirroring());
        assertEquals(0.0, id.rotation(), TOL);
        assertEquals(1.0, id.scaling(), TOL);
    }

    @Test
    public void identity_isIdentityTrue() {
        assertTrue(ApertureTransform.IDENTITY.isIdentity());
    }

    @Test
    public void identity_toAffineTransformIsIdentity() {
        AffineTransform at = ApertureTransform.IDENTITY.toAffineTransform();
        assertTrue(at.isIdentity());
    }

    // ── Constructor null defaults ───────────────────────────────────────────────

    @Test
    public void constructor_nullMirroring_defaultsToNone() {
        ApertureTransform t = new ApertureTransform(null, 45.0, 2.0);
        assertEquals(Mirror.NONE, t.mirroring());
    }

    @Test
    public void constructor_nullRotation_defaultsToZero() {
        ApertureTransform t = new ApertureTransform(Mirror.X, null, 2.0);
        assertEquals(0.0, t.rotation(), TOL);
    }

    @Test
    public void constructor_nullScaling_defaultsToOne() {
        ApertureTransform t = new ApertureTransform(Mirror.NONE, 45.0, null);
        assertEquals(1.0, t.scaling(), TOL);
    }

    @Test
    public void constructor_allNulls_isIdentity() {
        ApertureTransform t = new ApertureTransform(null, null, null);
        assertTrue(t.isIdentity());
    }

    // ── isIdentity ──────────────────────────────────────────────────────────────

    @Test
    public void isIdentity_withMirroring_false() {
        assertFalse(new ApertureTransform(Mirror.X, 0.0, 1.0).isIdentity());
    }

    @Test
    public void isIdentity_withRotation_false() {
        assertFalse(new ApertureTransform(Mirror.NONE, 45.0, 1.0).isIdentity());
    }

    @Test
    public void isIdentity_withScaling_false() {
        assertFalse(new ApertureTransform(Mirror.NONE, 0.0, 2.0).isIdentity());
    }

    // ── toAffineTransform geometry ──────────────────────────────────────────────

    @Test
    public void toAffineTransform_rotationOnly_rotatesPoint() {
        ApertureTransform t = new ApertureTransform(Mirror.NONE, 90.0, 1.0);
        AffineTransform at = t.toAffineTransform();

        Point2D src = new Point2D.Double(1, 0);
        Point2D dst = at.transform(src, null);

        assertEquals(0.0, dst.getX(), TOL);
        assertEquals(1.0, dst.getY(), TOL);
    }

    @Test
    public void toAffineTransform_scalingOnly_scalesPoint() {
        ApertureTransform t = new ApertureTransform(Mirror.NONE, 0.0, 3.0);
        AffineTransform at = t.toAffineTransform();

        Point2D src = new Point2D.Double(2, 5);
        Point2D dst = at.transform(src, null);

        assertEquals(6.0, dst.getX(), TOL);
        assertEquals(15.0, dst.getY(), TOL);
    }

    @Test
    public void toAffineTransform_mirrorX_flipsX() {
        ApertureTransform t = new ApertureTransform(Mirror.X, 0.0, 1.0);
        AffineTransform at = t.toAffineTransform();

        Point2D src = new Point2D.Double(3, 7);
        Point2D dst = at.transform(src, null);

        assertEquals(-3.0, dst.getX(), TOL);
        assertEquals(7.0, dst.getY(), TOL);
    }

    @Test
    public void toAffineTransform_mirrorY_flipsY() {
        ApertureTransform t = new ApertureTransform(Mirror.Y, 0.0, 1.0);
        AffineTransform at = t.toAffineTransform();

        Point2D src = new Point2D.Double(3, 7);
        Point2D dst = at.transform(src, null);

        assertEquals(3.0, dst.getX(), TOL);
        assertEquals(-7.0, dst.getY(), TOL);
    }

    @Test
    public void toAffineTransform_mirrorXY_flipsBoth() {
        ApertureTransform t = new ApertureTransform(Mirror.XY, 0.0, 1.0);
        AffineTransform at = t.toAffineTransform();

        Point2D src = new Point2D.Double(3, 7);
        Point2D dst = at.transform(src, null);

        assertEquals(-3.0, dst.getX(), TOL);
        assertEquals(-7.0, dst.getY(), TOL);
    }

    @Test
    public void toAffineTransform_combinedMirrorRotation() {
        // Mirror X then rotate 90° CCW:
        // (1,0) → mirror X → (-1,0) → rotate 90° → (0,-1)
        ApertureTransform t = new ApertureTransform(Mirror.X, 90.0, 1.0);
        AffineTransform at = t.toAffineTransform();

        Point2D src = new Point2D.Double(1, 0);
        Point2D dst = at.transform(src, null);

        assertEquals(0.0, dst.getX(), TOL);
        assertEquals(-1.0, dst.getY(), TOL);
    }

    // ── shouldFlipArcDirection ───────────────────────────────────────────────────

    @Test
    public void shouldFlipArcDirection_none_false() {
        assertFalse(new ApertureTransform(Mirror.NONE, 0.0, 1.0).shouldFlipArcDirection());
    }

    @Test
    public void shouldFlipArcDirection_mirrorX_true() {
        assertTrue(new ApertureTransform(Mirror.X, 0.0, 1.0).shouldFlipArcDirection());
    }

    @Test
    public void shouldFlipArcDirection_mirrorY_true() {
        assertTrue(new ApertureTransform(Mirror.Y, 0.0, 1.0).shouldFlipArcDirection());
    }

    @Test
    public void shouldFlipArcDirection_mirrorXY_false() {
        // Two mirrors cancel out
        assertFalse(new ApertureTransform(Mirror.XY, 0.0, 1.0).shouldFlipArcDirection());
    }

    // ── equals / hashCode ───────────────────────────────────────────────────────

    @Test
    public void equals_sameValues_true() {
        ApertureTransform a = new ApertureTransform(Mirror.X, 45.0, 2.0);
        ApertureTransform b = new ApertureTransform(Mirror.X, 45.0, 2.0);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    public void equals_differentMirror_false() {
        ApertureTransform a = new ApertureTransform(Mirror.X, 0.0, 1.0);
        ApertureTransform b = new ApertureTransform(Mirror.Y, 0.0, 1.0);
        assertNotEquals(a, b);
    }

    @Test
    public void equals_differentRotation_false() {
        ApertureTransform a = new ApertureTransform(Mirror.NONE, 10.0, 1.0);
        ApertureTransform b = new ApertureTransform(Mirror.NONE, 20.0, 1.0);
        assertNotEquals(a, b);
    }

    @Test
    public void equals_differentScaling_false() {
        ApertureTransform a = new ApertureTransform(Mirror.NONE, 0.0, 1.0);
        ApertureTransform b = new ApertureTransform(Mirror.NONE, 0.0, 2.0);
        assertNotEquals(a, b);
    }

    @Test
    public void equals_self_true() {
        ApertureTransform a = new ApertureTransform(Mirror.X, 45.0, 2.0);
        assertEquals(a, a);
    }

    @Test
    public void equals_null_false() {
        ApertureTransform a = new ApertureTransform(Mirror.NONE, 0.0, 1.0);
        assertNotEquals(null, a);
    }

    @Test
    public void equals_differentType_false() {
        ApertureTransform a = new ApertureTransform(Mirror.NONE, 0.0, 1.0);
        assertNotEquals("not a transform", a);
    }

    // ── applyTo / toAffineTransformAbout ────────────────────────────────────────

    @Test
    public void applyTo_isTheInnerTransformationThenTheOuter_forEveryMirroring() {
        for (Mirror outerMirror : Mirror.values()) {
            for (Mirror innerMirror : Mirror.values()) {
                ApertureTransform outer = new ApertureTransform(outerMirror, 30.0, 2.0);
                ApertureTransform inner = new ApertureTransform(innerMirror, 10.0, 0.5);
                AffineTransform both = outer.toAffineTransform();
                both.concatenate(inner.toAffineTransform());

                double[] expected = new double[6];
                double[] composed = new double[6];
                both.getMatrix(expected);
                outer.applyTo(inner).toAffineTransform().getMatrix(composed);

                for (int i = 0; i < expected.length; i++) {
                    assertEquals(outerMirror + " applied to " + innerMirror, expected[i], composed[i], TOL);
                }
            }
        }
    }

    @Test
    public void applyTo_ofTheIdentity_isTheInnerTransformation() {
        ApertureTransform inner = new ApertureTransform(Mirror.Y, 10.0, 0.5);
        assertEquals(inner, ApertureTransform.IDENTITY.applyTo(inner));
    }

    @Test
    public void toAffineTransformAbout_leavesThePointWhereItIs() {
        Point2D flashPoint = new Point2D.Double(5, 3);
        AffineTransform about = new ApertureTransform(Mirror.X, 90.0, 2.0).toAffineTransformAbout(flashPoint);

        Point2D stays = about.transform(flashPoint, null);
        Point2D oneRight = about.transform(new Point2D.Double(6, 3), null);

        assertEquals(5.0, stays.getX(), TOL);
        assertEquals(3.0, stays.getY(), TOL);
        // Mirrored to the left, turned to point down, and twice as far.
        assertEquals(5.0, oneRight.getX(), TOL);
        assertEquals(1.0, oneRight.getY(), TOL);
    }

    // ── toString ────────────────────────────────────────────────────────────────

    @Test
    public void toString_containsAllFields() {
        ApertureTransform t = new ApertureTransform(Mirror.X, 45.0, 2.0);
        String s = t.toString();
        assertTrue(s.contains("X"));
        assertTrue(s.contains("45"));
        assertTrue(s.contains("2.0"));
    }
}
