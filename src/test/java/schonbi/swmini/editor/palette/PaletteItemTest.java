package schonbi.swmini.editor.palette;

import lombok.val;
import org.junit.jupiter.api.Test;
import schonbi.swmini.commons.draw.MapRenderer;
import schonbi.swmini.commons.map.Edge;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.Terrain;
import schonbi.swmini.commons.map.TileRect;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static schonbi.swmini.commons.map.Direction.*;

class PaletteItemTest {

    private static final int TILE = 24;
    private static final Point CENTER = new Point(1, 1);

    private static GameMap map() {
        return new GameMap(3, 3);
    }

    @Test
    void tileItemsSetTerrain() {
        val expected = new Object[][]{
                {PaletteItem.LOW_OBJECT, Terrain.LOW_OBJECT},
                {PaletteItem.DIFFICULT, Terrain.DIFFICULT},
                {PaletteItem.PITFALL, Terrain.PITFALL},
                {PaletteItem.LARGE_OBJECT, Terrain.LARGE_OBJECT},
        };
        for (val row : expected) {
            val map = map();
            assertTrue(((PaletteItem) row[0]).apply(map, EditTarget.tile(CENTER)));
            assertEquals(row[1], map.terrain(CENTER), row[0].toString());
        }
    }

    @Test
    void edgeItemsSetSharedBorder() {
        val expected = new Object[][]{
                {PaletteItem.WALL_EDGE, Edge.WALL},
                {PaletteItem.DOOR_CLOSED, Edge.door(false)},
                {PaletteItem.DOOR_OPEN, Edge.door(true)},
        };
        for (val row : expected) {
            val map = map();
            // walls ending at both corners of the border, so doors are allowed there
            map.setEdge(new Point(1, 0), E, Edge.WALL);
            map.setEdge(new Point(1, 2), E, Edge.WALL);
            assertTrue(((PaletteItem) row[0]).apply(map, new EditTarget(CENTER, E)));
            assertEquals(row[1], map.edge(CENTER, E), row[0].toString());
            assertEquals(row[1], map.edge(new Point(2, 1), W), "neighbour sees " + row[0]);
        }
    }

    @Test
    void applyReportsWhetherSomethingChanged() {
        val map = map();
        assertTrue(PaletteItem.PITFALL.apply(map, EditTarget.tile(CENTER)));
        assertFalse(PaletteItem.PITFALL.apply(map, EditTarget.tile(CENTER)));
        assertFalse(PaletteItem.ERASER.apply(map, new EditTarget(CENTER, N)), "nothing on that border");
    }

    @Test
    void eraserResetsTileAndBorder() {
        val map = map();
        map.setTerrain(CENTER, Terrain.DIFFICULT);
        map.setEdge(CENTER, S, Edge.door(false));

        assertTrue(PaletteItem.ERASER.apply(map, new EditTarget(CENTER, S)));
        assertEquals(Edge.NONE, map.edge(CENTER, S));
        assertEquals(Terrain.DIFFICULT, map.terrain(CENTER), "erasing a border keeps the terrain");

        assertTrue(PaletteItem.ERASER.apply(map, EditTarget.tile(CENTER)));
        assertEquals(Terrain.FREE, map.terrain(CENTER));
    }

    @Test
    void edgeItemNeedsBorderTarget() {
        assertThrows(NullPointerException.class, () -> PaletteItem.WALL_EDGE.apply(map(), EditTarget.tile(CENTER)));
    }

