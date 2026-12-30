package com.varnernet.gerb4j;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * A Gerber job file ({@code .gbrjob}): the JSON file that travels with a set of Gerbers and says what each of them is,
 * and what board they make.
 *
 * <p>Read here: the files it lists with their attributes (§2.7), the project, size, copper layer count, thickness and
 * finish of the board (§2.4), and the material stackup (§2.6). The header, the design rules and the fabrication
 * requirements of the general specs are not read. Partial job files are allowed by the specification, and a
 * characteristic a job file does not state is undefined: each accessor here says so by being empty.
 *
 * <p>Reference: Ucamco Gerber Job Format Specification, revision 2020.08.
 */
public final class GerberJob {

    /** The files it lists, in the order it lists them. */
    private final List<FileAttributes> files;

    /** Its general specs, or a missing node where it has none. */
    private final JsonNode generalSpecs;

    /** The layers of material the board is made of, from top to bottom as it lists them. */
    private final List<Material> materialStackup;

    /**
     * What this job says, of files that are in this folder.
     *
     * @param folder the folder the job file is in: every path it lists is from here (§2.7)
     * @param job    what the job file holds
     */
    private GerberJob(final Path folder, final JsonNode job) throws IOException {
        this.generalSpecs = job.path("GeneralSpecs");

        final List<FileAttributes> listed = new ArrayList<>();
        for (final JsonNode file : job.path("FilesAttributes")) {
            final JsonNode path = file.path("Path");
            if (!path.isTextual()) {
                throw new IOException("Entry " + (listed.size() + 1) + " of FilesAttributes has no Path.");
            }
            listed.add(new FileAttributes(file, folder.resolve(path.asText()).normalize()));
        }
        this.files = listed;

        final List<Material> layers = new ArrayList<>();
        for (final JsonNode layer : job.path("MaterialStackup")) {
            layers.add(new Material(layer));
        }
        this.materialStackup = layers;
    }

    /**
     * Reads the job file at this path.
     *
     * @param jobFile the {@code .gbrjob} file
     * @return what it says
     * @throws IOException where it cannot be read, is not JSON, or lists a file with no path
     */
    public static GerberJob read(final Path jobFile) throws IOException {
        try (InputStream in = Files.newInputStream(jobFile)) {
            final JsonNode job = new ObjectMapper().readTree(in);
            if (job == null || !job.isObject()) {
                throw new IOException(jobFile.getFileName() + " is not a Gerber job file: it holds no JSON object.");
            }
            return new GerberJob(jobFile.toAbsolutePath().normalize().getParent(), job);
        }
    }

    private static Optional<String> textOf(final JsonNode node, final String field) {
        return node.has(field) ? Optional.of(node.get(field).asText()) : Optional.empty();
    }

    /**
     * The files it lists, each with where it is and what it says of it.
     *
     * @return every file, in the order the job lists them
     */
    public List<FileAttributes> getFiles() {
        return Collections.unmodifiableList(files);
    }

    /**
     * What it says of the file at this path.
     *
     * @param file a file, anywhere
     * @return its entry, or empty where the job does not list it
     */
    public Optional<FileAttributes> getFile(final Path file) {
        final Path where = file.toAbsolutePath().normalize();
        return files.stream().filter(each -> each.getPath().equals(where)).findFirst();
    }

    /**
     * The name of the project the board is from ({@code GeneralSpecs.ProjectId.Name}).
     *
     * @return its name, or empty where the job does not say
     */
    public Optional<String> getProjectName() {
        return textOf(generalSpecs.path("ProjectId"), "Name");
    }

    /**
     * How wide the board is, along X, in millimeters ({@code GeneralSpecs.Size.X}).
     *
     * @return its width, or empty where the job does not say
     */
    public Optional<Double> getSizeXMm() {
        return numberOf(generalSpecs.path("Size"), "X");
    }

    /**
     * How tall the board is, along Y, in millimeters ({@code GeneralSpecs.Size.Y}).
     *
     * @return its height, or empty where the job does not say
     */
    public Optional<Double> getSizeYMm() {
        return numberOf(generalSpecs.path("Size"), "Y");
    }

    /**
     * How many layers of copper the board has ({@code GeneralSpecs.LayerNumber}).
     *
     * @return the count, or empty where the job does not say
     */
    public OptionalInt getLayerNumber() {
        return generalSpecs.has("LayerNumber") ? OptionalInt.of(generalSpecs.get("LayerNumber").asInt())
                : OptionalInt.empty();
    }

