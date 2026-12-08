package schonbi.swmini.commons.map;

import lombok.val;
import org.junit.jupiter.api.Test;

import java.util.List;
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

    @Test
    void doorSegmentsInLineFormOneDoor() {
        val map = new GameMap(5, 3);
        for (int x = 1; x <= 3; x++) {
            map.setEdge(new Point(x, 1), N, Edge.door(false));
        }
        map.setEdge(new Point(1, 1), W, Edge.door(false)); // perpendicular: a separate door

        assertEquals(List.of(new TileSide(new Point(1, 1), N), new TileSide(new Point(2, 1), N),
                new TileSide(new Point(3, 1), N)), map.door(new Point(2, 0), S));
        assertEquals(1, map.door(new Point(0, 1), E).size());
        assertTrue(map.door(ORIGIN, N).isEmpty());

        assertTrue(map.toggleDoor(new Point(3, 1), N));
        for (int x = 1; x <= 3; x++) {
            assertTrue(map.edge(new Point(x, 1), N).open(), "whole door opens");
        }
        assertFalse(map.edge(new Point(1, 1), W).open(), "other door untouched");
    }

    @Test
    void doorsNeedWallEndsAtBothCorners() {
        val map = new GameMap(5, 3);
        map.setEdge(new Point(0, 1), N, Edge.WALL);           // collinear wall at the left end
        map.setEdge(new Point(3, 0), W, Edge.WALL);           // perpendicular wall at the right end
        val door = List.of(new TileSide(new Point(1, 1), N), new TileSide(new Point(2, 1), N));

        assertFalse(map.canPlaceDoors(door.subList(0, 1)));
        assertTrue(map.canPlaceDoors(door));
        assertTrue(map.placeDoors(door));
        assertEquals(Edge.door(false), map.edge(new Point(2, 0), S), "placed closed");

        val lone = List.of(new TileSide(new Point(4, 2), S));
        assertFalse(map.placeDoors(lone));
        assertEquals(Edge.NONE, map.edge(new Point(4, 2), S));
    }

    @Test
    void rejectedDoorSegmentsKeepWhatWasThere() {
        val map = new GameMap(5, 3);
        map.setEdge(new Point(2, 1), N, Edge.WALL);
        assertFalse(map.placeDoors(List.of(new TileSide(new Point(2, 1), N))));
        assertEquals(Edge.WALL, map.edge(new Point(2, 1), N));
    }

    @Test
    void extendingAnOpenedDoorClosesIt() {
        val map = new GameMap(5, 3);
        map.setEdge(new Point(0, 1), N, Edge.WALL);
        map.setEdge(new Point(4, 1), N, Edge.WALL);
        val left = List.of(new TileSide(new Point(1, 1), N), new TileSide(new Point(2, 1), N));
        map.setEdge(new Point(3, 1), N, Edge.WALL);
        assertTrue(map.placeDoors(left));
        map.toggleDoor(new Point(1, 1), N);
        map.setEdge(new Point(3, 1), N, Edge.NONE);

        assertTrue(map.placeDoors(List.of(new TileSide(new Point(3, 1), N))));
        for (int x = 1; x <= 3; x++) {
            assertEquals(Edge.door(false), map.edge(new Point(x, 1), N));
        }
    }

    @Test
    void largeObjectsBlockDiagonalSteps() {
        val map = TestMaps.of(
                ".#",
                "..");
        assertFalse(map.canStep(new Point(0, 0), E));
        assertFalse(map.canStep(new Point(0, 1), NE));
        assertFalse(map.canStep(new Point(0, 0), SE), "cuts past the large object");
    }

    @Test
    void copyIsDeep() {
        val map = new GameMap(2, 2);
        val copy = map.copy();
        assertEquals(map, copy);
        copy.setTerrain(ORIGIN, Terrain.PITFALL);
        copy.setEdge(ORIGIN, E, Edge.WALL);
        assertEquals(Terrain.FREE, map.terrain(ORIGIN));
        assertEquals(Edge.NONE, map.edge(ORIGIN, E));
    }
}
