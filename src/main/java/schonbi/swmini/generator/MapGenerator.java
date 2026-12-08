package schonbi.swmini.generator;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import schonbi.swmini.commons.data.MapIO;
import schonbi.swmini.commons.map.Direction;
import schonbi.swmini.commons.map.Edge;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.Terrain;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Random;

/**
 * Generates a random sample map and writes it to {@code src/main/resources/maps/sample.json}.
 */
@Slf4j
public class MapGenerator {

    private static final int WIDTH = 34;
    private static final int HEIGHT = 22;
    private static final long SEED = 42;
    private static final Path OUTPUT = Path.of("src/main/resources/maps/sample.json");

    static void main() throws IOException {
        MapIO.write(generate(WIDTH, HEIGHT, new Random(SEED)), OUTPUT);
        log.info("Wrote {}x{} map to {}", WIDTH, HEIGHT, OUTPUT.toAbsolutePath());
    }

    public static GameMap generate(int width, int height, Random r) {
        val map = new GameMap(width, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                val p = new Point(x, y);
                map.setTerrain(p, randomTerrain(r));
                for (val side : new Direction[]{Direction.N, Direction.W}) {
                    map.setEdge(p, side, randomEdge(r));
                }
            }
        }
        return map;
    }

    private static Terrain randomTerrain(Random r) {
        val n = r.nextInt(100);
        if (n < 70) return Terrain.FREE;
        if (n < 78) return Terrain.LOW_OBJECT;
        if (n < 86) return Terrain.DIFFICULT;
        if (n < 90) return Terrain.PITFALL;
        return Terrain.WALL;
    }

    private static Edge randomEdge(Random r) {
        val n = r.nextInt(100);
        if (n < 8) return Edge.WALL;
        if (n < 10) return Edge.door(false);
        if (n < 12) return Edge.door(true);
        return Edge.NONE;
    }
}