    /**
     * How thick the finished board is, in millimeters ({@code GeneralSpecs.BoardThickness}).
     *
     * @return its thickness, or empty where the job does not say
     */
    public Optional<Double> getBoardThicknessMm() {
        return numberOf(generalSpecs, "BoardThickness");
    }

    /**
     * The surface finish of the board ({@code GeneralSpecs.Finish}), such as {@code None} or {@code ENIG}.
     *
     * @return the finish, or empty where the job does not say
     */
    public Optional<String> getFinish() {
        return textOf(generalSpecs, "Finish");
    }

    /**
     * The layers of material the board is made of ({@code MaterialStackup}).
     *
     * @return every layer, from top to bottom as the job lists them
     */
    public List<Material> getMaterialStackup() {
        return Collections.unmodifiableList(materialStackup);
    }

    private static Optional<Double> numberOf(final JsonNode node, final String field) {
        return node.has(field) ? Optional.of(node.get(field).asDouble()) : Optional.empty();
    }

    /** What a job file says of one file it lists (§2.7). */
    public static final class FileAttributes {

        /** Where the file is. */
        private final Path path;

        /** What the file is, split at its commas. */
        private final List<String> fileFunction;

        /** Its polarity, or null where the job does not say. */
        private final String filePolarity;

        /** Its format, or null where the job does not say. */
        private final String fileFormat;

        private FileAttributes(final JsonNode entry, final Path where) {
            this.path = where;
            this.fileFunction = entry.has("FileFunction")
                    ? List.of(entry.get("FileFunction").asText().split(",")) : List.of();
            this.filePolarity = entry.has("FilePolarity") ? entry.get("FilePolarity").asText() : null;
            this.fileFormat = entry.has("FileFormat") ? entry.get("FileFormat").asText() : null;
        }

        /**
         * Where the file is: its {@code Path}, from the folder of the job file.
         *
         * @return its path
         */
        public Path getPath() {
            return path;
        }

        /**
         * What the file is, split at its commas as the {@code .FileFunction} file attribute is: {@code [Copper, L1,
         * Top]}.
         *
         * @return its function, or an empty list where the job does not say
         */
        public List<String> getFileFunction() {
            return fileFunction;
        }

        /**
         * {@code Positive} or {@code Negative}.
         *
         * @return its polarity, or empty where the job does not say
         */
        public Optional<String> getFilePolarity() {
            return Optional.ofNullable(filePolarity);
        }

        /**
         * {@code Gerber}, {@code XNC}, {@code NC}, {@code SM}, {@code IPC356} or {@code Other}.
         *
         * @return its format, or empty where the job does not say
         */
        public Optional<String> getFileFormat() {
            return Optional.ofNullable(fileFormat);
        }
    }

    /** One layer of the material stackup (§2.6). */
    public static final class Material {

        /** What it is. */
        private final String type;

        /** How thick it is, in millimeters, or null where the job does not say. */
        private final Double thicknessMm;

        /** What it is made of, or null where the job does not say. */
        private final String material;

        /** Its name, or null where the job does not say. */
        private final String name;

        private Material(final JsonNode layer) {
            this.type = layer.path("Type").asText();
            this.thicknessMm = layer.has("Thickness") ? layer.get("Thickness").asDouble() : null;
            this.material = layer.has("Material") ? layer.get("Material").asText() : null;
            this.name = layer.has("Name") ? layer.get("Name").asText() : null;
        }

        /**
         * What it is: {@code Copper}, {@code Dielectric}, {@code SolderMask}, {@code Legend} and so on.
         *
         * @return its type
         */
        public String getType() {
            return type;
        }

        /**
         * How thick it is, in millimeters.
         *
         * @return its thickness, or empty where the job does not say
         */
        public Optional<Double> getThicknessMm() {
            return Optional.ofNullable(thicknessMm);
        }

        /**
         * What it is made of, such as {@code FR4}.
         *
         * @return its material, or empty where the job does not say
         */
        public Optional<String> getMaterial() {
            return Optional.ofNullable(material);
        }

        /**
         * Its name, such as {@code F.Cu}.
         *
         * @return its name, or empty where the job does not say
         */
        public Optional<String> getName() {
            return Optional.ofNullable(name);
        }
    }
}
