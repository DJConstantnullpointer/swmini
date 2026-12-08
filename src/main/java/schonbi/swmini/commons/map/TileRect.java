package schonbi.swmini.commons.map;

import java.util.ArrayList;
import java.util.List;

/**
 * Rectangle of tiles spanned by two corner tiles (both inclusive, in any order).
 */
public record TileRect(Point corner, Point oppositeCorner) {

    public int minX() {
        return Math.min(corner.x(), oppositeCorner.x());
    }

    public int maxX() {
        return Math.max(corner.x(), oppositeCorner.x());
    }

    public int minY() {
        return Math.min(corner.y(), oppositeCorner.y());
    }

    public int maxY() {
        return Math.max(corner.y(), oppositeCorner.y());
    }

    /** Width in tiles. */
    public int width() {
        return maxX() - minX() + 1;
    }

    /** Height in tiles. */
    public int height() {
        return maxY() - minY() + 1;
    }

    public boolean contains(Point p) {
        return p.x() >= minX() && p.x() <= maxX() && p.y() >= minY() && p.y() <= maxY();
    }

    /** All tiles of the rectangle, row by row. */
    public List<Point> points() {
        List<Point> points = new ArrayList<>(width() * height());
        for (int y = minY(); y <= maxY(); y++) {
            for (int x = minX(); x <= maxX(); x++) {
                points.add(new Point(x, y));
            }
        }
        return points;
    }
}
