package schonbi.swmini.commons.data;

import lombok.val;
import org.junit.jupiter.api.Test;
import schonbi.swmini.commons.map.Edge;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.Terrain;
import schonbi.swmini.commons.map.TestMaps;

import static org.junit.jupiter.api.Assertions.*;
import static schonbi.swmini.commons.map.Direction.*;

class MapIOTest {

    @Test
    void roundTrip() {
        val map = TestMaps.of(
                ".ld.",
                "p#..",
                "..dl");
        map.setEdge(new Point(0, 0), N, Edge.WALL);
        map.setEdge(new Point(0, 2), E, Edge.door(false));
        map.setEdge(new Point(2, 1), W, Edge.door(true));
        map.setEdge(new Point(1, 1), S, Edge.WALL);
        // boundary edges on the bottom and right side
        map.setEdge(new Point(3, 2), E, Edge.WALL);
        map.setEdge(new Point(0, 2), S, Edge.door(true));

        assertEquals(map, MapIO.fromJson(MapIO.toJson(map)));
    }

    @Test
    void doorIsOpenIfAnySegmentIsStoredOpen() {
        val map = MapIO.fromJson("""
                {"width": 3, "height": 1, "tiles": ["..."],
                 "edges": [
                   {"x": 0, "y": 0, "side": "N", "type": "DOOR", "open": false},
                   {"x": 1, "y": 0, "side": "N", "type": "DOOR", "open": true},
                   {"x": 2, "y": 0, "side": "S", "type": "DOOR", "open": false}
                 ]}
                """);
        assertEquals(Edge.door(true), map.edge(new Point(0, 0), N));
        assertEquals(Edge.door(true), map.edge(new Point(1, 0), N));
        assertEquals(Edge.door(false), map.edge(new Point(2, 0), S), "a separate door keeps its state");
    }

    @Test
    void readsTilesAndNormalizesEdgeSides() {
        val map = MapIO.fromJson("""
                {"width": 3, "height": 2,
                 "tiles": ["..#", "lpd"],
                 "edges": [
                   {"x": 0, "y": 0, "side": "E", "type": "WALL"},
                   {"x": 1, "y": 0, "side": "S", "type": "DOOR", "open": true}
                 ]}
                """);
        assertEquals(Terrain.LARGE_OBJECT, map.terrain(new Point(2, 0)));
        assertEquals(Terrain.LOW_OBJECT, map.terrain(new Point(0, 1)));
        assertEquals(Terrain.PITFALL, map.terrain(new Point(1, 1)));
        assertEquals(Terrain.DIFFICULT, map.terrain(new Point(2, 1)));
        assertEquals(Edge.WALL, map.edge(new Point(1, 0), W));
        assertEquals(Edge.door(true), map.edge(new Point(1, 1), N));
    }

    @Test
    void rejectsInvalidMaps() {
        assertThrows(IllegalArgumentException.class,
                () -> MapIO.fromJson("{\"width\": 3, \"height\": 1, \"tiles\": [\"..\"]}"), "row too short");
        assertThrows(IllegalArgumentException.class,
                () -> MapIO.fromJson("{\"width\": 2, \"height\": 2, \"tiles\": [\"..\"]}"), "missing row");
        assertThrows(IllegalArgumentException.class,
                () -> MapIO.fromJson("{\"width\": 2, \"height\": 1, \"tiles\": [\".x\"]}"), "unknown terrain");
        assertThrows(IllegalArgumentException.class,
                () -> MapIO.fromJson("""
                        {"width": 1, "height": 1, "tiles": ["."],
                         "edges": [{"x": 4, "y": 0, "side": "N", "type": "WALL"}]}
                        """), "edge outside map");
        assertThrows(IllegalArgumentException.class,
                () -> MapIO.fromJson("""
                        {"width": 1, "height": 1, "tiles": ["."],
                         "edges": [{"x": 0, "y": 0, "side": "NE", "type": "WALL"}]}
                        """), "diagonal side");
    }
}
