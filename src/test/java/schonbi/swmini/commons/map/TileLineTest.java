package schonbi.swmini.commons.map;

import lombok.val;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TileLineTest {

    @Test
    void singleTile() {
        val p = new Point(2, 3);
        assertEquals(List.of(p), TileLine.between(p, p));
    }

    @Test
    void straightAndDiagonal() {
        assertEquals(List.of(new Point(0, 1), new Point(1, 1), new Point(2, 1)),
                TileLine.between(new Point(0, 1), new Point(2, 1)));
        assertEquals(List.of(new Point(3, 3), new Point(2, 2), new Point(1, 1)),
                TileLine.between(new Point(3, 3), new Point(1, 1)));
    }

    @Test
    void shallowLineIsConnectedAndEndsAtBothTiles() {
        val from = new Point(0, 0);
        val to = new Point(7, 3);
        val line = TileLine.between(from, to);
        assertEquals(from, line.getFirst());
        assertEquals(to, line.getLast());
        assertEquals(8, line.size(), "one tile per column");
        for (int i = 1; i < line.size(); i++) {
            val a = line.get(i - 1);
            val b = line.get(i);
            assertTrue(Math.abs(a.x() - b.x()) <= 1 && Math.abs(a.y() - b.y()) <= 1, a + " -> " + b);
        }
    }
}
