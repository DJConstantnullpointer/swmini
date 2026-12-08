package schonbi.swmini.editor.palette;

import schonbi.swmini.commons.map.Direction;
import schonbi.swmini.commons.map.Point;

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
