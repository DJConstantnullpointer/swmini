package schonbi.swmini.map;

import java.awt.Color;

/**
 * Terrain of a single tile.
 */
public enum Terrain {
    FREE('.', Color.WHITE, 1, true),
    LOW_OBJECT('l', Color.GREEN, 2, true),
    DIFFICULT('d', Color.YELLOW, 2, true),
    PITFALL('p', Color.GRAY, 1, true),
    WALL('#', Color.RED, 0, false);

    public final char code;
    public final Color color;
    /** Cost of entering this tile with an orthogonal step. Meaningless if not passable. */
    public final int cost;
    /** Whether a character may enter this tile at all. */
    public final boolean passable;

    Terrain(char code, Color color, int cost, boolean passable) {
        this.code = code;
        this.color = color;
        this.cost = cost;
        this.passable = passable;
    }

    /**
     * Whether a character may continue moving after entering this tile.
     * A pitfall may be entered, but only as the last tile of a move.
     */
    public boolean canPassThrough() {
        return passable && this != PITFALL;
    }

    public static Terrain fromCode(char code) {
        for (var terrain : values()) {
            if (terrain.code == code) {
                return terrain;
            }
        }
        throw new IllegalArgumentException("Unknown terrain code '" + code + "'");
    }
}
