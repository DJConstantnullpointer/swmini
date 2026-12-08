package schonbi.swmini.commons.map.path;

import schonbi.swmini.commons.map.Point;

import java.util.List;

/**
 * A route across the map.
 *
 * @param steps all tiles from start to target, both included
 * @param cost  total movement cost
 */
public record Path(List<Point> steps, int cost) {

    public Path {
        steps = List.copyOf(steps);
    }

    public Point start() {
        return steps.getFirst();
    }

    public Point end() {
        return steps.getLast();
    }
}
