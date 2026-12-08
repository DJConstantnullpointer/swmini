package schonbi.swmini.commons.data;

import lombok.extern.slf4j.Slf4j;
import lombok.val;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemAlreadyExistsException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Finds the maps that are available to play or edit.
 */
@Slf4j
public final class MapCatalog {

    /** Where maps live in this project's sources; the map editor saves here by default. */
    public static final Path SOURCE_DIR = Path.of("src/main/resources/maps");
    /** Classpath folder of the maps bundled with the program. */
    public static final String RESOURCE_DIR = "/maps";
    private static final String EXTENSION = ".json";

    /** A map file. {@code name} is the file name without {@code .json}. */
    public record Entry(String name, Path file) {
        @Override
        public String toString() {
            return name;
        }
    }

    private MapCatalog() {}

    /**
     * The bundled maps plus the maps in {@link #SOURCE_DIR} (if that folder exists, e.g. when started from
     * the project). A map in the source folder replaces a bundled map of the same name, because it may have
     * been edited since the last build.
     */
    public static List<Entry> available() {
        List<Path> dirs = new ArrayList<>();
        classpathDir().ifPresent(dirs::add);
        dirs.add(SOURCE_DIR);
        return available(dirs);
    }

    /**
     * The {@code .json} files of the given folders, sorted by name. If several folders have a map of the
     * same name, the one in the later folder wins. Missing or unreadable folders are skipped.
     */
    public static List<Entry> available(List<Path> dirs) {
        Map<String, Entry> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (val dir : dirs) {
            for (val file : jsonFiles(dir)) {
                val fileName = file.getFileName().toString();
                val name = fileName.substring(0, fileName.length() - EXTENSION.length());
                byName.put(name, new Entry(name, file));
            }
        }
        return List.copyOf(byName.values());
    }

    private static List<Path> jsonFiles(Path dir) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (val files = Files.list(dir)) {
            return files.filter(Files::isRegularFile)
                    .filter(f -> f.getFileName().toString().toLowerCase().endsWith(EXTENSION))
                    .toList();
        } catch (IOException e) {
            log.warn("Could not list maps in {}", dir, e);
            return List.of();
        }
    }

    /** The bundled maps folder, also when running from a jar. */
    private static Optional<Path> classpathDir() {
        val url = MapCatalog.class.getResource(RESOURCE_DIR);
        if (url == null) {
            return Optional.empty();
        }
        try {
            val uri = url.toURI();
            if ("jar".equals(uri.getScheme())) {
                FileSystem fs;
                try {
                    fs = FileSystems.newFileSystem(uri, Map.of());
                } catch (FileSystemAlreadyExistsException e) {
                    fs = FileSystems.getFileSystem(uri);
                }
                return Optional.of(fs.getPath(RESOURCE_DIR));
            }
            return Optional.of(Path.of(uri));
        } catch (URISyntaxException | IOException | IllegalArgumentException e) {
            log.warn("Could not open bundled maps at {}", url, e);
            return Optional.empty();
        }
    }
}
