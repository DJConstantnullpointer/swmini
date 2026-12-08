package schonbi.swmini.commons.draw;

import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.val;
import schonbi.swmini.commons.map.Direction;
import schonbi.swmini.commons.map.Edge;
import schonbi.swmini.commons.map.EdgeType;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.Terrain;
import schonbi.swmini.commons.map.TileRect;
import schonbi.swmini.commons.map.TileSide;
import schonbi.swmini.commons.map.path.Path;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Draws a {@link GameMap}: terrain fill, grid outline per tile, walls and doors on borders,
 * plus optional debug overlays (reachable tiles, a path).
 */
@RequiredArgsConstructor
public final class MapRenderer implements Drawable {

    private static final Color GRID = new Color(200, 200, 200);
    private static final Color LARGE_OBJECT_FILL = new Color(128, 128, 128, 60);
    /**
     * Thickness of the neutral grid lines in pixels. The grid line at pixel coordinate c covers pixels c to
     * c + GRID_WIDTH - 1, so the lines on the bottom and right map boundary lie inside the map's pixel area.
     */
    private static final int GRID_WIDTH = 1;
    /** Thickness of the terrain object outlines in pixels; they are drawn inside the tiles, next to the grid. */
    private static final int TERRAIN_WIDTH = 2;
    private static final Color WALL_EDGE = Color.MAGENTA;
    private static final Color DOOR_EDGE = Color.BLUE;
    private static final Color REACHABLE = new Color(0, 120, 255, 70);
    private static final Color PATH = Color.BLACK;
    private static final Color HOVER = new Color(0, 180, 255, 110);
    private static final float HOVER_EDGE_WIDTH = 8f;
    private static final float EDGE_WIDTH = 4f;
    private static final int EDGE_PICK_DISTANCE = 5;

    private final GameMap map;
    private final int tileSize;
    /** Tiles to highlight as reachable, or null for none. */
    @Setter
    private Map<Point, Integer> reachable;
    /** Path to draw, or null for none. */
    @Setter
    private Path path;
    /** Tile to mark (e.g. the selected start), or null for none. */
    @Setter
    private Point marker;
    /** Tiles to highlight as an edit preview, or null for none. */
    @Setter
    private Collection<Point> hoverTiles;
    /** Borders to highlight as an edit preview, or null for none. */
    @Setter
    private Collection<TileSide> hoverSides;
    /** Rectangle of tiles to highlight as a preview, or null for none. */
    @Setter
    private TileRect hoverArea;
    /** Whether {@link #hoverArea} is previewed as an outline (border items) instead of filled. */
    @Setter
    private boolean hoverAreaOutline;

    public int tileSize() {
        return tileSize;
    }

    public int pixelWidth() {
        return map.width() * tileSize + GRID_WIDTH;
    }

    public int pixelHeight() {
        return map.height() * tileSize + GRID_WIDTH;
    }

    /** The tile under a pixel, if any. */
    public Optional<Point> tileAt(int px, int py) {
        val p = new Point(Math.floorDiv(px, tileSize), Math.floorDiv(py, tileSize));
        return map.inBounds(p) ? Optional.of(p) : Optional.empty();
    }

    /** The tile under a pixel, or the nearest tile at the map border if the pixel is outside the map. */
    public Point nearestTile(int px, int py) {
        return new Point(Math.clamp(Math.floorDiv(px, tileSize), 0, map.width() - 1),
                Math.clamp(Math.floorDiv(py, tileSize), 0, map.height() - 1));
    }

    /**
     * The grid corner closest to a pixel, as a corner coordinate: corner (x, y) is the top left corner of
     * tile (x, y), so x is in [0, width] and y in [0, height].
     */
    public Point nearestCorner(int px, int py) {
        return new Point(Math.clamp(Math.round((float) px / tileSize), 0, map.width()),
                Math.clamp(Math.round((float) py / tileSize), 0, map.height()));
    }

    /** The tile border closest to a pixel, if the pixel is near enough (default pick distance) to one. */
    public Optional<TileSide> sideAt(int px, int py) {
        return sideAt(px, py, EDGE_PICK_DISTANCE);
    }

