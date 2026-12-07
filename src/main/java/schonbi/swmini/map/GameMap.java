package schonbi.swmini.map;

import org.json.JSONObject;
import schonbi.swmini.draw.Drawable;

import java.awt.*;
import java.util.Random;

import static schonbi.swmini.data.MapProps.*;

// 34x22
public class GameMap implements Drawable {

    private final Tile[][] tiles;
    private final int width;
    private final int height;

    public GameMap(JSONObject json) {
        this.width = json.getInt(WIDTH.prop);
        this.height = json.getInt(HEIGHT.prop);
        this.tiles = new Tile[height][width];
        var edges = json.getJSONArray(EDGES.prop);
        for (int i = 0; i < edges.length(); i++) {
            var edge = edges.getJSONObject(i);
            var dest = edge.getJSONObject(DEST.prop);
            var color = getColor(edge.getInt(COLOR.prop));
            var x = dest.getInt(X.prop);
            var y = dest.getInt(Y.prop);
            this.tiles[y][x] = new Tile(color, x * 20, y * 20);
        }
    }

    public GameMap(int width, int height) {
        this.tiles = new Tile[height][width];
        this.width = width;
        this.height = height;
        var r = new Random();
        for (int i = 0; i < height; i++) {
            for (int j = 0; j < width; j++) {
                this.tiles[i][j] = new Tile(getColor(r.nextInt(8)), j * 20, i * 20);
            }
        }
    }

    private static Color getColor(int n) {
        return switch (n) {
            case 0, 1, 2, 3 -> Color.WHITE;
            case 4 -> Color.RED;
            case 5 -> Color.BLUE;
            case 6 -> Color.GREEN;
            case 7 -> Color.YELLOW;
            default -> n < 0 ? Color.WHITE : Color.GRAY;
        };
    }

    @Override
    public void draw(Graphics g) {
        for (var row : tiles) {
            for (var tile : row) {
                tile.draw(g);
            }
        }
    }
}
