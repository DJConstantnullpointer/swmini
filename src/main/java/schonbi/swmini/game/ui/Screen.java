package schonbi.swmini.game.ui;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import schonbi.swmini.commons.draw.MapPanel;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.path.Pathfinder;

import javax.swing.SwingUtilities;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Shows the map being played. Debug interaction:
 * left click selects a start tile (shows reachable tiles), right click selects a target
 * (shows the cheapest path), middle click on a tile border opens/closes a door. Start and target cannot be
 * placed on large objects, since nothing can occupy them.
 */
@Slf4j
public class Screen extends MapPanel {

    private static final int DEBUG_MOVE_BUDGET = 12;

    private Point start;
    private Point target;

    public Screen(GameMap map) {
        super(map);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                onClick(e);
            }
        });
    }

    private void onClick(MouseEvent e) {
        val map = getMap();
        val renderer = getRenderer();
        val tile = renderer.tileAt(e.getX(), e.getY()).orElse(null);
        if (SwingUtilities.isLeftMouseButton(e) || SwingUtilities.isRightMouseButton(e)) {
            if (tile != null && !map.terrain(tile).passable) {
                // nothing can occupy a large object: not a valid start or target
                log.debug("Ignored click on impassable tile {} ({})", tile, map.terrain(tile));
                return;
            }
        }
        if (SwingUtilities.isLeftMouseButton(e)) {
            start = tile;
            target = null;
            log.debug("Start selected: {}", start);
        } else if (SwingUtilities.isRightMouseButton(e)) {
            target = tile;
            log.debug("Target selected: {}", target);
        } else if (SwingUtilities.isMiddleMouseButton(e)) {
            renderer.sideAt(e.getX(), e.getY()).ifPresent(s -> {
                if (map.toggleDoor(s.tile(), s.side())) {
                    log.debug("Door on {} side of {} is now {}", s.side(), s.tile(),
                            map.edge(s.tile(), s.side()).open() ? "open" : "closed");
                }
            });
        }
        updateOverlays();
        repaint();
    }

    private void updateOverlays() {
        val map = getMap();
        val renderer = getRenderer();
        renderer.setMarker(start);
        renderer.setReachable(start == null ? null : Pathfinder.reachable(map, start, DEBUG_MOVE_BUDGET));
        if (start == null || target == null) {
            renderer.setPath(null);
            return;
        }
        val path = Pathfinder.findPath(map, start, target);
        path.ifPresentOrElse(
                p -> log.debug("Path {} -> {}: cost {}, {} steps", start, target, p.cost(), p.steps().size() - 1),
                () -> log.debug("No path {} -> {}", start, target));
        renderer.setPath(path.orElse(null));
    }
}
