package com.varnernet.gerb4j;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FormatSpecificationTest {
    @Test
    public void testFormatXFormatSpec() {
        FormatSpecification spec = new FormatSpecification();
        spec.setXFormat('3', '6');
        assertEquals(23.456789, spec.getX("23456789"), 0);
        assertEquals(23.456789, spec.getX("023456789"), 0);
    }

    @Test
    public void testFormatYFormatSpec() {
        FormatSpecification spec = new FormatSpecification();
        spec.setYFormat('3', '6');
        assertEquals(43.987654, spec.getY("43987654"), 0);
        assertEquals(43.987654, spec.getY("043987654"), 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidArgumentY() {
        FormatSpecification spec = new FormatSpecification();
        spec.setYFormat('3', '6');
        spec.getY("0043987654");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidArgumentX() {
        FormatSpecification spec = new FormatSpecification();
        spec.setXFormat('3', '6');
        spec.getX("0043987654");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidXFormat() {
        FormatSpecification spec = new FormatSpecification("86", "36");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidYFormat() {
        FormatSpecification spec = new FormatSpecification("36", "47");
    }

    @Test
    public void aLowResolutionFormatIsReadAsLegacyFilesWriteIt() {
        FormatSpecification spec = new FormatSpecification("24", "24");
        assertEquals(1.2345, spec.getX("12345"), 0);
        assertEquals(0.05, spec.getY("500"), 0);
    }

    @Test
    public void testConstructor() {
        FormatSpecification spec = new FormatSpecification("36", "65");
        assertEquals(0000.000123, spec.getX("123"), 0);
        assertEquals(0000000.00123, spec.getY("123"), 0);
    }

    /** A coordinate with a sign, and one with every leading zero left out, is read as its digits say. */
    @Test
    public void aCoordinateIsReadWithItsSignAndWithItsLeadingZerosLeftOut() {
        FormatSpecification spec = new FormatSpecification("46", "46");
        assertEquals(-0.000001, spec.getX("-1"), 0);
        assertEquals(1.5, spec.getX("+1500000"), 0);
        assertEquals(-1234.567891, spec.getY("-1234567891"), 0);
        assertEquals(0.0, spec.getY("0"), 0);
    }
}
