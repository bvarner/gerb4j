package com.varnernet.gerb4j;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Unit tests for the Polarity enum and Load Polarity (LP) command parsing. Tests compliance with
 * Gerber X2/X3 specification polarity operations.
 */
public class PolarityTest {

    @Test
    public void testPolarityEnumValues() {
        // Verify all expected polarity values exist
        assertEquals("DARK", Polarity.DARK.toString());
        assertEquals("CLEAR", Polarity.CLEAR.toString());
    }

    @Test
    public void testPolarityGetCode() {
        // Verify Gerber specification codes are correct
        assertEquals("D", Polarity.DARK.getCode());
        assertEquals("C", Polarity.CLEAR.getCode());
    }

    @Test
    public void testPolarityFromCode() {
        // Test parsing from Gerber specification codes
        assertEquals(Polarity.DARK, Polarity.fromCode("D"));
        assertEquals(Polarity.CLEAR, Polarity.fromCode("C"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testPolarityFromCodeInvalid() {
        // Invalid code should throw exception
        Polarity.fromCode("X");
    }

    @Test(expected = Exception.class)
    public void testPolarityFromCodeNull() {
        // Null code should throw exception
        Polarity.fromCode(null);
    }

    @Test
    public void testPolarityEnumCompleteness() {
        // Verify all enum values can be roundtripped
        for (Polarity polarity : Polarity.values()) {
            Polarity restored = Polarity.fromCode(polarity.getCode());
            assertEquals(polarity, restored);
        }
    }
}
