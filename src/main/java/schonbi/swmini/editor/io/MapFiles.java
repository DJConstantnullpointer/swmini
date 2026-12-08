package schonbi.swmini.editor.io;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import schonbi.swmini.commons.data.MapCatalog;
import schonbi.swmini.commons.data.MapIO;
import schonbi.swmini.commons.map.GameMap;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * File dialogs, overwrite confirmation and error reporting around {@link MapIO}.
 */
@Slf4j
public final class MapFiles {

    /** Where maps live in this project; used as the starting folder for the file dialogs. */
    public static final Path DEFAULT_DIR = MapCatalog.SOURCE_DIR;
    private static final String EXTENSION = ".json";

    private MapFiles() {}

    /** Appends {@code .json} unless the file name already ends with it (case-insensitive). */
    public static Path withJsonExtension(Path file) {
        val name = file.getFileName().toString();
        return name.toLowerCase().endsWith(EXTENSION) ? file : file.resolveSibling(name + EXTENSION);
    }

    public static Optional<Path> chooseOpen(Component parent, Path current) {
        val chooser = chooser(current);
        chooser.setDialogTitle("Open map");
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return Optional.empty();
        }
        return Optional.of(chooser.getSelectedFile().toPath());
    }

    /** Asks for a file to save to; asks for confirmation if the chosen file already exists. */
    public static Optional<Path> chooseSave(Component parent, Path current) {
        val chooser = chooser(current);
        chooser.setDialogTitle("Save map as");
        if (current != null) {
            chooser.setSelectedFile(current.toFile());
        }
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return Optional.empty();
        }
        val file = withJsonExtension(chooser.getSelectedFile().toPath());
        if (Files.exists(file)) {
            val answer = JOptionPane.showConfirmDialog(parent,
                    file.getFileName() + " already exists. Overwrite it?",
                    "Overwrite map", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return Optional.empty();
            }
        }
        return Optional.of(file);
    }

    /** Reads a map; shows an error dialog and returns empty if that fails. */
    public static Optional<GameMap> load(Component parent, Path file) {
        try {
            val map = MapIO.read(file);
            log.info("Opened map {} ({}x{})", file, map.width(), map.height());
            return Optional.of(map);
        } catch (IOException | IllegalArgumentException e) {
            log.warn("Could not open map {}", file, e);
            JOptionPane.showMessageDialog(parent, "Could not open " + file.getFileName() + ":\n" + e.getMessage(),
                    "Open failed", JOptionPane.ERROR_MESSAGE);
            return Optional.empty();
        }
    }

    /** Writes a map; shows an error dialog and returns false if that fails. */
    public static boolean save(Component parent, GameMap map, Path file) {
        try {
            MapIO.write(map, file);
            log.info("Saved map to {}", file);
            return true;
        } catch (IOException e) {
            log.error("Could not save map to {}", file, e);
            JOptionPane.showMessageDialog(parent, "Could not save " + file.getFileName() + ":\n" + e.getMessage(),
                    "Save failed", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    private static JFileChooser chooser(Path current) {
        Path dir = current != null && current.toAbsolutePath().getParent() != null
                ? current.toAbsolutePath().getParent()
                : DEFAULT_DIR;
        if (!Files.isDirectory(dir)) {
            dir = Path.of("").toAbsolutePath();
        }
        val chooser = new JFileChooser(dir.toFile());
        chooser.setFileFilter(new FileNameExtensionFilter("Map files (*.json)", "json"));
        return chooser;
    }
}
