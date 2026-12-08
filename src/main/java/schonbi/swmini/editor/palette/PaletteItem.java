package schonbi.swmini.editor.palette;

import lombok.RequiredArgsConstructor;
import lombok.val;
import schonbi.swmini.commons.draw.MapRenderer;
import schonbi.swmini.commons.map.Direction;
import schonbi.swmini.commons.map.Edge;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.Terrain;
import schonbi.swmini.commons.map.TileLine;
import schonbi.swmini.commons.map.TileRect;
import schonbi.swmini.commons.map.TileSide;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The elements of the editor palette. They are put on the map with a {@link Tool}.
 */
@RequiredArgsConstructor
public enum PaletteItem {
    LOW_OBJECT("Low object", Kind.TILE, Terrain.LOW_OBJECT, null),
    DIFFICULT("Difficult terrain", Kind.TILE, Terrain.DIFFICULT, null),
    PITFALL("Pitfall", Kind.TILE, Terrain.PITFALL, null),
    LARGE_OBJECT("Large object", Kind.TILE, Terrain.LARGE_OBJECT, null),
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
        if (isDoor()) {
            return map.placeDoors(List.of(border(target)), edge.open());
        }
        return switch (kind) {
            case TILE -> setTerrain(map, target, terrain);
            case EDGE -> setEdge(map, target, edge);
            case ERASER -> target.isBorder() ? setEdge(map, target, Edge.NONE) : setTerrain(map, target, Terrain.FREE);
        };
    }

    /**
     * What a straight line dragged from one pixel to another would change. Where the line starts decides
     * what it is made of, the same way as for {@link #targetAt}: if that is a tile, the line runs through
     * the tiles from the start tile to the tile at the end pixel; if it is a border (border items, or the
     * eraser started next to a border), the line runs along one grid line from the grid corner nearest
     * the start to the corner nearest the end, horizontally or vertically, whichever is the longer way.
     */
    public List<EditTarget> lineTargets(MapRenderer renderer, int px1, int py1, int px2, int py2) {
        val start = targetAt(renderer, px1, py1);
        if (start.isEmpty()) {
            return List.of();
        }
        if (start.get().isBorder()) {
            return gridLine(renderer.nearestCorner(px1, py1), renderer.nearestCorner(px2, py2));
        }
        return TileLine.between(start.get().tile(), renderer.nearestTile(px2, py2)).stream()
                .map(EditTarget::tile)
                .toList();
    }

    /**
     * The borders along a horizontal or vertical grid line between two grid corners. The line keeps the
     * start corner's row (horizontal) or column (vertical); the end only decides direction and length.
     */
    static List<EditTarget> gridLine(Point from, Point to) {
        List<EditTarget> targets = new ArrayList<>();
        if (Math.abs(to.x() - from.x()) >= Math.abs(to.y() - from.y())) {
            int y = from.y();
            for (int x = Math.min(from.x(), to.x()); x < Math.max(from.x(), to.x()); x++) {
                // corner row y is the top of tile row y, or the bottom of the last row
                targets.add(y > 0 ? new EditTarget(new Point(x, y - 1), Direction.S)
                        : new EditTarget(new Point(x, 0), Direction.N));
            }
        } else {
            int x = from.x();
            for (int y = Math.min(from.y(), to.y()); y < Math.max(from.y(), to.y()); y++) {
                targets.add(x > 0 ? new EditTarget(new Point(x - 1, y), Direction.E)
                        : new EditTarget(new Point(0, y), Direction.W));
            }
        }
        return targets;
    }

    /**
     * Applies this item to every target, e.g. from {@link #lineTargets}.
     *
     * @return true if the map changed
     */
    public boolean applyAll(GameMap map, List<EditTarget> targets) {
        if (isDoor()) {
            // as one edit, so a door several segments long can be placed even though its single segments
            // do not each lie between two wall ends
            return map.placeDoors(targets.stream().map(PaletteItem::border).toList(), edge.open());
        }
        boolean changed = false;
        for (val target : targets) {
            changed |= apply(map, target);
        }
        return changed;
    }

    /**
     * Applies this item to a rectangle of tiles: tile items fill every tile, border items are placed on the
     * outline of the rectangle, the eraser resets every tile to free and removes all border features inside
     * the rectangle and on its outline.
     *
     * @return true if the map changed
     */
    public boolean applyArea(GameMap map, TileRect area) {
        boolean changed = false;
        switch (kind) {
            case TILE -> {
                for (val p : area.points()) {
                    changed |= setTerrain(map, EditTarget.tile(p), terrain);
                }
            }
            case EDGE -> changed = applyAll(map, outline(area));
            case ERASER -> {
                for (val p : area.points()) {
                    changed |= setTerrain(map, EditTarget.tile(p), Terrain.FREE);
                    changed |= setEdge(map, new EditTarget(p, Direction.N), Edge.NONE);
                    changed |= setEdge(map, new EditTarget(p, Direction.W), Edge.NONE);
                }
                // N and W of every tile cover everything except the bottom and right outline
                for (val target : outline(area)) {
                    changed |= setEdge(map, target, Edge.NONE);
                }
            }
        }
        return changed;
    }

    /** The borders around a rectangle, as sides of the tiles just inside it. */
    public static List<EditTarget> outline(TileRect area) {
        List<EditTarget> targets = new ArrayList<>();
        for (int x = area.minX(); x <= area.maxX(); x++) {
            targets.add(new EditTarget(new Point(x, area.minY()), Direction.N));
            targets.add(new EditTarget(new Point(x, area.maxY()), Direction.S));
        }
        for (int y = area.minY(); y <= area.maxY(); y++) {
            targets.add(new EditTarget(new Point(area.minX(), y), Direction.W));
            targets.add(new EditTarget(new Point(area.maxX(), y), Direction.E));
        }
        return targets;
    }

    /** Whether this item places doors, which are only allowed between the ends of two wall edges. */
    public boolean isDoor() {
        return edge != null && edge.isDoor();
    }

    /**
     * Whether this item cannot be applied to all the targets because of a placement rule (doors must lie
     * between two wall ends), as opposed to simply having nothing to change. Lets the editor tell the user.
     */
    public boolean isRejected(GameMap map, List<EditTarget> targets) {
        return isDoor() && !targets.isEmpty()
                && !map.canPlaceDoors(targets.stream().map(PaletteItem::border).toList());
    }

    private static TileSide border(EditTarget target) {
        Objects.requireNonNull(target.side(), "edge items need a border target");
        return new TileSide(target.tile(), target.side());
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
                    if (terrain == Terrain.LARGE_OBJECT) {
                        g.setColor(new Color(128, 128, 128, 60));
                        g.fillRect(m, m, size - 2 * m, size - 2 * m);
                    }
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
