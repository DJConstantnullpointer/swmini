package schonbi.swmini.editor.palette;

import lombok.RequiredArgsConstructor;

/**
 * How palette items are put on the map.
 */
@RequiredArgsConstructor
public enum Tool {
    /** Drag an item from the palette and drop it on one tile or border. */
    DRAG_AND_DROP("Drag & drop", "Drag an element onto the map."),
    /** Select an item, then paint with it by dragging the mouse over the map. */
    DRAW("Draw", "Select an element, then drag over the map."),
    /** Select an item, then drag a straight line: tile items along tiles, border items along a grid line. */
    LINE("Line", "Select an element, then drag a line."),
    /** Select an item, then drag a rectangle on the map: tile items fill it, border items outline it. */
    RECTANGLE("Rectangle", "Select an element, then drag a rectangle.");

    public final String label;
    public final String hint;

    /** Whether the item can be used with this tool. The eraser can only draw, not be dropped. */
    public boolean supports(PaletteItem item) {
        return this != DRAG_AND_DROP || item.kind != PaletteItem.Kind.ERASER;
    }
}
