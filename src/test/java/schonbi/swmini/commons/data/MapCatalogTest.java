package schonbi.swmini.commons.data;

import lombok.val;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MapCatalogTest {

    @TempDir
    Path tmp;

    @Test
    void listsJsonFilesSortedByName() throws IOException {
        val dir = Files.createDirectory(tmp.resolve("maps"));
        Files.writeString(dir.resolve("b.json"), "{}");
        Files.writeString(dir.resolve("A.JSON"), "{}");
        Files.writeString(dir.resolve("notes.txt"), "");
        Files.createDirectory(dir.resolve("sub.json"));

        val entries = MapCatalog.available(List.of(dir));
        assertEquals(List.of("A", "b"), entries.stream().map(MapCatalog.Entry::name).toList());
        assertEquals(dir.resolve("b.json"), entries.get(1).file());
    }

    @Test
    void laterFolderWinsOnSameName() throws IOException {
        val bundled = Files.createDirectory(tmp.resolve("bundled"));
        val source = Files.createDirectory(tmp.resolve("source"));
        Files.writeString(bundled.resolve("sample.json"), "{}");
        Files.writeString(bundled.resolve("old.json"), "{}");
        Files.writeString(source.resolve("sample.json"), "{}");

        val entries = MapCatalog.available(List.of(bundled, source));
        assertEquals(List.of(new MapCatalog.Entry("old", bundled.resolve("old.json")),
                new MapCatalog.Entry("sample", source.resolve("sample.json"))), entries);
    }

    @Test
    void missingFolderIsSkipped() {
        assertTrue(MapCatalog.available(List.of(tmp.resolve("nope"))).isEmpty());
    }
}
