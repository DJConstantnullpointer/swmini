package schonbi.swmini.editor.ui;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import schonbi.swmini.commons.draw.MapPanel;
import schonbi.swmini.editor.palette.PaletteItem;

import javax.swing.SwingUtilities;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Direct mouse editing on the map: right-click erases (border feature if near a border, otherwise
 * the tile's terrain), middle-click opens/closes a door.
 */
@Slf4j
@RequiredArgsConstructor
public class EditorMouseHandler extends MouseAdapter {

    private final MapPanel panel;
    private final Runnable onChange;

    @Override
    public void mousePressed(MouseEvent e) {
        val map = panel.getMap();
        val renderer = panel.getRenderer();
        if (SwingUtilities.isRightMouseButton(e)) {
            PaletteItem.ERASER.targetAt(renderer, e.getX(), e.getY()).ifPresent(target -> {
                if (PaletteItem.ERASER.apply(map, target)) {
                    log.debug("Erased {}", target);
                    onChange.run();
                }
            });
        } else if (SwingUtilities.isMiddleMouseButton(e)) {
            renderer.sideAt(e.getX(), e.getY()).ifPresent(s -> {
                if (map.toggleDoor(s.tile(), s.side())) {
                    log.debug("Toggled door on {} side of {}", s.side(), s.tile());
                    onChange.run();
                }
            });
        }
    }
}
