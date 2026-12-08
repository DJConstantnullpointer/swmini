package schonbi.swmini.draw;

import schonbi.swmini.map.Direction;
import schonbi.swmini.map.Edge;
import schonbi.swmini.map.EdgeType;
import schonbi.swmini.map.GameMap;
import schonbi.swmini.map.Point;
import schonbi.swmini.map.path.Path;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Map;
import java.util.Optional;

/**
 * Draws a {@link GameMap}: terrain fill, grid outline per tile, walls and doors on borders,
 * plus optional debug overlays (reachable tiles, a path).
 */
public final class MapRenderer implements Drawable {

    /** A tile side, used to address a border by pixel position. */
    public record TileSide(Point tile, Direction side) {}

    private static final Color GRID = new Color(200, 200, 200);
    private static final Color WALL_EDGE = Color.MAGENTA;
    private static final Color DOOR_EDGE = Color.BLUE;
    private static final Color REACHABLE = new Color(0, 120, 255, 70);
    private static final Color PATH = Color.BLACK;
    private static final float EDGE_WIDTH = 4f;
    private static final int EDGE_PICK_DISTANCE = 5;

    private final GameMap map;
    private final int tileSize;
    private Map<Point, Integer> reachable;
    private Path path;
    private Point marker;

    public MapRenderer(GameMap map, int tileSize) {
        this.map = map;
        this.tileSize = tileSize;
    }

    public int pixelWidth() {
        return map.width() * tileSize + 1;
    }

    public int pixelHeight() {
        return map.height() * tileSize + 1;
    }

    public void setReachable(Map<Point, Integer> reachable) {
        this.reachable = reachable;
    }

    public void setPath(Path path) {
        this.path = path;
    }

    public void setMarker(Point marker) {
        this.marker = marker;
    }

    /** The tile under a pixel, if any. */
    public Optional<Point> tileAt(int px, int py) {
        var p = new Point(Math.floorDiv(px, tileSize), Math.floorDiv(py, tileSize));
        return map.inBounds(p) ? Optional.of(p) : Optional.empty();
    }

    /** The tile border closest to a pixel, if the pixel is near enough to one. */
    public Optional<TileSide> sideAt(int px, int py) {
        return tileAt(px, py).flatMap(tile -> {
            int lx = px - tile.x() * tileSize;
            int ly = py - tile.y() * tileSize;
            int[] distances = {ly, tileSize - lx, tileSize - ly, lx};
            Direction best = null;
            int bestDistance = EDGE_PICK_DISTANCE + 1;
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
        var g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawReachable(g);
            drawTiles(g);
            drawEdges(g);
            drawPath(g);
            drawMarker(g);
        } finally {
            g.dispose();
        }
    }

    /**
     * Tiles are not filled: every tile gets a neutral 1 px grid line, and tiles with a marked terrain
     * have their grid line drawn over in the terrain color, so each tile is recognizable by its edges.
     * Grid lines are shared, so where two marked tiles meet the one drawn later wins. Drawn without antialiasing
     * so the lines stay crisp single pixels.
     */
    private void drawTiles(Graphics2D g) {
        var antialiasing = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setStroke(new BasicStroke(1f));
        g.setColor(GRID);
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                g.drawRect(x * tileSize, y * tileSize, tileSize, tileSize);
            }
        }
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                var color = map.terrain(new Point(x, y)).color;
                if (color == null) {
                    continue;
                }
                g.setColor(color);
                g.drawRect(x * tileSize, y * tileSize, tileSize, tileSize);
            }
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antialiasing);
    }

    private void drawReachable(Graphics2D g) {
        if (reachable == null) {
            return;
        }
        g.setColor(REACHABLE);
        for (var p : reachable.keySet()) {
            g.fillRect(p.x() * tileSize + 1, p.y() * tileSize + 1, tileSize - 1, tileSize - 1);
        }
    }

    private void drawEdges(Graphics2D g) {
        g.setStroke(new BasicStroke(EDGE_WIDTH, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                var p = new Point(x, y);
                drawEdge(g, p, Direction.N);
                drawEdge(g, p, Direction.W);
                if (y == map.height() - 1) {
                    drawEdge(g, p, Direction.S);
                }
                if (x == map.width() - 1) {
                    drawEdge(g, p, Direction.E);
                }
            }
        }
    }

    private void drawEdge(Graphics2D g, Point p, Direction side) {
        Edge edge = map.edge(p, side);
        if (edge.type() == EdgeType.NONE) {
            return;
        }
        int left = p.x() * tileSize;
        int top = p.y() * tileSize;
        int x1, y1, x2, y2;
        switch (side) {
            case N -> { x1 = left; y1 = top; x2 = left + tileSize; y2 = top; }
            case S -> { x1 = left; y1 = top + tileSize; x2 = left + tileSize; y2 = top + tileSize; }
            case W -> { x1 = left; y1 = top; x2 = left; y2 = top + tileSize; }
            case E -> { x1 = left + tileSize; y1 = top; x2 = left + tileSize; y2 = top + tileSize; }
            default -> throw new IllegalArgumentException(side.name());
        }
        if (edge.type() == EdgeType.WALL) {
            g.setColor(WALL_EDGE);
            g.drawLine(x1, y1, x2, y2);
        } else if (!edge.open()) {
            g.setColor(DOOR_EDGE);
            g.drawLine(x1, y1, x2, y2);
        } else {
            // open door: only the door frame (outer thirds) is drawn, the middle is a gap
            g.setColor(DOOR_EDGE);
            int dx = (x2 - x1) / 3;
            int dy = (y2 - y1) / 3;
            g.drawLine(x1, y1, x1 + dx, y1 + dy);
            g.drawLine(x2 - dx, y2 - dy, x2, y2);
        }
    }

    private void drawPath(Graphics2D g) {
        if (path == null || path.steps().size() < 2) {
            return;
        }
        g.setColor(PATH);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        var steps = path.steps();
        for (int i = 1; i < steps.size(); i++) {
            var a = steps.get(i - 1);
            var b = steps.get(i);
            g.drawLine(center(a.x()), center(a.y()), center(b.x()), center(b.y()));
        }
        var end = path.end();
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
