package schonbi.swmini.map;

import java.util.List;

/**
 * The eight movement directions. Screen coordinates: y grows downwards, so N is dy = -1.
 */
public enum Direction {
    N(0, -1),
    NE(1, -1),
    E(1, 0),
    SE(1, 1),
    S(0, 1),
    SW(-1, 1),
    W(-1, 0),
    NW(-1, -1);

    /** The four sides of a tile, i.e. the directions an edge can lie in. */
    public static final List<Direction> CARDINALS = List.of(N, E, S, W);

    public final int dx;
    public final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public boolean isDiagonal() {
        return dx != 0 && dy != 0;
    }

    /** Diagonal movement costs double. */
    public int costMultiplier() {
        return isDiagonal() ? 2 : 1;
    }

    public Direction opposite() {
        return values()[(ordinal() + 4) % 8];
    }

    /** The horizontal part of this direction (E or W), or null for N/S. */
    public Direction horizontal() {
        return dx > 0 ? E : dx < 0 ? W : null;
    }

    /** The vertical part of this direction (N or S), or null for E/W. */
    public Direction vertical() {
        return dy > 0 ? S : dy < 0 ? N : null;
    }
}
