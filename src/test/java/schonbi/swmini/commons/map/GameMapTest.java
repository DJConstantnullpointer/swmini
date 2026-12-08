package schonbi.swmini.commons.map;

import lombok.val;
import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.*;
import static schonbi.swmini.commons.map.Direction.*;

class GameMapTest {

    private static final Point ORIGIN = new Point(0, 0);

    @Test
    void edgeIsSharedBetweenNeighbours() {
        val map = TestMaps.of("...", "...", "...");
        val center = new Point(1, 1);
        map.setEdge(center, E, Edge.WALL);
        map.setEdge(center, S, Edge.door(true));

        assertEquals(Edge.WALL, map.edge(new Point(2, 1), W));
        assertEquals(Edge.door(true), map.edge(new Point(1, 2), N));
        assertEquals(Edge.NONE, map.edge(center, N));
        assertEquals(Edge.NONE, map.edge(center, W));
    }

    @Test
    void edgesOnlyOnCardinalSides() {
        val map = TestMaps.of("..");
        assertThrows(IllegalArgumentException.class, () -> map.edge(ORIGIN, NE));
    }

    @Test
    void toggleDoor() {
        val map = TestMaps.of("..");
        assertFalse(map.toggleDoor(ORIGIN, E), "no door to toggle");

        map.setEdge(ORIGIN, E, Edge.door(false));
        assertFalse(map.canStep(ORIGIN, E));

        assertTrue(map.toggleDoor(ORIGIN, E));
        assertEquals(Edge.door(true), map.edge(new Point(1, 0), W));
        assertTrue(map.canStep(ORIGIN, E));

        assertTrue(map.toggleDoor(new Point(1, 0), W));
        assertFalse(map.canStep(ORIGIN, E));
    }

    @Test
    void orthogonalStepBlockedByWallAndClosedDoorOnly() {
        val map = TestMaps.of("..");
        assertTrue(map.canStep(ORIGIN, E));

        map.setEdge(ORIGIN, E, Edge.WALL);
        assertFalse(map.canStep(ORIGIN, E));
        assertFalse(map.canStep(new Point(1, 0), W));

        map.setEdge(ORIGIN, E, Edge.door(false));
        assertFalse(map.canStep(ORIGIN, E));

        map.setEdge(ORIGIN, E, Edge.door(true));
        assertTrue(map.canStep(ORIGIN, E));
    }

    @Test
    void cannotEnterWallTerrainOrLeaveMap() {
        val map = TestMaps.of(".#");
        assertFalse(map.canStep(ORIGIN, E));
        assertFalse(map.canStep(ORIGIN, W));
        assertFalse(map.canStep(ORIGIN, N));
    }

    @Test
    void diagonalBlockedByWallTileBeside() {
        var map = TestMaps.of(".#", "..");
        assertFalse(map.canStep(ORIGIN, SE));

        map = TestMaps.of("..", "#.");
        assertFalse(map.canStep(ORIGIN, SE));

        map = TestMaps.of("..", "..");
        assertTrue(map.canStep(ORIGIN, SE));
    }

    @Test
    void diagonalBlockedByAnyEdgeAtCrossedCorner() {
        val to = new Point(1, 1);
        // each of the four border segments meeting at the corner between (0,0) and (1,1)
        val blockers = new Object[][]{
                {ORIGIN, E}, {ORIGIN, S}, {to, N}, {to, W}
        };
        for (val blocker : blockers) {
            val map = TestMaps.of("..", "..");
            map.setEdge((Point) blocker[0], (Direction) blocker[1], Edge.WALL);
            assertFalse(map.canStep(ORIGIN, SE), "blocked by " + blocker[0] + " " + blocker[1]);
        }

        val map = TestMaps.of("..", "..");
        map.setEdge(to, E, Edge.WALL);
        map.setEdge(to, S, Edge.WALL);
        assertTrue(map.canStep(ORIGIN, SE), "edges away from the corner don't block");

        map.setEdge(ORIGIN, E, Edge.door(true));
        assertTrue(map.canStep(ORIGIN, SE), "open door doesn't block");
    }

    @Test
    void stepCostDoublesForTerrainAndDiagonal() {
        val map = TestMaps.of(".d", "lp");
        assertEquals(OptionalInt.of(2), map.stepCost(ORIGIN, E), "orthogonal onto difficult");
        assertEquals(OptionalInt.of(2), map.stepCost(ORIGIN, S), "orthogonal onto low object");
        assertEquals(OptionalInt.of(2), map.stepCost(ORIGIN, SE), "diagonal onto pitfall");
        assertEquals(OptionalInt.of(1), map.stepCost(new Point(1, 0), S), "orthogonal onto pitfall");
        assertEquals(OptionalInt.of(2), map.stepCost(new Point(1, 1), NW), "diagonal onto free");

        val difficult = TestMaps.of("..", ".d");
        assertEquals(OptionalInt.of(4), difficult.stepCost(ORIGIN, SE), "diagonal onto difficult");
        val low = TestMaps.of("..", ".l");
        assertEquals(OptionalInt.of(4), low.stepCost(ORIGIN, SE), "diagonal onto low object");
    }
}
