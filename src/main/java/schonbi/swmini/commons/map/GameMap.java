package schonbi.swmini.commons.map;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.val;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Rectangular grid of tiles. Each tile has a {@link Terrain}; each border between tiles
 * (including the map boundary) may carry an {@link Edge} feature such as a wall or a door.
 * <p>
 * Every border is stored exactly once, so both neighbouring tiles always agree on it:
 * {@code hEdges[y][x]} is the top border of tile (x, y), {@code vEdges[y][x]} its left border.
 * <p>
 * Door segments next to each other on the same grid line form one door. Every door segment stores its own
 * open flag, but the methods that work on doors ({@link #placeDoors}, {@link #toggleDoor},
 * {@link #normalizeDoors}) keep all segments of a door in the same state.
 */
@EqualsAndHashCode
public final class GameMap {

    @Getter
    @Accessors(fluent = true)
    private final int width;
    @Getter
    @Accessors(fluent = true)
    private final int height;
    private final Terrain[][] tiles;
    private final Edge[][] hEdges;
    private final Edge[][] vEdges;

    /**
     * One border segment in storage coordinates: a horizontal segment (x, y) is {@code hEdges[y][x]}, running
     * from grid corner (x, y) to (x + 1, y); a vertical one is {@code vEdges[y][x]}, from (x, y) to (x, y + 1).
     */
    private record Segment(boolean horizontal, int x, int y) {

        /** The next segment on the same grid line, towards higher (+1) or lower (-1) coordinates. */
        Segment along(int step) {
            return horizontal ? new Segment(true, x + step, y) : new Segment(false, x, y + step);
        }

        /** The grid corner at the start (lower coordinates) of this segment. */
        Point startCorner() {
            return new Point(x, y);
        }

        /** The grid corner at the end (higher coordinates) of this segment. */
        Point endCorner() {
            return horizontal ? new Point(x + 1, y) : new Point(x, y + 1);
        }
    }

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
        for (val row : tiles) {
            Arrays.fill(row, Terrain.FREE);
        }
        for (val row : hEdges) {
            Arrays.fill(row, Edge.NONE);
        }
        for (val row : vEdges) {
            Arrays.fill(row, Edge.NONE);
        }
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

    /** A deep copy of this map. */
    public GameMap copy() {
        val copy = new GameMap(width, height);
        for (int y = 0; y < height; y++) {
            System.arraycopy(tiles[y], 0, copy.tiles[y], 0, width);
            System.arraycopy(vEdges[y], 0, copy.vEdges[y], 0, width + 1);
        }
        for (int y = 0; y <= height; y++) {
            System.arraycopy(hEdges[y], 0, copy.hEdges[y], 0, width);
        }
        return copy;
    }

    // ---- doors ----

    /**
     * Opens the door on that side if it is closed, or closes it if it is open. The whole door (all door
     * segments next to it on the same grid line) opens or closes together.
     *
     * @return true if there was a door on that side, false if nothing changed
     */
    public boolean toggleDoor(Point p, Direction side) {
        val segment = segment(p, side);
        if (!get(segment).isDoor()) {
            return false;
        }
        val run = doorRun(segment);
        val open = !anyOpen(run);
        run.forEach(s -> set(s, Edge.door(open)));
        return true;
    }

    /**
     * All segments of the door that the given border belongs to, ordered along the grid line (left to right or
     * top to bottom). Empty if the border is not a door.
     */
    public List<TileSide> door(Point p, Direction side) {
        val segment = segment(p, side);
        if (!get(segment).isDoor()) {
            return List.of();
        }
        return doorRun(segment).stream().map(this::tileSide).toList();
    }

    /**
     * Places door segments, as one edit. Afterwards every door that got a new segment must lie between the ends
     * of two wall edges: at both of its end corners a wall edge must meet. Segments that would make a door that
     * does not are not placed (the border keeps what it had). Each door that got new segments is set to
     * {@code open} as a whole, including segments it had before.
     *
     * @return true if the map changed
     */
    public boolean placeDoors(List<TileSide> borders, boolean open) {
        val door = Edge.door(open);
        Map<Segment, Edge> previous = new LinkedHashMap<>();
        for (val border : borders) {
            val segment = segment(border.tile(), border.side());
            previous.putIfAbsent(segment, get(segment));
            set(segment, door);
        }
        boolean changed = false;
        Set<Segment> checked = new HashSet<>();
        for (val segment : previous.keySet()) {
            if (checked.contains(segment) || !get(segment).isDoor()) {
                continue;
            }
            val run = doorRun(segment);
            checked.addAll(run);
            if (!hasWallEnds(run)) {
                for (val s : run) {
                    if (previous.containsKey(s)) {
                        set(s, previous.get(s));
                    }
                }
                continue;
            }
            for (val s : run) {
                val before = previous.getOrDefault(s, get(s));
                changed |= !before.equals(door);
                set(s, door);
            }
        }
        return changed;
    }

    /**
     * Whether {@link #placeDoors} would place all the given segments, i.e. none is rejected because its door
     * would not lie between two wall ends. Does not change this map.
     */
    public boolean canPlaceDoors(List<TileSide> borders) {
        val trial = copy();
        trial.placeDoors(borders, false);
        return borders.stream().allMatch(b -> trial.edge(b.tile(), b.side()).isDoor());
    }

    /**
     * Makes every door consistent: if any segment of a door is open, the whole door is open.
     * Used after loading a map whose door segments were stored with different states.
     */
    public void normalizeDoors() {
        Set<Segment> checked = new HashSet<>();
        for (val segment : allSegments()) {
            if (checked.contains(segment) || !get(segment).isDoor()) {
                continue;
            }
            val run = doorRun(segment);
            checked.addAll(run);
            val door = Edge.door(anyOpen(run));
            run.forEach(s -> set(s, door));
        }
    }

    private List<Segment> doorRun(Segment segment) {
        var first = segment;
        while (isDoor(first.along(-1))) {
            first = first.along(-1);
        }
        List<Segment> run = new ArrayList<>();
        for (var s = first; isDoor(s); s = s.along(1)) {
            run.add(s);
        }
        return run;
    }

    private boolean anyOpen(List<Segment> run) {
        return run.stream().anyMatch(s -> get(s).open());
    }

    private boolean hasWallEnds(List<Segment> run) {
        return wallMeetsAt(run.getFirst().startCorner()) && wallMeetsAt(run.getLast().endCorner());
    }

    /** Whether one of the (up to four) border segments meeting at a grid corner is a wall. */
    private boolean wallMeetsAt(Point corner) {
        int x = corner.x();
        int y = corner.y();
        return isWall(new Segment(true, x - 1, y)) || isWall(new Segment(true, x, y))
                || isWall(new Segment(false, x, y - 1)) || isWall(new Segment(false, x, y));
    }

    private boolean isDoor(Segment s) {
        return exists(s) && get(s).isDoor();
    }

    private boolean isWall(Segment s) {
        return exists(s) && get(s).type() == EdgeType.WALL;
    }

    private boolean exists(Segment s) {
        return s.horizontal()
                ? s.x() >= 0 && s.x() < width && s.y() >= 0 && s.y() <= height
                : s.x() >= 0 && s.x() <= width && s.y() >= 0 && s.y() < height;
    }

    private Edge get(Segment s) {
        return s.horizontal() ? hEdges[s.y()][s.x()] : vEdges[s.y()][s.x()];
    }

    private void set(Segment s, Edge edge) {
        if (s.horizontal()) {
            hEdges[s.y()][s.x()] = edge;
        } else {
            vEdges[s.y()][s.x()] = edge;
        }
    }

    private Segment segment(Point p, Direction side) {
        checkBounds(p);
        return switch (side) {
            case N -> new Segment(true, p.x(), p.y());
            case S -> new Segment(true, p.x(), p.y() + 1);
            case W -> new Segment(false, p.x(), p.y());
            case E -> new Segment(false, p.x() + 1, p.y());
            default -> throw new IllegalArgumentException("Edges only exist on N/E/S/W sides, not " + side);
        };
    }

    /** The segment as seen from a tile on the map: its N/W side, or S/E on the bottom/right boundary. */
    private TileSide tileSide(Segment s) {
        if (s.horizontal()) {
            return s.y() < height
                    ? new TileSide(new Point(s.x(), s.y()), Direction.N)
                    : new TileSide(new Point(s.x(), s.y() - 1), Direction.S);
        }
        return s.x() < width
                ? new TileSide(new Point(s.x(), s.y()), Direction.W)
                : new TileSide(new Point(s.x() - 1, s.y()), Direction.E);
    }

    private List<Segment> allSegments() {
        List<Segment> all = new ArrayList<>();
        for (int y = 0; y <= height; y++) {
            for (int x = 0; x < width; x++) {
                all.add(new Segment(true, x, y));
            }
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x <= width; x++) {
                all.add(new Segment(false, x, y));
            }
        }
        return all;
    }

    // ---- movement ----

    /**
     * Whether a character standing on {@code from} may step one tile in direction {@code d}.
     * <ul>
     *     <li>the target must be on the map and of passable terrain;</li>
     *     <li>an orthogonal step is blocked by a wall or closed door on the crossed border;</li>
     *     <li>a diagonal step is blocked if either tile it cuts past is impassable (a large object), or if any of the
     *     four border segments meeting at the crossed corner blocks.</li>
     * </ul>
     * This does not apply the pitfall rule (a pitfall cannot be left); that is up to the pathfinder.
     */
    public boolean canStep(Point from, Direction d) {
        val to = from.step(d);
        if (!inBounds(from) || !inBounds(to) || !terrain(to).passable) {
            return false;
        }
        if (!d.isDiagonal()) {
            return !edge(from, d).blocks();
        }
        val h = d.horizontal();
        val v = d.vertical();
        val sideH = from.step(h);
        val sideV = from.step(v);
        if (!terrain(sideH).passable || !terrain(sideV).passable) {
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
}
