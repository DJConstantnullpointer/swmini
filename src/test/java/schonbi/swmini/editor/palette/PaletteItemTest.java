package schonbi.swmini.editor.palette;

import lombok.val;
import org.junit.jupiter.api.Test;
import schonbi.swmini.commons.draw.MapRenderer;
import schonbi.swmini.commons.map.Edge;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.Terrain;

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
