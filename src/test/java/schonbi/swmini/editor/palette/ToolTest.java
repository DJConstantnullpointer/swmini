package schonbi.swmini.editor.palette;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ToolTest {

    @Test
    void eraserCannotBeDragged() {
        assertFalse(Tool.DRAG_AND_DROP.supports(PaletteItem.ERASER));
        assertTrue(Tool.DRAW.supports(PaletteItem.ERASER));
        assertTrue(Tool.RECTANGLE.supports(PaletteItem.ERASER));
    }

    @Test
    void everyToolSupportsTheOtherItems() {
        for (Tool tool : Tool.values()) {
            for (PaletteItem item : PaletteItem.values()) {
                if (item != PaletteItem.ERASER) {
                    assertTrue(tool.supports(item), tool + " " + item);
                }
            }
        }
    }
}
