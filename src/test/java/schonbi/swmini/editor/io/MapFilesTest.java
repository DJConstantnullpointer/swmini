package schonbi.swmini.editor.io;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MapFilesTest {

    @Test
    void addsJsonExtensionWhenMissing() {
        assertEquals(Path.of("maps/arena.json"), MapFiles.withJsonExtension(Path.of("maps/arena")));
        assertEquals(Path.of("maps/arena.v2.json"), MapFiles.withJsonExtension(Path.of("maps/arena.v2")));
    }

    @Test
    void keepsExistingJsonExtension() {
        assertEquals(Path.of("maps/arena.json"), MapFiles.withJsonExtension(Path.of("maps/arena.json")));
        assertEquals(Path.of("maps/ARENA.JSON"), MapFiles.withJsonExtension(Path.of("maps/ARENA.JSON")));
    }
}
