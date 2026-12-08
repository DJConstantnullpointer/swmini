package schonbi.swmini.commons.draw;

import lombok.val;
import org.junit.jupiter.api.Test;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Point;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static schonbi.swmini.commons.map.Direction.*;

class MapRendererTest {

    private static final int TILE = 24;
    private final MapRenderer renderer = new MapRenderer(new GameMap(3, 3), TILE);

    @Test
    void tileAt() {
        assertEquals(Optional.of(new Point(1, 2)), renderer.tileAt(TILE + 1, 2 * TILE + 5));
        assertTrue(renderer.tileAt(-1, 5).isEmpty());
        assertTrue(renderer.tileAt(3 * TILE, 5).isEmpty());
    }

    @Test
    void sideAtPicksNearestBorderWithinDistance() {
        val tile = new Point(1, 1);
        int left = TILE;
        int top = TILE;
        int mid = TILE / 2;
        assertEquals(Optional.of(new MapRenderer.TileSide(tile, N)), renderer.sideAt(left + mid, top + 2));
        assertEquals(Optional.of(new MapRenderer.TileSide(tile, E)), renderer.sideAt(left + TILE - 2, top + mid));
        assertEquals(Optional.of(new MapRenderer.TileSide(tile, S)), renderer.sideAt(left + mid, top + TILE - 1));
        assertEquals(Optional.of(new MapRenderer.TileSide(tile, W)), renderer.sideAt(left + 4, top + mid));
    }

    @Test
    void sideAtRespectsMaxDistance() {
        int x = TILE + 8;           // 8 px from the west border
        int y = TILE + TILE / 2;    // 12 px from north and south
        assertTrue(renderer.sideAt(x, y).isEmpty(), "default pick distance is 5 px");
        assertTrue(renderer.sideAt(x, y, 7).isEmpty());
        assertEquals(Optional.of(new MapRenderer.TileSide(new Point(1, 1), W)), renderer.sideAt(x, y, 8));
        assertEquals(Optional.of(new MapRenderer.TileSide(new Point(1, 1), W)),
                renderer.sideAt(x, y, Integer.MAX_VALUE));
    }
}
