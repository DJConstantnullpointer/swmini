package schonbi.swmini.commons.map;

import lombok.val;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TileRectTest {

    @Test
    void cornersInAnyOrder() {
        val rect = new TileRect(new Point(4, 1), new Point(2, 3));
        assertEquals(2, rect.minX());
        assertEquals(4, rect.maxX());
        assertEquals(1, rect.minY());
        assertEquals(3, rect.maxY());
        assertEquals(3, rect.width());
        assertEquals(3, rect.height());
    }

    @Test
    void pointsRowByRow() {
        val rect = new TileRect(new Point(1, 1), new Point(0, 0));
        assertEquals(List.of(new Point(0, 0), new Point(1, 0), new Point(0, 1), new Point(1, 1)), rect.points());
    }

    @Test
    void singleTile() {
        val p = new Point(5, 7);
        val rect = new TileRect(p, p);
        assertEquals(List.of(p), rect.points());
        assertTrue(rect.contains(p));
        assertFalse(rect.contains(new Point(5, 8)));
    }
}
