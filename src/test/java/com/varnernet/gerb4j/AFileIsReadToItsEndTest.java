package com.varnernet.gerb4j;

import com.varnernet.gerb4j.render.DrawingOperation;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * A file is read to its end, or reading it fails and says where.
 *
 * <p>KiCad 6 sets a region's interpolation mode after {@code G36} and before the first point of its contour, which
 * the specification allows (§4.10: a contour's statements may set the graphics state). The parser took those only
 * after the first {@code D02}, and on meeting one it stopped reading the whole file without saying so: everything
 * after the first such region was lost, and the parse still reported a match.
 */
public class AFileIsReadToItsEndTest {

    private static final String HEADER = "%FSLAX46Y46*%\n%MOMM*%\n%ADD10C,0.5*%\n";

    /** A square region whose mode is set before its first point, then a flash after it. */
    private static final String MODE_BEFORE_THE_FIRST_POINT = HEADER
            + "G36*\n"
            + "G01*\n"
            + "X0Y0D02*\n"
            + "X1000000Y0D01*\n"
            + "X1000000Y1000000D01*\n"
            + "X0Y1000000D01*\n"
            + "X0Y0D01*\n"
            + "G37*\n"
            + "D10*\n"
            + "X5000000Y5000000D03*\n"
            + "M02*\n";

    /** As KiCad 6 writes an arc in a region: quadrant mode and the arc's mode before the first point. */
    private static final String ARC_MODE_BEFORE_THE_FIRST_POINT = HEADER
            + "G36*\n"
            + "G75*\n"
            + "G02*\n"
            + "X0Y0D02*\n"
            + "X1000000Y0I500000J0D01*\n"
            + "G01*\n"
            + "X0Y0D01*\n"
            + "G37*\n"
            + "D10*\n"
            + "X5000000Y5000000D03*\n"
            + "M02*\n";

    @Test
    public void aRegionWhoseModeIsSetBeforeItsFirstPointIsReadAndSoIsWhatFollowsIt() {
        final GerberContext read = GerberParser.parseString(MODE_BEFORE_THE_FIRST_POINT);
        assertEquals("the region", 1, read.getRegions().size());
        assertTrue("and the flash after it", read.getTopLevelOperations().stream().anyMatch(operation ->
                operation instanceof DrawingOperation drawn && drawn.getType() == DrawingOperation.Type.FLASH));
    }

    @Test
    public void anArcRegionWhoseModesAreSetBeforeItsFirstPointIsRead() {
        final GerberContext read = GerberParser.parseString(ARC_MODE_BEFORE_THE_FIRST_POINT);
        assertEquals("the region", 1, read.getRegions().size());
    }

    @Test
    public void aFileThatCannotBeReadToItsEndSaysWhereReadingStopped() {
        final String stopsPartWay = HEADER
                + "D10*\n"
                + "X0Y0D03*\n"
                + "G55*\n"
                + "X1000000Y0D03*\n"
                + "M02*\n";
        final GerberParseException said = assertThrows(GerberParseException.class,
                () -> GerberParser.parseString(stopsPartWay));
        assertTrue("it names the line and the statement: " + said.getMessage(),
                said.getMessage().contains("line 6") && said.getMessage().contains("G55*"));
    }

    @Test
    public void aFileThatEndsWithoutM02IsStillReadToItsEnd() {
        final GerberContext read = GerberParser.parseString(HEADER + "D10*\nX0Y0D03*\n");
        assertTrue("its flash", read.getTopLevelOperations().stream().anyMatch(operation ->
                operation instanceof DrawingOperation drawn && drawn.getType() == DrawingOperation.Type.FLASH));
    }
}
