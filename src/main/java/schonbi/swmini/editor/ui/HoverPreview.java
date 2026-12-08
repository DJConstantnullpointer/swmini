package schonbi.swmini.editor.ui;

import lombok.val;
import schonbi.swmini.commons.draw.MapPanel;
import schonbi.swmini.commons.draw.MapRenderer;
import schonbi.swmini.commons.map.TileRect;
import schonbi.swmini.editor.palette.EditTarget;

/**
 * Shows what an edit would change, using the hover overlays of the map renderer.
 */
final class HoverPreview {

    private HoverPreview() {
    }

    /** Highlights one tile or border; null clears the preview. */
    static void show(MapPanel panel, EditTarget target) {
        val renderer = panel.getRenderer();
        renderer.setHoverArea(null);
        renderer.setHoverTile(target != null && !target.isBorder() ? target.tile() : null);
        renderer.setHoverSide(target != null && target.isBorder()
                ? new MapRenderer.TileSide(target.tile(), target.side())
                : null);
        panel.repaint();
    }

    /** Highlights a rectangle, filled or as an outline. */
    static void show(MapPanel panel, TileRect area, boolean outline) {
        val renderer = panel.getRenderer();
        renderer.setHoverTile(null);
        renderer.setHoverSide(null);
        renderer.setHoverArea(area);
        renderer.setHoverAreaOutline(outline);
        panel.repaint();
    }

    static void clear(MapPanel panel) {
        show(panel, null);
    }
}