    @Test
    void areaFillsTiles() {
        val map = new GameMap(4, 4);
        assertTrue(PaletteItem.DIFFICULT.applyArea(map, new TileRect(new Point(2, 2), new Point(1, 1))));
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                val inside = x >= 1 && x <= 2 && y >= 1 && y <= 2;
                assertEquals(inside ? Terrain.DIFFICULT : Terrain.FREE, map.terrain(new Point(x, y)), x + "," + y);
            }
        }
        assertFalse(PaletteItem.DIFFICULT.applyArea(map, new TileRect(new Point(1, 1), new Point(2, 2))));
    }

    @Test
    void areaOutlinesWithBorderItems() {
        val map = new GameMap(4, 4);
        assertTrue(PaletteItem.WALL_EDGE.applyArea(map, new TileRect(new Point(1, 1), new Point(2, 2))));
        for (int i = 1; i <= 2; i++) {
            assertEquals(Edge.WALL, map.edge(new Point(i, 1), N));
            assertEquals(Edge.WALL, map.edge(new Point(i, 2), S));
            assertEquals(Edge.WALL, map.edge(new Point(1, i), W));
            assertEquals(Edge.WALL, map.edge(new Point(2, i), E));
        }
        assertEquals(Edge.NONE, map.edge(new Point(1, 1), E), "inner border stays free");
        assertEquals(Edge.NONE, map.edge(new Point(1, 1), S), "inner border stays free");
        assertEquals(Terrain.FREE, map.terrain(new Point(1, 1)), "terrain untouched");
    }

    @Test
    void areaEraserClearsTilesInnerBordersAndOutline() {
        val map = new GameMap(4, 4);
        val area = new TileRect(new Point(1, 1), new Point(2, 2));
        PaletteItem.PITFALL.applyArea(map, area);
        PaletteItem.WALL_EDGE.applyArea(map, area);
        map.setEdge(new Point(1, 1), E, Edge.door(false));
        map.setEdge(new Point(0, 0), N, Edge.WALL);
        map.setTerrain(new Point(3, 3), Terrain.LARGE_OBJECT);

        assertTrue(PaletteItem.ERASER.applyArea(map, area));
        for (val p : area.points()) {
            assertEquals(Terrain.FREE, map.terrain(p));
            for (val side : List.of(N, E, S, W)) {
                assertEquals(Edge.NONE, map.edge(p, side), p + " " + side);
            }
        }
        assertEquals(Edge.WALL, map.edge(new Point(0, 0), N), "outside the area");
        assertEquals(Terrain.LARGE_OBJECT, map.terrain(new Point(3, 3)), "outside the area");
        assertFalse(PaletteItem.ERASER.applyArea(map, area));
    }

    @Test
    void tileLine() {
        val renderer = new MapRenderer(new GameMap(5, 5), TILE);
        val targets = PaletteItem.PITFALL.lineTargets(renderer, TILE / 2, TILE / 2, 2 * TILE + TILE / 2, TILE / 2);
        assertEquals(List.of(EditTarget.tile(new Point(0, 0)), EditTarget.tile(new Point(1, 0)),
                EditTarget.tile(new Point(2, 0))), targets);
        // end outside the map is clamped to the last tile
        assertEquals(EditTarget.tile(new Point(4, 4)),
                PaletteItem.PITFALL.lineTargets(renderer, 1, 1, 100 * TILE, 100 * TILE).getLast());
    }

    @Test
    void borderLineFollowsTheStartGridLine() {
        val map = new GameMap(5, 5);
        val renderer = new MapRenderer(map, TILE);
        // starts near corner (1, 2), ends near corner (4, 3): mostly horizontal, so it stays on grid row 2
        val targets = PaletteItem.WALL_EDGE.lineTargets(renderer, TILE + 3, 2 * TILE + 2, 4 * TILE - 2, 3 * TILE - 5);
        assertEquals(3, targets.size());
        assertTrue(PaletteItem.WALL_EDGE.applyAll(map, targets));
        for (int x = 1; x <= 3; x++) {
            assertEquals(Edge.WALL, map.edge(new Point(x, 2), N));
        }
        assertEquals(Edge.NONE, map.edge(new Point(0, 2), N));
        assertEquals(Edge.NONE, map.edge(new Point(4, 2), N));
    }

    @Test
    void gridLineOnTheMapBoundary() {
        assertEquals(List.of(new EditTarget(new Point(0, 0), N), new EditTarget(new Point(1, 0), N)),
                PaletteItem.gridLine(new Point(2, 0), new Point(0, 0)));
        assertEquals(List.of(new EditTarget(new Point(0, 0), W)),
                PaletteItem.gridLine(new Point(0, 0), new Point(0, 1)));
        assertEquals(List.of(new EditTarget(new Point(2, 0), E), new EditTarget(new Point(2, 1), E)),
                PaletteItem.gridLine(new Point(3, 0), new Point(3, 2)));
        assertTrue(PaletteItem.gridLine(new Point(1, 1), new Point(1, 1)).isEmpty());
    }

    @Test
    void eraserLineDependsOnWhereItStarts() {
        val map = new GameMap(5, 5);
        val renderer = new MapRenderer(map, TILE);
        PaletteItem.WALL_EDGE.applyAll(map, PaletteItem.gridLine(new Point(0, 1), new Point(5, 1)));
        PaletteItem.LOW_OBJECT.applyArea(map, new TileRect(new Point(0, 0), new Point(4, 4)));

        // started next to the border, near corner (1, 1): erases borders only
        PaletteItem.ERASER.applyAll(map, PaletteItem.ERASER.lineTargets(renderer, TILE + 3, TILE + 2, 3 * TILE, TILE));
        assertEquals(Edge.WALL, map.edge(new Point(0, 1), N));
        assertEquals(Edge.NONE, map.edge(new Point(1, 1), N));
        assertEquals(Edge.NONE, map.edge(new Point(2, 1), N));
        assertEquals(Edge.WALL, map.edge(new Point(3, 1), N));
        assertEquals(Terrain.LOW_OBJECT, map.terrain(new Point(1, 1)));

        // started in a tile center: erases tiles only
        PaletteItem.ERASER.applyAll(map, PaletteItem.ERASER.lineTargets(renderer,
                TILE / 2, 3 * TILE + TILE / 2, 4 * TILE + TILE / 2, 3 * TILE + TILE / 2));
        for (int x = 0; x < 5; x++) {
            assertEquals(Terrain.FREE, map.terrain(new Point(x, 3)));
        }
        assertEquals(Edge.WALL, map.edge(new Point(4, 1), N));
    }

    @Test
    void doorsOnlyBetweenWallEnds() {
        val map = new GameMap(6, 3);
        // wall, gap of 3, wall along the top of row 1
        map.setEdge(new Point(0, 1), N, Edge.WALL);
        map.setEdge(new Point(4, 1), N, Edge.WALL);
        val gap = List.of(new EditTarget(new Point(1, 1), N), new EditTarget(new Point(2, 1), N),
                new EditTarget(new Point(3, 1), N));

        assertTrue(PaletteItem.DOOR_CLOSED.isRejected(map, gap.subList(0, 1)),
                "one segment does not reach the far wall");
        assertFalse(PaletteItem.DOOR_CLOSED.apply(map, gap.getFirst()));
        assertEquals(Edge.NONE, map.edge(new Point(1, 1), N));

        assertFalse(PaletteItem.DOOR_CLOSED.isRejected(map, gap));
        assertTrue(PaletteItem.DOOR_CLOSED.applyAll(map, gap));
        assertEquals(3, map.door(new Point(2, 1), N).size());

        assertTrue(PaletteItem.DOOR_OPEN.isRejected(map, List.of(new EditTarget(new Point(5, 2), S))), "in the open");
    }

    @Test
    void placingADoorSegmentSetsTheWholeDoor() {
        val map = new GameMap(6, 3);
        map.setEdge(new Point(0, 1), N, Edge.WALL);
        map.setEdge(new Point(4, 1), N, Edge.WALL);
        PaletteItem.DOOR_CLOSED.applyAll(map, PaletteItem.gridLine(new Point(1, 1), new Point(4, 1)));

        assertTrue(PaletteItem.DOOR_OPEN.apply(map, new EditTarget(new Point(2, 1), N)));
        for (int x = 1; x <= 3; x++) {
            assertEquals(Edge.door(true), map.edge(new Point(x, 1), N));
        }
        assertFalse(PaletteItem.DOOR_OPEN.apply(map, new EditTarget(new Point(3, 1), N)), "already open");
    }

    @Test
    void rectangleOfDoorsIsRejected() {
        val map = new GameMap(4, 4);
        val area = new TileRect(new Point(1, 1), new Point(2, 2));
        assertTrue(PaletteItem.DOOR_CLOSED.isRejected(map, PaletteItem.outline(area)));
        assertFalse(PaletteItem.DOOR_CLOSED.applyArea(map, area));
    }

    @Test
    void dropTargets() {
        val renderer = new MapRenderer(map(), TILE);
        // pixel in tile (1,1), 3 px from its right border, far from the others
        int px = 2 * TILE - 3;
        int py = TILE + TILE / 2;
        assertEquals(Optional.of(EditTarget.tile(CENTER)), PaletteItem.PITFALL.targetAt(renderer, px, py));
        assertEquals(Optional.of(new EditTarget(CENTER, E)), PaletteItem.DOOR_OPEN.targetAt(renderer, px, py));
        assertEquals(Optional.of(new EditTarget(CENTER, E)), PaletteItem.ERASER.targetAt(renderer, px, py));

        // tile center: edge items still pick the nearest border, the eraser targets the tile
        int cx = TILE + TILE / 2 - 2;
        int cy = TILE + TILE / 2;
        assertEquals(Optional.of(new EditTarget(CENTER, W)), PaletteItem.WALL_EDGE.targetAt(renderer, cx, cy));
        assertEquals(Optional.of(EditTarget.tile(CENTER)), PaletteItem.ERASER.targetAt(renderer, cx, cy));

        // outside the map
        assertTrue(PaletteItem.WALL_EDGE.targetAt(renderer, 10 * TILE, 10).isEmpty());
    }
}
