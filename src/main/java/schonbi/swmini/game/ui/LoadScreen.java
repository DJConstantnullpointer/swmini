package schonbi.swmini.game.ui;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import schonbi.swmini.commons.data.MapCatalog;
import schonbi.swmini.commons.data.MapIO;
import schonbi.swmini.commons.draw.MapPanel;
import schonbi.swmini.commons.map.GameMap;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BiConsumer;

/**
 * Lets the player choose a map: the available maps ({@link MapCatalog}) on the left, a preview of the
 * selected one on the right, and a file dialog for maps stored anywhere else.
 */
@Slf4j
public class LoadScreen extends JPanel {

    private static final Dimension PREVIEW_SIZE = new Dimension(480, 320);
    private static final int PREVIEW_MARGIN = 16;
    private static final int MIN_PREVIEW_TILE = 4;

    private final BiConsumer<String, GameMap> onLoad;
    private final DefaultListModel<MapCatalog.Entry> entries = new DefaultListModel<>();
    private final JList<MapCatalog.Entry> list = new JList<>(entries);
    private final JPanel preview = new JPanel(new GridBagLayout());
    private final JLabel info = new JLabel(" ");
    private final JButton loadButton = new JButton("Load");

    /** The selected map, read for the preview, or null. */
    private GameMap selectedMap;

    /**
     * @param onLoad receives the name and the map the player chose to play
     */
    public LoadScreen(BiConsumer<String, GameMap> onLoad) {
        super(new BorderLayout(12, 12));
        this.onLoad = onLoad;
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        val title = new JLabel("Load map");
        title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 6));
        add(title, BorderLayout.NORTH);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showPreview(list.getSelectedValue());
            }
        });
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    load();
                }
            }
        });
        val listScroll = new JScrollPane(list);
        listScroll.setPreferredSize(new Dimension(200, PREVIEW_SIZE.height));
        add(listScroll, BorderLayout.WEST);

        preview.setPreferredSize(PREVIEW_SIZE);
        preview.setBorder(BorderFactory.createEtchedBorder());
        val center = new JPanel(new BorderLayout(0, 6));
        center.add(preview, BorderLayout.CENTER);
        center.add(info, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        val browse = new JButton("Browse…");
        browse.addActionListener(e -> browse());
        val refresh = new JButton("Refresh");
        refresh.addActionListener(e -> refresh());
        loadButton.addActionListener(e -> load());
        val buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(browse);
        buttons.add(refresh);
        buttons.add(loadButton);
        add(buttons, BorderLayout.SOUTH);

        refresh();
    }

    /** Re-reads the available maps, keeping the selection if that map is still there. */
    public void refresh() {
        val selected = list.getSelectedValue();
        entries.clear();
        MapCatalog.available().forEach(entries::addElement);
        log.debug("{} maps available", entries.size());
        if (selected != null && entries.contains(selected)) {
            list.setSelectedValue(selected, true);
        } else if (!entries.isEmpty()) {
            list.setSelectedIndex(0);
        } else {
            showPreview(null);
        }
    }

    /** The button that loads the selected map, for use as the window's default button. */
    public JButton loadButton() {
        return loadButton;
    }

    private void showPreview(MapCatalog.Entry entry) {
        preview.removeAll();
        selectedMap = null;
        if (entry == null) {
            info.setText(entries.isEmpty() ? "No maps found." : " ");
        } else {
            try {
                selectedMap = MapIO.read(entry.file());
                // leave room for the border; a map that does not fit would be shrunk to nothing by the layout
                val tileSize = Math.max(MIN_PREVIEW_TILE, Math.min(
                        (PREVIEW_SIZE.width - PREVIEW_MARGIN) / selectedMap.width(),
                        (PREVIEW_SIZE.height - PREVIEW_MARGIN) / selectedMap.height()));
                val mapPanel = new MapPanel(selectedMap, tileSize);
                mapPanel.setMinimumSize(mapPanel.getPreferredSize());
                preview.add(mapPanel);
                info.setText(entry.name() + " – " + selectedMap.width() + " × " + selectedMap.height()
                        + " tiles – " + entry.file());
            } catch (IOException | IllegalArgumentException e) {
                log.warn("Could not read map {}", entry.file(), e);
                val error = new JLabel("Could not read this map: " + e.getMessage(), SwingConstants.CENTER);
                preview.add(error);
                info.setText(entry.file().toString());
            }
        }
        loadButton.setEnabled(selectedMap != null);
        preview.revalidate();
        preview.repaint();
    }

    private void load() {
        val entry = list.getSelectedValue();
        if (entry != null && selectedMap != null) {
            log.info("Loading map {} from {}", entry.name(), entry.file());
            // read again, so the game does not share the preview's map instance
            loadFile(entry.name(), entry.file());
        }
    }

    private void browse() {
        val dir = Files.isDirectory(MapCatalog.SOURCE_DIR) ? MapCatalog.SOURCE_DIR : Path.of("");
        val chooser = new JFileChooser(dir.toAbsolutePath().toFile());
        chooser.setDialogTitle("Load map");
        chooser.setFileFilter(new FileNameExtensionFilter("Map files (*.json)", "json"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            val file = chooser.getSelectedFile().toPath();
            val fileName = file.getFileName().toString();
            loadFile(fileName.replaceFirst("(?i)\\.json$", ""), file);
        }
    }

    private void loadFile(String name, Path file) {
        try {
            val map = MapIO.read(file);
            log.info("Loaded map {} ({}x{})", file, map.width(), map.height());
            onLoad.accept(name, map);
        } catch (IOException | IllegalArgumentException e) {
            log.warn("Could not load map {}", file, e);
            JOptionPane.showMessageDialog(this, "Could not load " + file.getFileName() + ":\n" + e.getMessage(),
                    "Load failed", JOptionPane.ERROR_MESSAGE);
        }
    }
}
