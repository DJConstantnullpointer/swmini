package schonbi.swmini.editor.ui;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import schonbi.swmini.commons.draw.MapPanel;
import schonbi.swmini.editor.palette.PaletteItem;
import schonbi.swmini.editor.palette.Tool;

import javax.swing.TransferHandler;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.io.IOException;
import java.util.List;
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
                    HoverPreview.clear(panel);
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

    @Override
    public boolean canImport(TransferSupport support) {
        if (!support.isDrop() || !support.isDataFlavorSupported(DataFlavor.stringFlavor)) {
            return false;
        }
        val item = palette.getDragging();
        if (item == null || !Tool.DRAG_AND_DROP.supports(item)) {
            return false;
        }
        support.setDropAction(COPY);
        val point = support.getDropLocation().getDropPoint();
        val target = item.targetAt(panel.getRenderer(), point.x, point.y);
        HoverPreview.show(panel, target.orElse(null));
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
        HoverPreview.clear(panel);
        if (target.isEmpty()) {
            return false;
        }
        val rejected = item.isRejected(panel.getMap(), List.of(target.get()));
        if (item.apply(panel.getMap(), target.get())) {
            log.debug("Applied {} to {}", item, target.get());
            onChange.run();
        }
        if (rejected) {
            EditorMouseHandler.reject(item);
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
}
