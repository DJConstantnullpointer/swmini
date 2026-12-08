package schonbi.swmini.generator;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import schonbi.swmini.commons.data.MapIO;
import schonbi.swmini.commons.map.Direction;
import schonbi.swmini.commons.map.Edge;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.Terrain;
import schonbi.swmini.commons.map.TileSide;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Generates a random sample map and writes it to {@code src/main/resources/maps/sample.json}.
 */
@Slf4j
public class MapGenerator {

    private static final int WIDTH = 34;
    private static final int HEIGHT = 22;
    private static final long SEED = 42;
    private static final int WALL_PERCENT = 6;
    /** Number of straight walls with a door in them. */
    private static final int DOORWAYS = 20;
    /** Door candidates; only those that end up between two wall ends are placed. */
    private static final int DOOR_PERCENT = 6;
    private static final Path OUTPUT = Path.of("src/main/resources/maps/sample.json");

    static void main() throws IOException {
        MapIO.write(generate(WIDTH, HEIGHT, new Random(SEED)), OUTPUT);
        log.info("Wrote {}x{} map to {}", WIDTH, HEIGHT, OUTPUT.toAbsolutePath());
    }

    /**
     * A map with random terrain and random walls. Doors are only kept where the door rule allows them:
     * between the ends of two wall edges.
     */
    public static GameMap generate(int width, int height, Random r) {
        val map = new GameMap(width, height);
        List<TileSide> closedDoors = new ArrayList<>();
        List<TileSide> openDoors = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                val p = new Point(x, y);
                map.setTerrain(p, randomTerrain(r));
                for (val side : new Direction[]{Direction.N, Direction.W}) {
                    val n = r.nextInt(100);
                    if (n < WALL_PERCENT) {
                        map.setEdge(p, side, Edge.WALL);
                    } else if (n < WALL_PERCENT + DOOR_PERCENT) {
                        (r.nextBoolean() ? openDoors : closedDoors).add(new TileSide(p, side));
                    }
                }
            }
        }
        for (int i = 0; i < DOORWAYS; i++) {
            addWallWithDoorway(map, r);
        }
        // one at a time, so a door that is not allowed does not block the others
        for (val door : closedDoors) {
            map.placeDoors(List.of(door), false);
        }
        for (val door : openDoors) {
            map.placeDoors(List.of(door), true);
        }
        return map;
    }

    /**
     * A straight wall of 4 to 9 segments with a door of 1 or 2 segments somewhere inside it, so the door lies
     * between the ends of two wall pieces.
     */
    private static void addWallWithDoorway(GameMap map, Random r) {
        val horizontal = r.nextBoolean();
        val length = 4 + r.nextInt(6);
        val doorLength = 1 + r.nextInt(2);
        val doorStart = 1 + r.nextInt(length - doorLength - 1);
        // start tile, so that the whole wall lies on the map
        val x0 = r.nextInt(horizontal ? map.width() - length + 1 : map.width());
        val y0 = r.nextInt(horizontal ? map.height() : map.height() - length + 1);
        val side = horizontal ? Direction.N : Direction.W;
        List<TileSide> door = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            val p = horizontal ? new Point(x0 + i, y0) : new Point(x0, y0 + i);
            if (i >= doorStart && i < doorStart + doorLength) {
                door.add(new TileSide(p, side));
            } else {
                map.setEdge(p, side, Edge.WALL);
            }
        }
        map.placeDoors(door, r.nextBoolean());
    }

    private static Terrain randomTerrain(Random r) {
        val n = r.nextInt(100);
        if (n < 70) return Terrain.FREE;
        if (n < 78) return Terrain.LOW_OBJECT;
        if (n < 86) return Terrain.DIFFICULT;
        if (n < 90) return Terrain.PITFALL;
        return Terrain.LARGE_OBJECT;
    }
}
