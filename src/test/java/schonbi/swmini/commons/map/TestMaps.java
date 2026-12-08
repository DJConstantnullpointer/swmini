package schonbi.swmini.commons.map;

import lombok.val;

/** Builds small maps from terrain code rows for tests. */
public final class TestMaps {

    private TestMaps() {}

    public static GameMap of(String... rows) {
        val map = new GameMap(rows[0].length(), rows.length);
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                map.setTerrain(new Point(x, y), Terrain.fromCode(rows[y].charAt(x)));
            }
        }
        return map;
    }
}
