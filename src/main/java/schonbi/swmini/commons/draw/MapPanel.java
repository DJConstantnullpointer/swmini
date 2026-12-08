package schonbi.swmini.commons.draw;

import lombok.Getter;
import schonbi.swmini.commons.map.GameMap;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;

/**
 * Panel that shows a {@link GameMap}. Shared by the game screen and the map editor.
 */
public class MapPanel extends JPanel {

    public static final int DEFAULT_TILE_SIZE = 24;

    private final int tileSize;
    @Getter
    private GameMap map;
    @Getter
    private MapRenderer renderer;

    public MapPanel(GameMap map) {
        this(map, DEFAULT_TILE_SIZE);
    }

    public MapPanel(GameMap map, int tileSize) {
        this.tileSize = tileSize;
        setBackground(Color.WHITE);
        setMap(map);
    }

    /** Shows another map. Overlays of the previous renderer are dropped. */
    public void setMap(GameMap map) {
        this.map = map;
        this.renderer = new MapRenderer(map, tileSize);
        setPreferredSize(new Dimension(renderer.pixelWidth(), renderer.pixelHeight()));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        renderer.draw(g);
    }
}
