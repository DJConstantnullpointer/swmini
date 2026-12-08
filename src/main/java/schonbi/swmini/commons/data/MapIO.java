package schonbi.swmini.commons.data;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import schonbi.swmini.commons.map.Direction;
import schonbi.swmini.commons.map.Edge;
import schonbi.swmini.commons.map.EdgeType;
import schonbi.swmini.commons.map.GameMap;
import schonbi.swmini.commons.map.Point;
import schonbi.swmini.commons.map.Terrain;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads and writes maps in JSON:
 * <pre>
 * {
 *   "width": 3, "height": 2,
 *   "tiles": ["..#", "lpd"],
 *   "edges": [
 *     {"x": 0, "y": 0, "side": "E", "type": "WALL"},
 *     {"x": 1, "y": 1, "side": "N", "type": "DOOR", "open": false}
 *   ]
 * }
 * </pre>
 * Tile rows use the {@link Terrain#code} characters. Edges may name any side; when writing,
 * each border is written once (as N/W of a tile, or S/E on the map's bottom/right boundary).
 */
@Slf4j
public final class MapIO {

    private static final String WIDTH = "width";
    private static final String HEIGHT = "height";
    private static final String TILES = "tiles";
    private static final String EDGES = "edges";
    private static final String X = "x";
    private static final String Y = "y";
    private static final String SIDE = "side";
    private static final String TYPE = "type";
    private static final String OPEN = "open";

    private MapIO() {}

    public static GameMap read(Path file) throws IOException {
        return fromJson(Files.readString(file));
    }

    public static GameMap read(InputStream in) throws IOException {
        return fromJson(new String(in.readAllBytes(), StandardCharsets.UTF_8));
    }

    public static void write(GameMap map, Path file) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.writeString(file, toJson(map));
        log.debug("Wrote {}x{} map to {}", map.width(), map.height(), file);
    }

    public static GameMap fromJson(String text) {
        try {
            val json = new JSONObject(text);
            val width = json.getInt(WIDTH);
            val height = json.getInt(HEIGHT);
            val map = new GameMap(width, height);

            val rows = json.getJSONArray(TILES);
            if (rows.length() != height) {
                throw new IllegalArgumentException("Expected " + height + " tile rows, got " + rows.length());
            }
            for (int y = 0; y < height; y++) {
                val row = rows.getString(y);
                if (row.length() != width) {
                    throw new IllegalArgumentException(
                            "Tile row " + y + " has length " + row.length() + ", expected " + width);
                }
                for (int x = 0; x < width; x++) {
                    map.setTerrain(new Point(x, y), Terrain.fromCode(row.charAt(x)));
                }
            }

            val edges = json.optJSONArray(EDGES);
            for (int i = 0; edges != null && i < edges.length(); i++) {
                readEdge(map, edges.getJSONObject(i), i);
            }
            // a door whose segments were stored with different states is open if any segment is
            map.normalizeDoors();
            log.debug("Parsed {}x{} map with {} edge features", width, height, edges == null ? 0 : edges.length());
            return map;
        } catch (JSONException e) {
            throw new IllegalArgumentException("Invalid map JSON: " + e.getMessage(), e);
        }
    }

    private static void readEdge(GameMap map, JSONObject json, int index) {
        val p = new Point(json.getInt(X), json.getInt(Y));
        if (!map.inBounds(p)) {
            throw new IllegalArgumentException("Edge " + index + " lies on tile " + p + " outside the map");
        }
        val side = Direction.valueOf(json.getString(SIDE));
        if (!Direction.CARDINALS.contains(side)) {
            throw new IllegalArgumentException("Edge " + index + " has invalid side " + side);
        }
        val type = EdgeType.valueOf(json.getString(TYPE));
        val edge = new Edge(type, json.optBoolean(OPEN, false));
        map.setEdge(p, side, edge);
    }

    public static String toJson(GameMap map) {
        val json = new JSONObject();
        json.put(WIDTH, map.width());
        json.put(HEIGHT, map.height());

        val rows = new JSONArray();
        for (int y = 0; y < map.height(); y++) {
            val row = new StringBuilder(map.width());
            for (int x = 0; x < map.width(); x++) {
                row.append(map.terrain(new Point(x, y)).code);
            }
            rows.put(row.toString());
        }
        json.put(TILES, rows);

        val edges = new JSONArray();
        for (int y = 0; y < map.height(); y++) {
            for (int x = 0; x < map.width(); x++) {
                val p = new Point(x, y);
                writeEdge(edges, map, p, Direction.N);
                writeEdge(edges, map, p, Direction.W);
                if (y == map.height() - 1) {
                    writeEdge(edges, map, p, Direction.S);
                }
                if (x == map.width() - 1) {
                    writeEdge(edges, map, p, Direction.E);
                }
            }
        }
        json.put(EDGES, edges);
        return json.toString(2);
    }

    private static void writeEdge(JSONArray edges, GameMap map, Point p, Direction side) {
        val edge = map.edge(p, side);
        if (edge.type() == EdgeType.NONE) {
            return;
        }
        val json = new JSONObject();
        json.put(X, p.x());
        json.put(Y, p.y());
        json.put(SIDE, side.name());
        json.put(TYPE, edge.type().name());
        if (edge.isDoor()) {
            json.put(OPEN, edge.open());
        }
        edges.put(json);
    }
}
