package schonbi.swmini.editor.ui;

import lombok.Getter;
import lombok.val;
import schonbi.swmini.editor.palette.PaletteItem;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.TransferHandler;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Palette on the left side of the editor. Each {@link PaletteItem} can be dragged onto the map.
 * The dragged item is transferred as its enum name; while a drag is running it is also
 * available via {@link #getDragging()}, because drop targets cannot reliably read the
 * transfer data before the drop.
 */
public class PalettePanel extends JPanel {

    private static final int ICON_SIZE = 28;

    /** The item currently being dragged, or null. */
    @Getter
    private PaletteItem dragging;
    private final Runnable onDragEnd;

    public PalettePanel(Runnable onDragEnd) {
        this.onDragEnd = onDragEnd;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        val title = new JLabel("Elements");
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        add(title);
        add(Box.createVerticalStrut(6));
        for (val item : PaletteItem.values()) {
            add(itemLabel(item));
            add(Box.createVerticalStrut(4));
        }
        add(Box.createVerticalStrut(12));
        add(hint("Drag onto the map."));
        add(hint("Right-click: erase"));
        add(hint("Middle-click: open/close door"));
        add(Box.createVerticalGlue());
    }

    private JLabel itemLabel(PaletteItem item) {
        val icon = item.icon(ICON_SIZE);
        val label = new JLabel(item.label, new ImageIcon(icon), JLabel.LEFT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        label.setToolTipText("Drag onto the map");
        val handler = new TransferHandler() {
            @Override
            public int getSourceActions(JComponent c) {
                return COPY;
            }

            @Override
            protected Transferable createTransferable(JComponent c) {
                return new StringSelection(item.name());
            }

            @Override
            protected void exportDone(JComponent source, Transferable data, int action) {
                dragging = null;
                onDragEnd.run();
            }
        };
        handler.setDragImage(icon);
        label.setTransferHandler(handler);
        label.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                dragging = item;
                handler.exportAsDrag(label, e, TransferHandler.COPY);
            }
        });
        return label;
    }

    private static JLabel hint(String text) {
        val label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.PLAIN, label.getFont().getSize2D() - 1));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }
}
