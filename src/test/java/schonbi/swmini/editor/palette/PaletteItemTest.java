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
                {PaletteItem.WALL_TILE, Terrain.WALL},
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
        PaletteItem.DOOR_CLOSED.applyArea(map, area);
        map.setEdge(new Point(1, 1), E, Edge.WALL);
        map.setEdge(new Point(0, 0), N, Edge.WALL);
        map.setTerrain(new Point(3, 3), Terrain.WALL);

        assertTrue(PaletteItem.ERASER.applyArea(map, area));
        for (val p : area.points()) {
            assertEquals(Terrain.FREE, map.terrain(p));
            for (val side : List.of(N, E, S, W)) {
                assertEquals(Edge.NONE, map.edge(p, side), p + " " + side);
            }
        }
        assertEquals(Edge.WALL, map.edge(new Point(0, 0), N), "outside the area");
        assertEquals(Terrain.WALL, map.terrain(new Point(3, 3)), "outside the area");
        assertFalse(PaletteItem.ERASER.applyArea(map, area));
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
