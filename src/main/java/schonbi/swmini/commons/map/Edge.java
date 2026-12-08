package schonbi.swmini.commons.map;

import java.util.Objects;

/**
 * Feature on the border between two tiles (or between a tile and the map boundary).
 *
 * @param type what lies on the border
 * @param open only meaningful for doors
 */
public record Edge(EdgeType type, boolean open) {

    public static final Edge NONE = new Edge(EdgeType.NONE, false);
    public static final Edge WALL = new Edge(EdgeType.WALL, false);

    public Edge {
        Objects.requireNonNull(type);
        if (type != EdgeType.DOOR) {
            open = false;
        }
    }

    public static Edge door(boolean open) {
        return new Edge(EdgeType.DOOR, open);
    }

    public boolean isDoor() {
        return type == EdgeType.DOOR;
    }

    /** Walls and closed doors block movement. */
    public boolean blocks() {
        return type == EdgeType.WALL || (type == EdgeType.DOOR && !open);
    }
}
