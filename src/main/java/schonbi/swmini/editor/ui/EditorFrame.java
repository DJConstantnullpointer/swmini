package schonbi.swmini.editor.ui;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import schonbi.swmini.commons.draw.MapPanel;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.editor.io.MapFiles;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;

/**
 * Main window of the map editor: palette on the left, map in the center, File menu on top.
 */
@Slf4j
public class EditorFrame extends JFrame {

    public static final int DEFAULT_WIDTH = 34;
    public static final int DEFAULT_HEIGHT = 22;

    private final MapPanel mapPanel;
    /** File the current map was opened from or last saved to; null for a new, never saved map. */
    private Path file;
    private boolean dirty;

    public EditorFrame() {
        mapPanel = new MapPanel(newMap());
        val palette = new PalettePanel(() -> HoverPreview.clear(mapPanel), () -> HoverPreview.clear(mapPanel));
        mapPanel.setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        MapDropHandler.install(mapPanel, palette, this::markDirty);
        val mouseHandler = new EditorMouseHandler(mapPanel, palette, this::markDirty);
        mapPanel.addMouseListener(mouseHandler);
        mapPanel.addMouseMotionListener(mouseHandler);

        setLayout(new BorderLayout());
        add(palette, BorderLayout.WEST);
        add(new JScrollPane(mapPanel), BorderLayout.CENTER);
        setJMenuBar(menuBar());

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (confirmDiscard()) {
                    dispose();
                }
            }
        });

        updateTitle();
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private static GameMap newMap() {
        return new GameMap(DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    private JMenuBar menuBar() {
        val fileMenu = new JMenu("File");
        fileMenu.setMnemonic(KeyEvent.VK_F);
        fileMenu.add(menuItem("New", KeyEvent.VK_N, 0, e -> newFile()));
        fileMenu.add(menuItem("Open…", KeyEvent.VK_O, 0, e -> open()));
        fileMenu.addSeparator();
        fileMenu.add(menuItem("Save", KeyEvent.VK_S, 0, e -> save()));
        fileMenu.add(menuItem("Save As…", KeyEvent.VK_S, InputEvent.SHIFT_DOWN_MASK, e -> saveAs()));
        fileMenu.addSeparator();
        fileMenu.add(menuItem("Exit", KeyEvent.VK_Q, 0,
                e -> dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING))));
        val bar = new JMenuBar();
        bar.add(fileMenu);
        return bar;
    }

    private static JMenuItem menuItem(String text, int key, int extraModifiers,
                                      java.awt.event.ActionListener action) {
        val item = new JMenuItem(text);
        item.setAccelerator(KeyStroke.getKeyStroke(key, InputEvent.CTRL_DOWN_MASK | extraModifiers));
        item.addActionListener(action);
        return item;
    }

    private void newFile() {
        if (!confirmDiscard()) {
            return;
        }
        showMap(newMap(), null);
        log.info("New {}x{} map", DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    private void open() {
        if (!confirmDiscard()) {
            return;
        }
        MapFiles.chooseOpen(this, file)
                .ifPresent(path -> MapFiles.load(this, path).ifPresent(map -> showMap(map, path)));
    }

    /** @return true if the map was saved */
    private boolean save() {
        if (file == null) {
            return saveAs();
        }
        return writeTo(file);
    }

    /** @return true if the map was saved */
    private boolean saveAs() {
        return MapFiles.chooseSave(this, file).map(this::writeTo).orElse(false);
    }

    private boolean writeTo(Path path) {
        if (!MapFiles.save(this, mapPanel.getMap(), path)) {
            return false;
        }
        file = path;
        dirty = false;
        updateTitle();
        return true;
    }

    private void showMap(GameMap map, Path path) {
        mapPanel.setMap(map);
        file = path;
        dirty = false;
        updateTitle();
        pack();
    }

    private void markDirty() {
        if (!dirty) {
            dirty = true;
            updateTitle();
        }
        mapPanel.repaint();
    }

    /**
     * If there are unsaved changes, asks whether to save them.
     *
     * @return true if it is fine to replace or close the current map
     */
    private boolean confirmDiscard() {
        if (!dirty) {
            return true;
        }
        val answer = JOptionPane.showConfirmDialog(this, "Save changes to " + displayName() + "?",
                "Unsaved changes", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        return switch (answer) {
            case JOptionPane.YES_OPTION -> save();
            case JOptionPane.NO_OPTION -> true;
            default -> false;
        };
    }

    private String displayName() {
        return file == null ? "Untitled" : file.getFileName().toString();
    }

    private void updateTitle() {
        setTitle((dirty ? "*" : "") + displayName() + " - SwMini Map Editor");
    }
}
