package schonbi.swmini.commons.map.path;

import lombok.val;
import schonbi.swmini.commons.map.Direction;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Point;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * Shortest paths on a {@link GameMap}. Movement rules come from {@link GameMap#stepCost};
 * additionally a tile that cannot be passed through (pitfall) is never left again,
 * except when it is the starting tile.
 */
public final class Pathfinder {

    private record Node(Point point, int cost, int priority) {}

    private Pathfinder() {}

    /** A* search for the cheapest path from {@code from} to {@code to}. */
    public static Optional<Path> findPath(GameMap map, Point from, Point to) {
        if (!map.inBounds(from) || !map.inBounds(to)) {
            return Optional.empty();
        }
        val costs = new HashMap<Point, Integer>();
        val parents = new HashMap<Point, Point>();
        val open = new PriorityQueue<>(Comparator.comparingInt(Node::priority).thenComparingInt(Node::cost));
        costs.put(from, 0);
        open.add(new Node(from, 0, heuristic(from, to)));
        while (!open.isEmpty()) {
            val current = open.poll();
            if (current.cost() > costs.get(current.point())) {
                continue;
            }
            if (current.point().equals(to)) {
                return Optional.of(new Path(reconstruct(parents, to), current.cost()));
            }
            if (!canLeave(map, current.point(), from)) {
                continue;
            }
            for (val d : Direction.values()) {
                val stepCost = map.stepCost(current.point(), d);
                if (stepCost.isEmpty()) {
                    continue;
                }
                val next = current.point().step(d);
                val newCost = current.cost() + stepCost.getAsInt();
                if (newCost < costs.getOrDefault(next, Integer.MAX_VALUE)) {
                    costs.put(next, newCost);
                    parents.put(next, current.point());
                    open.add(new Node(next, newCost, newCost + heuristic(next, to)));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * All tiles reachable from {@code from} with a total cost of at most {@code budget},
     * mapped to their cheapest cost. Includes {@code from} itself with cost 0.
     */
    public static Map<Point, Integer> reachable(GameMap map, Point from, int budget) {
        val costs = new HashMap<Point, Integer>();
        if (!map.inBounds(from) || budget < 0) {
            return costs;
        }
        val open = new PriorityQueue<>(Comparator.comparingInt(Node::cost));
        costs.put(from, 0);
        open.add(new Node(from, 0, 0));
        while (!open.isEmpty()) {
            val current = open.poll();
            if (current.cost() > costs.get(current.point()) || !canLeave(map, current.point(), from)) {
                continue;
            }
            for (val d : Direction.values()) {
                val stepCost = map.stepCost(current.point(), d);
                if (stepCost.isEmpty()) {
                    continue;
                }
                val next = current.point().step(d);
                val newCost = current.cost() + stepCost.getAsInt();
                if (newCost <= budget && newCost < costs.getOrDefault(next, Integer.MAX_VALUE)) {
                    costs.put(next, newCost);
                    open.add(new Node(next, newCost, newCost));
                }
            }
        }
        return costs;
    }

    private static boolean canLeave(GameMap map, Point p, Point start) {
        return p.equals(start) || map.terrain(p).canPassThrough();
    }

    /**
     * Manhattan distance. Admissible: an orthogonal step covers 1 unit for at least cost 1,
     * a diagonal step covers 2 units for at least cost 2.
     */
    private static int heuristic(Point a, Point b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
    }

    private static ArrayList<Point> reconstruct(Map<Point, Point> parents, Point end) {
        val steps = new ArrayList<Point>();
        for (var p = end; p != null; p = parents.get(p)) {
            steps.add(p);
        }
        Collections.reverse(steps);
        return steps;
    }
}
