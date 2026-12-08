package schonbi.swmini.map;

import java.util.Arrays;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Rectangular grid of tiles. Each tile has a {@link Terrain}; each border between tiles
 * (including the map boundary) may carry an {@link Edge} feature such as a wall or a door.
 * <p>
 * Every border is stored exactly once, so both neighbouring tiles always agree on it:
 * {@code hEdges[y][x]} is the top border of tile (x, y), {@code vEdges[y][x]} its left border.
 */
public final class GameMap {

    private final int width;
    private final int height;
    private final Terrain[][] tiles;
    private final Edge[][] hEdges;
    private final Edge[][] vEdges;

    /** Creates a map of the given size filled with free tiles and no edge features. */
    public GameMap(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Map size must be positive: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.tiles = new Terrain[height][width];
        this.hEdges = new Edge[height + 1][width];
        this.vEdges = new Edge[height][width + 1];
        for (var row : tiles) {
            Arrays.fill(row, Terrain.FREE);
        }
        for (var row : hEdges) {
            Arrays.fill(row, Edge.NONE);
        }
        for (var row : vEdges) {
            Arrays.fill(row, Edge.NONE);
        }
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean inBounds(Point p) {
        return p.x() >= 0 && p.y() >= 0 && p.x() < width && p.y() < height;
    }

    public Terrain terrain(Point p) {
        checkBounds(p);
        return tiles[p.y()][p.x()];
    }

    public void setTerrain(Point p, Terrain terrain) {
        checkBounds(p);
        tiles[p.y()][p.x()] = Objects.requireNonNull(terrain);
    }

    /** The edge on the given side (N, E, S or W) of tile p. */
    public Edge edge(Point p, Direction side) {
        checkBounds(p);
        return switch (side) {
            case N -> hEdges[p.y()][p.x()];
            case S -> hEdges[p.y() + 1][p.x()];
            case W -> vEdges[p.y()][p.x()];
            case E -> vEdges[p.y()][p.x() + 1];
            default -> throw new IllegalArgumentException("Edges only exist on N/E/S/W sides, not " + side);
        };
    }

    /** Sets the edge on the given side (N, E, S or W) of tile p. This is also the opposite side of the neighbour. */
    public void setEdge(Point p, Direction side, Edge edge) {
        checkBounds(p);
        Objects.requireNonNull(edge);
        switch (side) {
            case N -> hEdges[p.y()][p.x()] = edge;
            case S -> hEdges[p.y() + 1][p.x()] = edge;
            case W -> vEdges[p.y()][p.x()] = edge;
            case E -> vEdges[p.y()][p.x() + 1] = edge;
            default -> throw new IllegalArgumentException("Edges only exist on N/E/S/W sides, not " + side);
        }
    }

    /**
     * Opens a closed door or closes an open one.
     *
     * @return true if there was a door on that side, false if nothing changed
     */
    public boolean toggleDoor(Point p, Direction side) {
        var edge = edge(p, side);
        if (!edge.isDoor()) {
            return false;
        }
        setEdge(p, side, Edge.door(!edge.open()));
        return true;
    }

    /**
     * Whether a character standing on {@code from} may step one tile in direction {@code d}.
     * <ul>
     *     <li>the target must be on the map and of passable terrain;</li>
     *     <li>an orthogonal step is blocked by a wall or closed door on the crossed border;</li>
     *     <li>a diagonal step is blocked if either tile it cuts past is a wall tile, or if any of the
     *     four border segments meeting at the crossed corner blocks.</li>
     * </ul>
     * This does not apply the pitfall rule (a pitfall cannot be left); that is up to the pathfinder.
     */
    public boolean canStep(Point from, Direction d) {
        var to = from.step(d);
        if (!inBounds(from) || !inBounds(to) || !terrain(to).passable) {
            return false;
        }
        if (!d.isDiagonal()) {
            return !edge(from, d).blocks();
        }
        var h = d.horizontal();
        var v = d.vertical();
        var sideH = from.step(h);
        var sideV = from.step(v);
        if (terrain(sideH) == Terrain.WALL || terrain(sideV) == Terrain.WALL) {
            return false;
        }
        return !edge(from, h).blocks()
                && !edge(from, v).blocks()
                && !edge(to, h.opposite()).blocks()
                && !edge(to, v.opposite()).blocks();
    }

    /**
     * Cost of stepping from {@code from} in direction {@code d}: terrain cost of the entered tile,
     * doubled for diagonal steps. Empty if the step is not possible.
     */
    public OptionalInt stepCost(Point from, Direction d) {
        if (!canStep(from, d)) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(terrain(from.step(d)).cost * d.costMultiplier());
    }

    private void checkBounds(Point p) {
        if (!inBounds(p)) {
            throw new IndexOutOfBoundsException("Point " + p + " outside of " + width + "x" + height + " map");
        }
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof GameMap other
                && width == other.width
                && height == other.height
                && Arrays.deepEquals(tiles, other.tiles)
                && Arrays.deepEquals(hEdges, other.hEdges)
                && Arrays.deepEquals(vEdges, other.vEdges);
    }

    @Override
    public int hashCode() {
        return Objects.hash(width, height, Arrays.deepHashCode(tiles),
                Arrays.deepHashCode(hEdges), Arrays.deepHashCode(vEdges));
    }
}
