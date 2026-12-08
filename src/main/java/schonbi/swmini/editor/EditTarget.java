package schonbi.swmini.editor;

import schonbi.swmini.map.Direction;
import schonbi.swmini.map.Point;

/**
 * What a palette item is applied to: a whole tile ({@code side == null}) or one border of a tile.
 */
public record EditTarget(Point tile, Direction side) {

    public static EditTarget tile(Point tile) {
        return new EditTarget(tile, null);
    }

    public boolean isBorder() {
        return side != null;
    }
}
