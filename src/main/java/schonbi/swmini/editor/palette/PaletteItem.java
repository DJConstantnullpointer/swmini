package schonbi.swmini.editor.palette;

import lombok.RequiredArgsConstructor;
import lombok.val;
import schonbi.swmini.commons.draw.MapRenderer;
import schonbi.swmini.commons.map.Edge;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Terrain;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Objects;
import java.util.Optional;

/**
 * The elements that can be dragged from the editor palette onto the map.
 */
@RequiredArgsConstructor
public enum PaletteItem {
    LOW_OBJECT("Low object", Kind.TILE, Terrain.LOW_OBJECT, null),
    DIFFICULT("Difficult terrain", Kind.TILE, Terrain.DIFFICULT, null),
    PITFALL("Pitfall", Kind.TILE, Terrain.PITFALL, null),
    WALL_TILE("Wall tile", Kind.TILE, Terrain.WALL, null),
    WALL_EDGE("Wall (edge)", Kind.EDGE, null, Edge.WALL),
    DOOR_CLOSED("Door (closed)", Kind.EDGE, null, Edge.door(false)),
    DOOR_OPEN("Door (open)", Kind.EDGE, null, Edge.door(true)),
    ERASER("Eraser", Kind.ERASER, null, null);

    public enum Kind {
        /** Sets the terrain of a tile. */
        TILE,
        /** Sets the feature on a tile border. */
        EDGE,
        /** Removes an edge feature if dropped near a border, otherwise resets the tile to free. */
        ERASER
    }

    public final String label;
    public final Kind kind;
    private final Terrain terrain;
    private final Edge edge;

    /**
     * Where this item would be applied when dropped at the given pixel of the map.
     * Tile items target the tile under the cursor, edge items the nearest border of that tile,
     * the eraser a border within the normal pick distance or else the tile.
     */
    public Optional<EditTarget> targetAt(MapRenderer renderer, int px, int py) {
        return switch (kind) {
            case TILE -> renderer.tileAt(px, py).map(EditTarget::tile);
            case EDGE -> renderer.sideAt(px, py, Integer.MAX_VALUE).map(s -> new EditTarget(s.tile(), s.side()));
            case ERASER -> renderer.sideAt(px, py)
                    .map(s -> new EditTarget(s.tile(), s.side()))
                    .or(() -> renderer.tileAt(px, py).map(EditTarget::tile));
        };
    }

    /**
     * Applies this item to the map.
     *
     * @return true if the map changed
     */
    public boolean apply(GameMap map, EditTarget target) {
        return switch (kind) {
            case TILE -> setTerrain(map, target, terrain);
            case EDGE -> setEdge(map, target, edge);
            case ERASER -> target.isBorder() ? setEdge(map, target, Edge.NONE) : setTerrain(map, target, Terrain.FREE);
        };
    }

    private static boolean setTerrain(GameMap map, EditTarget target, Terrain terrain) {
        if (map.terrain(target.tile()) == terrain) {
            return false;
        }
        map.setTerrain(target.tile(), terrain);
        return true;
    }

    private static boolean setEdge(GameMap map, EditTarget target, Edge edge) {
        Objects.requireNonNull(target.side(), "edge items need a border target");
        if (map.edge(target.tile(), target.side()).equals(edge)) {
            return false;
        }
        map.setEdge(target.tile(), target.side(), edge);
        return true;
    }

    /** A square icon showing the item the way the map draws it. */
    public BufferedImage icon(int size) {
        val image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        val g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int m = size / 6;
            switch (kind) {
                case TILE -> {
                    g.setStroke(new BasicStroke(2f));
                    g.setColor(terrain.color);
                    g.drawRect(m, m, size - 2 * m, size - 2 * m);
                }
                case EDGE -> {
                    g.setColor(new Color(200, 200, 200));
                    g.setStroke(new BasicStroke(1f));
                    g.drawRect(m, m, size - 2 * m, size - 2 * m);
                    g.setStroke(MapRenderer.edgeStroke());
                    MapRenderer.paintEdgeLine(g, edge, size - m, m, size - m, size - m);
                }
                case ERASER -> {
                    g.setColor(new Color(255, 182, 193));
                    g.fillRoundRect(m, size / 3, size - 2 * m, size / 3, 6, 6);
                    g.setColor(Color.DARK_GRAY);
                    g.setStroke(new BasicStroke(1.5f));
                    g.drawRoundRect(m, size / 3, size - 2 * m, size / 3, 6, 6);
                }
            }
        } finally {
            g.dispose();
        }
        return image;
    }
}
