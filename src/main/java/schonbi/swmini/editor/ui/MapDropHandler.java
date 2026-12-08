package schonbi.swmini.editor.ui;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import schonbi.swmini.commons.draw.MapPanel;
import schonbi.swmini.commons.draw.MapRenderer;
import schonbi.swmini.editor.palette.EditTarget;
import schonbi.swmini.editor.palette.PaletteItem;

import javax.swing.TransferHandler;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.io.IOException;
import java.util.TooManyListenersException;

/**
 * Accepts {@link PaletteItem}s dropped onto the map panel. While dragging, the tile or border that
 * would be changed is highlighted.
 */
@Slf4j
public class MapDropHandler extends TransferHandler {

    private final MapPanel panel;
    private final PalettePanel palette;
    private final Runnable onChange;

    private MapDropHandler(MapPanel panel, PalettePanel palette, Runnable onChange) {
        this.panel = panel;
        this.palette = palette;
        this.onChange = onChange;
    }

    /** Installs the drop handler on the panel. {@code onChange} runs after every drop that changed the map. */
    public static void install(MapPanel panel, PalettePanel palette, Runnable onChange) {
        panel.setTransferHandler(new MapDropHandler(panel, palette, onChange));
        try {
            panel.getDropTarget().addDropTargetListener(new DropTargetAdapter() {
                @Override
                public void dragExit(DropTargetEvent dte) {
                    clearHover(panel);
                }

                @Override
                public void dragEnter(DropTargetDragEvent dtde) {
                    // hover is set in canImport
                }

                @Override
                public void drop(DropTargetDropEvent dtde) {
                    // handled by importData
                }
            });
        } catch (TooManyListenersException e) {
            log.warn("Could not register drag exit listener; drop preview may linger", e);
        }
    }

    public static void clearHover(MapPanel panel) {
        val renderer = panel.getRenderer();
        renderer.setHoverTile(null);
        renderer.setHoverSide(null);
        panel.repaint();
    }

    @Override
    public boolean canImport(TransferSupport support) {
        if (!support.isDrop() || !support.isDataFlavorSupported(DataFlavor.stringFlavor)) {
            return false;
        }
        val item = palette.getDragging();
        if (item == null) {
            return false;
        }
        support.setDropAction(COPY);
        val point = support.getDropLocation().getDropPoint();
        val target = item.targetAt(panel.getRenderer(), point.x, point.y);
        showHover(target.orElse(null));
        return target.isPresent();
    }

    @Override
    public boolean importData(TransferSupport support) {
        if (!canImport(support)) {
            return false;
        }
        val item = readItem(support);
        val point = support.getDropLocation().getDropPoint();
        val target = item.targetAt(panel.getRenderer(), point.x, point.y);
        clearHover(panel);
        if (target.isEmpty()) {
            return false;
        }
        if (item.apply(panel.getMap(), target.get())) {
            log.debug("Applied {} to {}", item, target.get());
            onChange.run();
        }
        return true;
    }

    private PaletteItem readItem(TransferSupport support) {
        try {
            return PaletteItem.valueOf((String) support.getTransferable().getTransferData(DataFlavor.stringFlavor));
        } catch (UnsupportedFlavorException | IOException | IllegalArgumentException e) {
            log.debug("Could not read dropped data, using palette drag state", e);
            return palette.getDragging();
        }
    }

    private void showHover(EditTarget target) {
        val renderer = panel.getRenderer();
        renderer.setHoverTile(target != null && !target.isBorder() ? target.tile() : null);
        renderer.setHoverSide(target != null && target.isBorder()
                ? new MapRenderer.TileSide(target.tile(), target.side())
                : null);
        panel.repaint();
    }
}
