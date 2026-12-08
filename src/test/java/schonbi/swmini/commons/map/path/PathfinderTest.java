package schonbi.swmini.commons.map.path;

import lombok.val;
import org.junit.jupiter.api.Test;
import schonbi.swmini.commons.map.Edge;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.Terrain;
import schonbi.swmini.commons.map.TestMaps;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static schonbi.swmini.commons.map.Direction.E;

class PathfinderTest {

    private static Point p(int x, int y) {
        return new Point(x, y);
    }

    @Test
    void straightPath() {
        val map = TestMaps.of(".....");
        val path = Pathfinder.findPath(map, p(0, 0), p(4, 0)).orElseThrow();
        assertEquals(4, path.cost());
        assertEquals(List.of(p(0, 0), p(1, 0), p(2, 0), p(3, 0), p(4, 0)), path.steps());
    }

    @Test
    void startEqualsTarget() {
        val map = TestMaps.of("..");
        val path = Pathfinder.findPath(map, p(0, 0), p(0, 0)).orElseThrow();
        assertEquals(0, path.cost());
        assertEquals(List.of(p(0, 0)), path.steps());
    }

    @Test
    void lowObjectAndDifficultTerrainDoubleCost() {
        assertEquals(3, Pathfinder.findPath(TestMaps.of(".d."), p(0, 0), p(2, 0)).orElseThrow().cost());
        assertEquals(3, Pathfinder.findPath(TestMaps.of(".l."), p(0, 0), p(2, 0)).orElseThrow().cost());
    }

    @Test
    void diagonalCostsDouble() {
        // diagonal (2) and two orthogonal steps (1 + 1) cost the same
        assertEquals(2, Pathfinder.findPath(TestMaps.of("..", ".."), p(0, 0), p(1, 1)).orElseThrow().cost());
        // diagonal onto difficult costs 4, going around via (1,0) costs 1 + 2 = 3
        assertEquals(3, Pathfinder.findPath(TestMaps.of("..", ".d"), p(0, 0), p(1, 1)).orElseThrow().cost());
    }

    @Test
    void routesAroundWallsWithoutCuttingCorners() {
        val map = TestMaps.of(
                ".#.",
                ".#.",
                "...");
        val path = Pathfinder.findPath(map, p(0, 0), p(2, 0)).orElseThrow();
        // diagonals next to the wall tile are not allowed, so: down 2, right 2, up 2
        assertEquals(6, path.cost());
        assertTrue(path.steps().stream().noneMatch(s -> map.terrain(s) == Terrain.LARGE_OBJECT));
    }

    @Test
    void closedDoorBlocksAndOpeningItShortensThePath() {
        val map = TestMaps.of("..", "..");
        map.setEdge(p(0, 0), E, Edge.WALL);
        map.setEdge(p(0, 1), E, Edge.door(false));
        assertTrue(Pathfinder.findPath(map, p(0, 0), p(1, 0)).isEmpty());

        map.toggleDoor(p(0, 1), E);
        val path = Pathfinder.findPath(map, p(0, 0), p(1, 0)).orElseThrow();
        // down, through the open door, up; diagonals touch the wall corner
        assertEquals(3, path.cost());
        assertEquals(List.of(p(0, 0), p(0, 1), p(1, 1), p(1, 0)), path.steps());
    }

    @Test
    void pitfallCanBeTargetButNotPassedThrough() {
        val map = TestMaps.of(".p.");
        assertEquals(1, Pathfinder.findPath(map, p(0, 0), p(1, 0)).orElseThrow().cost());
        assertTrue(Pathfinder.findPath(map, p(0, 0), p(2, 0)).isEmpty());
        assertEquals(Set.of(p(0, 0), p(1, 0)), Pathfinder.reachable(map, p(0, 0), 10).keySet());
    }

    @Test
    void pitfallAvoidedWhenDetourExists() {
        val map = TestMaps.of(
                ".p.",
                "...");
        val path = Pathfinder.findPath(map, p(0, 0), p(2, 0)).orElseThrow();
        assertFalse(path.steps().contains(p(1, 0)));
        assertEquals(4, path.cost());
    }

    @Test
    void canLeaveStartingPitfall() {
        val map = TestMaps.of(".p.");
        assertEquals(1, Pathfinder.findPath(map, p(1, 0), p(2, 0)).orElseThrow().cost());
    }

    @Test
    void unreachableTargets() {
        assertTrue(Pathfinder.findPath(TestMaps.of("..#"), p(0, 0), p(2, 0)).isEmpty(), "wall tile");
        assertTrue(Pathfinder.findPath(TestMaps.of(".#."), p(0, 0), p(2, 0)).isEmpty(), "walled off");
        assertTrue(Pathfinder.findPath(TestMaps.of(".."), p(0, 0), p(5, 0)).isEmpty(), "outside map");
    }

    @Test
    void reachableRespectsBudget() {
        val map = TestMaps.of("..d..");
        val reachable = Pathfinder.reachable(map, p(0, 0), 3);
        assertEquals(Set.of(p(0, 0), p(1, 0), p(2, 0)), reachable.keySet());
        assertEquals(0, reachable.get(p(0, 0)));
        assertEquals(3, reachable.get(p(2, 0)));
    }
}
