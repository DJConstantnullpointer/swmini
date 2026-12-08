package schonbi.swmini.editor;

import javax.swing.SwingUtilities;

/**
 * Entry point of the map editor.
 */
public class MapEditor {

    static void main() {
        SwingUtilities.invokeLater(EditorFrame::new);
    }
}
