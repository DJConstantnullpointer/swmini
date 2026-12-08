package schonbi.swmini.editor.ui;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import schonbi.swmini.commons.draw.MapPanel;
import schonbi.swmini.commons.map.Direction;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.TileRect;
import schonbi.swmini.editor.palette.EditTarget;
import schonbi.swmini.editor.palette.PaletteItem;
import schonbi.swmini.editor.palette.Tool;

import javax.swing.SwingUtilities;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Direct mouse editing on the map.
 * <ul>
 *   <li>Left button with the {@link Tool#DRAW} tool: paints the selected palette item wherever the mouse is
 *   dragged.</li>
 *   <li>Left button with the {@link Tool#LINE} tool: drags a straight line and applies the selected item
 *   along it (see {@link PaletteItem#lineTargets}).</li>
 *   <li>Left button with the {@link Tool#RECTANGLE} tool: drags a rectangle from the pressed to the released
 *   tile and applies the selected item to it.</li>
 *   <li>Right-click erases (border feature if near a border, otherwise the tile's terrain), or cancels a
 *   line or rectangle being dragged.</li>
 *   <li>Middle-click opens/closes a door.</li>
 * </ul>
 * Install it as both mouse listener and mouse motion listener.
 */
@Slf4j
@RequiredArgsConstructor
public class EditorMouseHandler extends MouseAdapter {

    private final MapPanel panel;
    private final PalettePanel palette;
    private final Runnable onChange;

    /** Whether the left button is down with the draw tool. */
    private boolean drawing;
    /** Last pixel painted while drawing. */
    private int lastX;
    private int lastY;
    /** Corner tile where the rectangle drag started, or null if no rectangle is being dragged. */
    private Point rectStart;
    private TileRect rect;
    /** Whether a line is being dragged, from the pixel lineX/lineY. */
    private boolean lining;
    private int lineX;
    private int lineY;
    private List<EditTarget> line = List.of();
    /**
     * Door segments collected while drawing with a door item, or null. Doors are placed as a whole when the
     * stroke ends, because a door is only allowed between two wall ends, which single segments of a longer
     * door are not.
     */
    private Set<EditTarget> doorStroke;

    @Override
    public void mousePressed(MouseEvent e) {
        if (SwingUtilities.isLeftMouseButton(e)) {
            startTool(e.getX(), e.getY());
        } else if (SwingUtilities.isRightMouseButton(e)) {
            if (rectStart != null || lining) {
                cancelRect();
                cancelLine();
            } else {
                eraseAt(e.getX(), e.getY());
            }
        } else if (SwingUtilities.isMiddleMouseButton(e)) {
            toggleDoorAt(e.getX(), e.getY());
        }
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        if (drawing) {
            drawLine(lastX, lastY, e.getX(), e.getY());
            lastX = e.getX();
            lastY = e.getY();
            if (doorStroke != null) {
                HoverPreview.show(panel, List.copyOf(doorStroke));
            } else {
                showPreview(e.getX(), e.getY());
            }
        } else if (rectStart != null) {
            rect = new TileRect(rectStart, panel.getRenderer().nearestTile(e.getX(), e.getY()));
            HoverPreview.show(panel, rect, palette.getSelected().kind == PaletteItem.Kind.EDGE);
        } else if (lining) {
            line = palette.getSelected().lineTargets(panel.getRenderer(), lineX, lineY, e.getX(), e.getY());
            HoverPreview.show(panel, line);
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (!SwingUtilities.isLeftMouseButton(e)) {
            return;
        }
        drawing = false;
        val item = palette.getSelected();
        if (doorStroke != null) {
            val targets = List.copyOf(doorStroke);
            doorStroke = null;
            HoverPreview.clear(panel);
            applyAll(item, targets);
        }
        if (rectStart != null) {
            val area = rect;
            cancelRect();
            val rejected = item.isDoor() && item.isRejected(panel.getMap(), PaletteItem.outline(area));
            if (item.applyArea(panel.getMap(), area)) {
                log.debug("Applied {} to {}", item, area);
                onChange.run();
            }
            if (rejected) {
                reject(item);
            }
        }
        if (lining) {
            val targets = line;
            cancelLine();
            applyAll(item, targets);
        }
        showPreview(e.getX(), e.getY());
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        showPreview(e.getX(), e.getY());
    }

    @Override
    public void mouseExited(MouseEvent e) {
        if (!drawing && rectStart == null && !lining) {
            HoverPreview.clear(panel);
        }
    }

    private void startTool(int px, int py) {
        switch (palette.getTool()) {
            case DRAG_AND_DROP -> {
            }
            case DRAW -> {
                drawing = true;
                lastX = px;
                lastY = py;
                doorStroke = palette.getSelected().isDoor() ? new LinkedHashSet<>() : null;
                paintAt(px, py);
            }
            case LINE -> palette.getSelected().targetAt(panel.getRenderer(), px, py).ifPresent(start -> {
                lining = true;
                lineX = px;
                lineY = py;
                line = palette.getSelected().lineTargets(panel.getRenderer(), px, py, px, py);
                HoverPreview.show(panel, line);
            });
            case RECTANGLE -> panel.getRenderer().tileAt(px, py).ifPresent(tile -> {
                rectStart = tile;
                rect = new TileRect(tile, tile);
                HoverPreview.show(panel, rect, palette.getSelected().kind == PaletteItem.Kind.EDGE);
            });
        }
    }

    /**
     * Paints along the line between two pixels, so fast mouse moves leave no gaps.
     * Sampled at a quarter tile, which hits every tile and every border the line crosses closely enough.
     */
    private void drawLine(int x1, int y1, int x2, int y2) {
        int step = Math.max(1, panel.getRenderer().tileSize() / 4);
        int samples = Math.max(1, (int) Math.ceil(Math.hypot(x2 - x1, y2 - y1) / step));
        val item = palette.getSelected();
        val horizontal = Math.abs(x2 - x1) >= Math.abs(y2 - y1);
        for (int i = 1; i <= samples; i++) {
            int px = x1 + (x2 - x1) * i / samples;
            int py = y1 + (y2 - y1) * i / samples;
            if (item.kind == PaletteItem.Kind.EDGE) {
                // borders along the stroke direction, so a wobbly drag still gives a straight wall
                panel.getRenderer().tileAt(px, py)
                        .ifPresent(tile -> apply(item, borderAlong(tile, px, py, horizontal)));
            } else {
                paintAt(px, py);
            }
        }
    }

    /** The horizontal (N/S) or vertical (W/E) border of the tile closest to the pixel. */
    private EditTarget borderAlong(Point tile, int px, int py, boolean horizontal) {
        int size = panel.getRenderer().tileSize();
        if (horizontal) {
            int ly = py - tile.y() * size;
            return new EditTarget(tile, ly < size / 2 ? Direction.N : Direction.S);
        }
        int lx = px - tile.x() * size;
        return new EditTarget(tile, lx < size / 2 ? Direction.W : Direction.E);
    }

    private void paintAt(int px, int py) {
        val item = palette.getSelected();
        item.targetAt(panel.getRenderer(), px, py).ifPresent(target -> apply(item, target));
    }

    private void apply(PaletteItem item, EditTarget target) {
        if (doorStroke != null) {
            doorStroke.add(target);
            return;
        }
        if (item.apply(panel.getMap(), target)) {
            log.debug("Drew {} at {}", item, target);
            onChange.run();
        }
    }

    /** Applies the item to all targets as one edit; tells the user if a placement rule rejected part of it. */
    private void applyAll(PaletteItem item, List<EditTarget> targets) {
        val rejected = item.isRejected(panel.getMap(), targets);
        if (item.applyAll(panel.getMap(), targets)) {
            log.debug("Applied {} to {} targets", item, targets.size());
            onChange.run();
        }
        if (rejected) {
            reject(item);
        }
    }

    static void reject(PaletteItem item) {
        log.info("{} not placed: doors can only be placed between the ends of two wall edges", item.label);
        Toolkit.getDefaultToolkit().beep();
    }

    /** Shows what the current tool would change at the pixel. */
    private void showPreview(int px, int py) {
        val renderer = panel.getRenderer();
        switch (palette.getTool()) {
            case DRAG_AND_DROP -> HoverPreview.clear(panel);
            case DRAW, LINE -> {
                if (!lining) {
                    HoverPreview.show(panel, palette.getSelected().targetAt(renderer, px, py).orElse(null));
                }
            }
            case RECTANGLE -> {
                if (rectStart == null) {
                    HoverPreview.show(panel, renderer.tileAt(px, py)
                            .map(tile -> new TileRect(tile, tile))
                            .orElse(null), palette.getSelected().kind == PaletteItem.Kind.EDGE);
                }
            }
        }
    }

    private void cancelLine() {
        lining = false;
        line = List.of();
        HoverPreview.clear(panel);
    }

    private void cancelRect() {
        rectStart = null;
        rect = null;
        HoverPreview.clear(panel);
    }

    private void eraseAt(int px, int py) {
        PaletteItem.ERASER.targetAt(panel.getRenderer(), px, py).ifPresent(target -> {
            if (PaletteItem.ERASER.apply(panel.getMap(), target)) {
                log.debug("Erased {}", target);
                onChange.run();
            }
        });
    }

    private void toggleDoorAt(int px, int py) {
        panel.getRenderer().sideAt(px, py).ifPresent(s -> {
            if (panel.getMap().toggleDoor(s.tile(), s.side())) {
                log.debug("Toggled door on {} side of {}", s.side(), s.tile());
                onChange.run();
            }
        });
    }
}
