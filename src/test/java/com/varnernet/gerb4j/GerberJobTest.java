package com.varnernet.gerb4j;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Tests for reading a Gerber job file: what it says of each file it lists, and of the board they make.
 *
 * <p>Reference: Ucamco Gerber Job Format Specification, revision 2020.08.
 */
public class GerberJobTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private static Path anyboard() throws URISyntaxException {
        return Path.of(GerberJobTest.class.getResource("/job/anyboard-job.gbrjob").toURI());
    }

    @Test
    public void eachFileItListsIsWhereItSaysFromTheFolderOfTheJobFileWithItsFunctionSplitAtItsCommas()
            throws Exception {
        final GerberJob job = GerberJob.read(anyboard());
        final Path from = anyboard().getParent();

        final List<GerberJob.FileAttributes> files = job.getFiles();
        assertEquals(6, files.size());
        assertEquals(from.resolve("anyboard-F_Cu.gbr"), files.get(0).getPath());
        assertEquals(List.of("Copper", "L1", "Top"), files.get(0).getFileFunction());
        assertEquals(Optional.of("Positive"), files.get(0).getFilePolarity());
        assertEquals(List.of("SolderMask", "Top"), files.get(2).getFileFunction());
        assertEquals(Optional.of("Negative"), files.get(2).getFilePolarity());
        assertEquals(List.of("Profile"), files.get(3).getFileFunction());
        assertEquals(from.resolve("drill").resolve("anyboard.drl"), files.get(4).getPath());
        assertEquals(List.of("XPlated", "1", "2", "XTH"), files.get(4).getFileFunction());
        assertEquals(Optional.of("NC"), files.get(4).getFileFormat());
    }

    @Test
    public void aFileItListsWithNothingMoreSaysNothingMore() throws Exception {
        final GerberJob.FileAttributes drawings = GerberJob.read(anyboard()).getFiles().get(5);

        assertEquals(List.of(), drawings.getFileFunction());
        assertEquals(Optional.empty(), drawings.getFilePolarity());
        assertEquals(Optional.empty(), drawings.getFileFormat());
    }

    @Test
    public void aFileIsFoundByWhereItIsHoweverItsPathIsWritten() throws Exception {
        final GerberJob job = GerberJob.read(anyboard());
        final Path from = anyboard().getParent();

        assertEquals(List.of("Copper", "L2", "Bot"),
                job.getFile(from.resolve("drill").resolve("..").resolve("anyboard-B_Cu.gbr")).orElseThrow()
                        .getFileFunction());
        assertEquals(Optional.empty(), job.getFile(from.resolve("anyboard-B_Silkscreen.gbr")));
        assertEquals(Optional.empty(), job.getFile(from.resolve("elsewhere").resolve("anyboard-F_Cu.gbr")));
    }

    @Test
    public void itSaysWhatBoardTheFilesMake() throws Exception {
        final GerberJob job = GerberJob.read(anyboard());

        assertEquals(Optional.of("anyboard"), job.getProjectName());
        assertEquals(Optional.of(40.5), job.getSizeXMm());
        assertEquals(Optional.of(22.25), job.getSizeYMm());
        assertEquals(OptionalInt.of(2), job.getLayerNumber());
        assertEquals(Optional.of(1.6), job.getBoardThicknessMm());
        assertEquals(Optional.of("None"), job.getFinish());
    }

    @Test
    public void itSaysWhatTheBoardIsMadeOfFromTopToBottom() throws Exception {
        final List<GerberJob.Material> stackup = GerberJob.read(anyboard()).getMaterialStackup();

        assertEquals(List.of("SolderMask", "Copper", "Dielectric", "Copper"),
                stackup.stream().map(GerberJob.Material::getType).toList());
        assertEquals(Optional.of(0.035), stackup.get(1).getThicknessMm());
        assertEquals(Optional.of("F.Cu"), stackup.get(1).getName());
        assertEquals(Optional.of("FR4"), stackup.get(2).getMaterial());
        assertEquals(Optional.empty(), stackup.get(1).getMaterial());
    }

    @Test
    public void aJobThatListsOnlyItsFilesSaysNothingOfTheBoard() throws Exception {
        final Path job = write("{ \"FilesAttributes\": [ { \"Path\": \"a.gbr\", \"FileFunction\": \"Legend,Top\" } ] }");

        final GerberJob read = GerberJob.read(job);
        assertEquals(1, read.getFiles().size());
        assertEquals(Optional.empty(), read.getProjectName());
        assertEquals(Optional.empty(), read.getSizeXMm());
        assertEquals(OptionalInt.empty(), read.getLayerNumber());
        assertEquals(Optional.empty(), read.getBoardThicknessMm());
        assertEquals(Optional.empty(), read.getFinish());
        assertEquals(List.of(), read.getMaterialStackup());
    }

    @Test
    public void aFileListedWithoutAPathIsSaidByWhereItIsInTheList() throws Exception {
        final Path job = write("{ \"FilesAttributes\": [ { \"Path\": \"a.gbr\" }, { \"FileFunction\": \"Profile\" } ] }");

        final IOException said = assertThrows(IOException.class, () -> GerberJob.read(job));
        assertTrue(said.getMessage(), said.getMessage().contains("Entry 2"));
    }

    @Test
    public void aFileThatIsNotJsonIsSaid() throws Exception {
        assertThrows(IOException.class, () -> GerberJob.read(write("G04 a Gerber, not a job*\nM02*\n")));
        assertThrows(IOException.class, () -> GerberJob.read(write("[ 1, 2 ]")));
    }

    @Test
    public void theFilesItListsCannotBeChangedFromOutside() throws Exception {
        final GerberJob job = GerberJob.read(anyboard());

        assertThrows(UnsupportedOperationException.class, () -> job.getFiles().clear());
        assertThrows(UnsupportedOperationException.class, () -> job.getMaterialStackup().clear());
        assertThrows(UnsupportedOperationException.class, () -> job.getFiles().get(0).getFileFunction().clear());
    }

    private Path write(final String text) throws IOException {
        final Path job = folder.newFile("board-job.gbrjob").toPath();
        Files.writeString(job, text, StandardCharsets.UTF_8);
        return job;
    }
}
