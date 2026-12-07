package schonbi.swmini.map;

import schonbi.swmini.draw.Drawable;

import java.awt.*;

public record Tile(Color color, int x, int y) implements Drawable {

    @Override
    public void draw(Graphics g) {
        g.setColor(color);
        g.fillRect(x, y, 20, 20);
    }
}
