package schonbi.swmini.editor.ui;

import lombok.val;
import schonbi.swmini.commons.draw.MapPanel;
import schonbi.swmini.commons.draw.MapRenderer;
import schonbi.swmini.commons.map.TileRect;
import schonbi.swmini.editor.palette.EditTarget;

import java.util.List;

/**
 * Shows what an edit would change, using the hover overlays of the map renderer.
 */
final class HoverPreview {

    private HoverPreview() {
    }

    /** Highlights one tile or border; null clears the preview. */
    static void show(MapPanel panel, EditTarget target) {
        show(panel, target == null ? List.of() : List.of(target));
    }

    /** Highlights several tiles and borders. */
    static void show(MapPanel panel, List<EditTarget> targets) {
        val renderer = panel.getRenderer();
        renderer.setHoverArea(null);
        renderer.setHoverTiles(targets.stream().filter(t -> !t.isBorder()).map(EditTarget::tile).toList());
        renderer.setHoverSides(targets.stream()
                .filter(EditTarget::isBorder)
                .map(t -> new MapRenderer.TileSide(t.tile(), t.side()))
                .toList());
        panel.repaint();
    }

    /** Highlights a rectangle, filled or as an outline. */
    static void show(MapPanel panel, TileRect area, boolean outline) {
        val renderer = panel.getRenderer();
        renderer.setHoverTiles(null);
        renderer.setHoverSides(null);
        renderer.setHoverArea(area);
        renderer.setHoverAreaOutline(outline);
        panel.repaint();
    }

    static void clear(MapPanel panel) {
        show(panel, (EditTarget) null);
    }
}
