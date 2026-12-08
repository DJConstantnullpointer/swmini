package schonbi.swmini.commons.map;

import java.util.ArrayList;
import java.util.List;

/**
 * Straight lines of tiles.
 */
public final class TileLine {

    private TileLine() {
    }

    /**
     * The tiles of a straight line from one tile to another, both included (Bresenham). Consecutive tiles
     * touch at least diagonally, so a line of wall tiles cannot be crossed, since a diagonal step past
     * two wall tiles is blocked.
     */
    public static List<Point> between(Point from, Point to) {
        List<Point> points = new ArrayList<>();
        int x = from.x();
        int y = from.y();
        int dx = Math.abs(to.x() - x);
        int dy = -Math.abs(to.y() - y);
        int sx = Integer.signum(to.x() - x);
        int sy = Integer.signum(to.y() - y);
        int error = dx + dy;
        while (true) {
            points.add(new Point(x, y));
            if (x == to.x() && y == to.y()) {
                return points;
            }
            int e2 = 2 * error;
            if (e2 >= dy) {
                error += dy;
                x += sx;
            }
            if (e2 <= dx) {
                error += dx;
                y += sy;
            }
        }
    }
}