    /**
     * The border of the tile under a pixel that is closest to the pixel, if it is at most
     * {@code maxDistance} pixels away. Use {@link Integer#MAX_VALUE} to always get the nearest border.
     */
    public Optional<TileSide> sideAt(int px, int py, int maxDistance) {
        return tileAt(px, py).flatMap(tile -> {
            int lx = px - tile.x() * tileSize;
            int ly = py - tile.y() * tileSize;
            int[] distances = {ly, tileSize - lx, tileSize - ly, lx};
            Direction best = null;
            long bestDistance = (long) maxDistance + 1;
            for (int i = 0; i < 4; i++) {
                if (distances[i] < bestDistance) {
                    bestDistance = distances[i];
                    best = Direction.CARDINALS.get(i);
                }
            }
            return best == null ? Optional.empty() : Optional.of(new TileSide(tile, best));
        });
    }

    @Override
    public void draw(Graphics graphics) {
        val g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawReachable(g);
            drawTiles(g);
            drawEdges(g);
            drawHover(g);
            drawPath(g);
            drawMarker(g);
        } finally {
            g.dispose();
        }
    }

    /**
     * Terrain is drawn as objects: tiles of the same terrain that touch form one object, and only the outline
     * of the object is drawn in the terrain color ({@link #TERRAIN_WIDTH} px). Inside an object, and on free
     * terrain, only the neutral {@link #GRID_WIDTH} px grid is drawn. Large objects are filled with a light
     * transparent gray and have no grid inside, so they look solid and are not mistaken for rooms enclosed by
     * wall edges. Drawn as filled pixel rectangles so the lines stay crisp.
     */
    private void drawTiles(Graphics2D g) {
        g.setColor(GRID);
        for (int y = 0; y <= map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                if (!insideLargeObject(new Point(x, y - 1), new Point(x, y))) {
                    drawLine(g, new Point(x, y), Direction.N, GRID_WIDTH);
                }
            }
        }
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x <= map.width(); x++) {
                if (!insideLargeObject(new Point(x - 1, y), new Point(x, y))) {
                    drawLine(g, new Point(x, y), Direction.W, GRID_WIDTH);
                }
            }
        }
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                val p = new Point(x, y);
                if (map.terrain(p) == Terrain.LARGE_OBJECT) {
                    fillLargeObject(g, p);
                }
                if (map.terrain(p).color != null) {
                    drawObjectOutline(g, p);
                }
            }
        }
    }

    /**
     * Fills a large object tile, including the grid lines it shares with other tiles of the same object
     * (which are not drawn), so the object looks like one solid area.
     */
    private void fillLargeObject(Graphics2D g, Point p) {
        g.setColor(LARGE_OBJECT_FILL);
        int from = GRID_WIDTH;
        int to = tileSize - 1;
        val n = sameTerrain(p, Direction.N);
        val w = sameTerrain(p, Direction.W);
        fillLocal(g, p, w ? 0 : from, n ? 0 : from, to, to);
    }

    /**
     * Draws the part of the object outline that lies in tile p: a {@link #TERRAIN_WIDTH} px band just inside
     * the tile along every side where the neighbouring tile has other terrain (or is off the map). The grid
     * line itself stays neutral, so the outlines of two touching objects never overlap. Along the outline the
     * band also covers the grid lines inside the object, and inner (concave) corners are filled, so the
     * outline of a multi-tile object is one continuous line.
     * Pixel coordinates are local to the tile: 0 is the tile's own grid line, 1 to tileSize - 1 its inside.
     */
    private void drawObjectOutline(Graphics2D g, Point p) {
        g.setColor(map.terrain(p).color);
        int b = TERRAIN_WIDTH;
        int last = tileSize - 1;
        val n = sameTerrain(p, Direction.N);
        val e = sameTerrain(p, Direction.E);
        val s = sameTerrain(p, Direction.S);
        val w = sameTerrain(p, Direction.W);
        int startX = w ? 0 : 1;
        int startY = n ? 0 : 1;
        if (!n) {
            fillLocal(g, p, startX, 1, last, b);
        }
        if (!s) {
            fillLocal(g, p, startX, last - b + 1, last, last);
        }
        if (!w) {
            fillLocal(g, p, 1, startY, b, last);
        }
        if (!e) {
            fillLocal(g, p, last - b + 1, startY, last, last);
        }
        // concave corners: both sides continue, the diagonal neighbour does not
        if (n && w && !sameTerrain(p, Direction.NW)) {
            fillLocal(g, p, 0, 0, b, b);
        }
        if (n && e && !sameTerrain(p, Direction.NE)) {
            fillLocal(g, p, last - b + 1, 0, last, b);
        }
        if (s && w && !sameTerrain(p, Direction.SW)) {
            fillLocal(g, p, 0, last - b + 1, b, last);
        }
        if (s && e && !sameTerrain(p, Direction.SE)) {
            fillLocal(g, p, last - b + 1, last - b + 1, last, last);
        }
    }

    /** Whether the neighbour of p in direction d is on the map and has the same terrain as p. */
    private boolean sameTerrain(Point p, Direction d) {
        val neighbour = p.step(d);
        return map.inBounds(neighbour) && map.terrain(neighbour) == map.terrain(p);
    }

    /** Fills the pixels from (x1, y1) to (x2, y2), both inclusive, in coordinates local to tile p. */
    private void fillLocal(Graphics2D g, Point p, int x1, int y1, int x2, int y2) {
        g.fillRect(p.x() * tileSize + x1, p.y() * tileSize + y1, x2 - x1 + 1, y2 - y1 + 1);
    }

    /** Whether the border between two tiles lies inside a large object (both tiles on the map and large objects). */
    private boolean insideLargeObject(Point a, Point b) {
        return map.inBounds(a) && map.inBounds(b)
                && map.terrain(a) == Terrain.LARGE_OBJECT && map.terrain(b) == Terrain.LARGE_OBJECT;
    }

    /**
     * Draws one side of a tile as a line {@code width} pixels thick in the current color. Tile p may lie just
     * outside the map, so the lines on the bottom and right boundary can be drawn as N/W sides.
     * The line at pixel coordinate c covers pixels c to c + width - 1 and includes both corners.
     */
    private void drawLine(Graphics2D g, Point p, Direction side, int width) {
        int left = p.x() * tileSize;
        int top = p.y() * tileSize;
        int length = tileSize + width;
        switch (side) {
            case N -> g.fillRect(left, top, length, width);
            case S -> g.fillRect(left, top + tileSize, length, width);
            case W -> g.fillRect(left, top, width, length);
            case E -> g.fillRect(left + tileSize, top, width, length);
            default -> throw new IllegalArgumentException(side.name());
        }
    }

    private void drawReachable(Graphics2D g) {
        if (reachable == null) {
            return;
        }
        g.setColor(REACHABLE);
        for (val p : reachable.keySet()) {
            g.fillRect(p.x() * tileSize + GRID_WIDTH, p.y() * tileSize + GRID_WIDTH,
                    tileSize - GRID_WIDTH, tileSize - GRID_WIDTH);
        }
    }

    private void drawEdges(Graphics2D g) {
        g.setStroke(edgeStroke());
        Set<TileSide> drawnDoors = new HashSet<>();
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                val p = new Point(x, y);
                drawEdge(g, p, Direction.N, drawnDoors);
                drawEdge(g, p, Direction.W, drawnDoors);
                if (y == map.height() - 1) {
                    drawEdge(g, p, Direction.S, drawnDoors);
                }
                if (x == map.width() - 1) {
                    drawEdge(g, p, Direction.E, drawnDoors);
                }
            }
        }
    }

    /**
     * Draws the feature on one border. A door is drawn once as a whole (all its segments as one line, so an
     * open door has one gap in its middle); {@code drawnDoors} collects the segments already drawn.
     */
    private void drawEdge(Graphics2D g, Point p, Direction side, Set<TileSide> drawnDoors) {
        val edge = map.edge(p, side);
        if (edge.type() == EdgeType.NONE || drawnDoors.contains(new TileSide(p, side))) {
            return;
        }
        if (edge.isDoor()) {
            val door = map.door(p, side);
            drawnDoors.addAll(door);
            val first = borderLine(door.getFirst().tile(), door.getFirst().side());
            val last = borderLine(door.getLast().tile(), door.getLast().side());
            val open = door.stream().anyMatch(s -> map.edge(s.tile(), s.side()).open());
            paintEdgeLine(g, Edge.door(open), first[0], first[1], last[2], last[3]);
            return;
        }
        val l = borderLine(p, side);
        paintEdgeLine(g, edge, l[0], l[1], l[2], l[3]);
    }

    /** Pixel end points {x1, y1, x2, y2} of the given side of a tile. */
    private int[] borderLine(Point p, Direction side) {
        int left = p.x() * tileSize;
        int top = p.y() * tileSize;
        return switch (side) {
            case N -> new int[]{left, top, left + tileSize, top};
            case S -> new int[]{left, top + tileSize, left + tileSize, top + tileSize};
            case W -> new int[]{left, top, left, top + tileSize};
            case E -> new int[]{left + tileSize, top, left + tileSize, top + tileSize};
            default -> throw new IllegalArgumentException(side.name());
        };
    }

    /**
     * Paints an edge feature as a line between two points: walls solid magenta, closed doors solid blue,
     * open doors blue with a gap in the middle. Uses the current stroke. Also used for palette icons.
     */
    public static void paintEdgeLine(Graphics2D g, Edge edge, int x1, int y1, int x2, int y2) {
        switch (edge.type()) {
            case NONE -> {
            }
            case WALL -> {
                g.setColor(WALL_EDGE);
                g.drawLine(x1, y1, x2, y2);
            }
            case DOOR -> {
                g.setColor(DOOR_EDGE);
                if (!edge.open()) {
                    g.drawLine(x1, y1, x2, y2);
                } else {
                    // open door: only the door frame (outer thirds) is drawn, the middle is a gap
                    int dx = (x2 - x1) / 3;
                    int dy = (y2 - y1) / 3;
                    g.drawLine(x1, y1, x1 + dx, y1 + dy);
                    g.drawLine(x2 - dx, y2 - dy, x2, y2);
                }
            }
        }
    }

    /** Stroke used for walls and doors. */
    public static BasicStroke edgeStroke() {
        return new BasicStroke(EDGE_WIDTH, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER);
    }

    private void drawHover(Graphics2D g) {
        g.setColor(HOVER);
        if (hoverTiles != null) {
            for (val tile : hoverTiles) {
                g.fillRect(tile.x() * tileSize, tile.y() * tileSize, tileSize + GRID_WIDTH, tileSize + GRID_WIDTH);
            }
        }
        if (hoverSides != null) {
            g.setStroke(new BasicStroke(HOVER_EDGE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (val hoverSide : hoverSides) {
                val l = borderLine(hoverSide.tile(), hoverSide.side());
                g.drawLine(l[0], l[1], l[2], l[3]);
            }
        }
        if (hoverArea != null) {
            int left = hoverArea.minX() * tileSize;
            int top = hoverArea.minY() * tileSize;
            int w = hoverArea.width() * tileSize;
            int h = hoverArea.height() * tileSize;
            if (hoverAreaOutline) {
                g.setStroke(new BasicStroke(HOVER_EDGE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawRect(left, top, w, h);
            } else {
                g.fillRect(left, top, w + GRID_WIDTH, h + GRID_WIDTH);
            }
        }
    }

    private void drawPath(Graphics2D g) {
        if (path == null || path.steps().size() < 2) {
            return;
        }
        g.setColor(PATH);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        val steps = path.steps();
        for (int i = 1; i < steps.size(); i++) {
            val a = steps.get(i - 1);
            val b = steps.get(i);
            g.drawLine(center(a.x()), center(a.y()), center(b.x()), center(b.y()));
        }
        val end = path.end();
        g.drawString(String.valueOf(path.cost()), end.x() * tileSize + 3, end.y() * tileSize + tileSize - 4);
    }

    private void drawMarker(Graphics2D g) {
        if (marker == null) {
            return;
        }
        int r = tileSize / 3;
        g.setColor(PATH);
        g.fillOval(center(marker.x()) - r, center(marker.y()) - r, 2 * r, 2 * r);
    }

    private int center(int tileCoordinate) {
        return tileCoordinate * tileSize + tileSize / 2;
    }
}
