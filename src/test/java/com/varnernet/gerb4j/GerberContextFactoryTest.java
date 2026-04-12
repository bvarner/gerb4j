package com.varnernet.gerb4j;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

/**
 * Tests for the static convenience methods on {@link GerberParser}.
 */
public class GerberContextFactoryTest {

    /** Minimal valid Gerber: sets format + unit, draws nothing, ends. */
    private static final String MINIMAL_GERBER =
            "%FSLAX36Y36*%\n%MOIN*%\nM02*\n";

    @Test
    public void parseString_minimalGerber_returnsContext() {
        GerberContext ctx = GerberParser.parseString(MINIMAL_GERBER);
        assertNotNull("Context should not be null", ctx);
        assertNotNull("Unit should be set", ctx.getUnit());
        assertNotNull("Format should be set", ctx.getFormat());
    }

    @Test
    public void parseString_emptyInput_returnsDefaultContext() {
        // An empty string is valid (zero commands parsed) — returns default state.
        GerberContext ctx = GerberParser.parseString("");
        assertNotNull(ctx);
    }

    @Test
    public void parsePath_existingFile_returnsContext() throws IOException {
        Path path = Path.of("src/test/resources/layers/2-13-1_Two_square_boxes.gbr");
        GerberContext ctx = GerberParser.parsePath(path);
        assertNotNull("Context should not be null", ctx);
        assertNotNull("Unit should be set", ctx.getUnit());
    }

    @Test
    public void parseFile_existingFile_returnsContext() throws IOException {
        File file = new File("src/test/resources/layers/2-13-1_Two_square_boxes.gbr");
        GerberContext ctx = GerberParser.parseFile(file);
        assertNotNull("Context should not be null", ctx);
        assertNotNull("Unit should be set", ctx.getUnit());
    }

    @Test
    public void parsePath_nonexistentFile_throwsIOException() {
        assertThrows(IOException.class,
                () -> GerberParser.parsePath(Path.of("no_such_file.gbr")));
    }

    @Test
    public void parseString_resourceFile_roundTrips() throws IOException {
        Path path = Path.of("src/test/resources/layers/2-13-1_Two_square_boxes.gbr");
        String content = Files.readString(path);
        GerberContext ctx = GerberParser.parseString(content);
        assertNotNull(ctx);
        assertNotNull(ctx.getTopLevelOperations());
    }
}
