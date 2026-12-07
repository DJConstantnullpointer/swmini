package schonbi.swmini.draw;

import org.json.JSONObject;
import schonbi.swmini.map.GameMap;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Screen extends JPanel {

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        var json = new JSONObject();
        try {
            json = new JSONObject(Files.readString(Path.of("src/main/resources/map2.json")));
        } catch (IOException e) {
            e.printStackTrace();
        }
        new GameMap(json).draw(g);
    }
}
