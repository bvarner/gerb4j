package com.varnernet.gerb4j;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Unit tests for the Mirror enum and transformation loading functionality. Tests compliance with
 * Gerber X2/X3 specification mirror operations.
 */
public class MirrorTest {

    @Test
    public void testMirrorEnumValues() {
        // Verify all expected mirror values exist
        assertEquals("NONE", Mirror.NONE.toString());
        assertEquals("X", Mirror.X.toString());
        assertEquals("Y", Mirror.Y.toString());
        assertEquals("XY", Mirror.XY.toString());
    }

    @Test
    public void testMirrorGetCode() {
        // Verify Gerber specification codes are correct
        assertEquals("N", Mirror.NONE.getCode());
        assertEquals("X", Mirror.X.getCode());
        assertEquals("Y", Mirror.Y.getCode());
        assertEquals("XY", Mirror.XY.getCode());
    }

    @Test
    public void testMirrorFromCode() {
        // Test parsing from Gerber specification codes
        assertEquals(Mirror.NONE, Mirror.fromCode("N"));
        assertEquals(Mirror.X, Mirror.fromCode("X"));
        assertEquals(Mirror.Y, Mirror.fromCode("Y"));
        assertEquals(Mirror.XY, Mirror.fromCode("XY"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testMirrorFromCodeInvalid() {
        // Invalid code should throw exception
        Mirror.fromCode("Z");
    }

    @Test(expected = Exception.class)
    public void testMirrorFromCodeNull() {
        // Null code should throw exception - this will throw NPE which is acceptable
        Mirror.fromCode(null);
    }

    @Test
    public void testMirrorEnumCompleteness() {
        // Verify all enum values can be roundtripped
        for (Mirror mirror : Mirror.values()) {
            Mirror restored = Mirror.fromCode(mirror.getCode());
            assertEquals(mirror, restored);
        }
    }
}
