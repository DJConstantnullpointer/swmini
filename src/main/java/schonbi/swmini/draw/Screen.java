package schonbi.swmini.draw;

import lombok.val;
import schonbi.swmini.data.MapIO;
import schonbi.swmini.map.GameMap;
import schonbi.swmini.map.Point;
import schonbi.swmini.map.path.Pathfinder;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Shows the map. Debug interaction:
 * left click selects a start tile (shows reachable tiles), right click selects a target
 * (shows the cheapest path), middle click on a tile border opens/closes a door.
 */
public class Screen extends JPanel {

    private static final String MAP_RESOURCE = "/maps/sample.json";
    private static final int TILE_SIZE = 24;
    private static final int DEBUG_MOVE_BUDGET = 12;

    private final GameMap map;
    private final MapRenderer renderer;
    private Point start;
    private Point target;

    public Screen() {
        this.map = loadMap();
        this.renderer = new MapRenderer(map, TILE_SIZE);
        setPreferredSize(new Dimension(renderer.pixelWidth(), renderer.pixelHeight()));
        setBackground(Color.WHITE);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                onClick(e);
            }
        });
    }

    private static GameMap loadMap() {
        try (val in = Screen.class.getResourceAsStream(MAP_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Map resource not found: " + MAP_RESOURCE);
            }
            return MapIO.read(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void onClick(MouseEvent e) {
        if (SwingUtilities.isLeftMouseButton(e)) {
            start = renderer.tileAt(e.getX(), e.getY()).orElse(null);
            target = null;
        } else if (SwingUtilities.isRightMouseButton(e)) {
            target = renderer.tileAt(e.getX(), e.getY()).orElse(null);
        } else if (SwingUtilities.isMiddleMouseButton(e)) {
            renderer.sideAt(e.getX(), e.getY()).ifPresent(s -> map.toggleDoor(s.tile(), s.side()));
        }
        updateOverlays();
        repaint();
    }

    private void updateOverlays() {
        renderer.setMarker(start);
        renderer.setReachable(start == null ? null : Pathfinder.reachable(map, start, DEBUG_MOVE_BUDGET));
        renderer.setPath(start == null || target == null
                ? null
                : Pathfinder.findPath(map, start, target).orElse(null));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        renderer.draw(g);
    }
}
