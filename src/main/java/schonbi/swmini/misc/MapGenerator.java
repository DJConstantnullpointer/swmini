package schonbi.swmini.misc;

import org.json.JSONArray;
import org.json.JSONObject;
import schonbi.swmini.data.MapProps;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

public class MapGenerator {

    private static final int HEIGHT = 10;
    private static final int WIDTH = 10;

    static void main() throws IOException {
        var json = new JSONObject();
        json.put(MapProps.WIDTH.prop, WIDTH);
        json.put(MapProps.HEIGHT.prop, HEIGHT);
        json.put(MapProps.EDGES.prop, generateEdges());
        Files.writeString(Path.of("map2.json"), json.toString());
    }

    private static JSONObject point(int x, int y) {
        var point = new JSONObject();
        point.put(MapProps.X.prop, x);
        point.put(MapProps.Y.prop, y);
        return point;
    }

    private static JSONObject edge(JSONObject source, JSONObject dest, int color) {
        var edge = new JSONObject();
        edge.put(MapProps.SOURCE.prop, source);
        edge.put(MapProps.DEST.prop, dest);
        edge.put(MapProps.COLOR.prop, color);
        return edge;
    }

    private static JSONArray generateEdges() {
        var edges = new JSONArray();
        var r = new Random();
        for (var i = 0; i < HEIGHT; i++) {
            for (var j = 0; j < WIDTH; j++) {
                var source = point(j, i);
                if (j + 1 < WIDTH) {
                    edges.put(edge(source, point(j + 1, i), r.nextInt(8)));
                }
                if (i + 1 < HEIGHT) {
                    edges.put(edge(source, point(j, i + 1), r.nextInt(8)));
                }
            }
        }
        return edges;
    }
}
