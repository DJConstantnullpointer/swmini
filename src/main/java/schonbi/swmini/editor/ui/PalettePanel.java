package schonbi.swmini.editor.ui;

import lombok.Getter;
import lombok.val;
import schonbi.swmini.editor.palette.PaletteItem;
import schonbi.swmini.editor.palette.Tool;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.TransferHandler;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.EnumMap;
import java.util.Map;

/**
 * Palette on the left side of the editor: the tool selector and the {@link PaletteItem}s.
 * <ul>
 *   <li>With {@link Tool#DRAG_AND_DROP} the items are dragged onto the map. The dragged item is transferred
 *   as its enum name; while a drag is running it is also available via {@link #getDragging()}, because drop
 *   targets cannot reliably read the transfer data before the drop. The eraser cannot be dragged.</li>
 *   <li>With {@link Tool#DRAW} and {@link Tool#RECTANGLE} a click selects the item ({@link #getSelected()})
 *   that the map mouse handler then paints with.</li>
 * </ul>
 */
public class PalettePanel extends JPanel {

    private static final int ICON_SIZE = 28;
    private static final Color SELECTED_BACKGROUND = new Color(0, 180, 255, 70);

    /** The item currently being dragged, or null. */
    @Getter
    private PaletteItem dragging;
    @Getter
    private Tool tool = Tool.DRAG_AND_DROP;
    /** The item the draw and rectangle tools use. */
    @Getter
    private PaletteItem selected = PaletteItem.LOW_OBJECT;

    private final Runnable onDragEnd;
    private final Runnable onToolChange;
    private final Map<PaletteItem, JLabel> labels = new EnumMap<>(PaletteItem.class);
    private final JLabel toolHint;

    /**
     * @param onDragEnd    runs when a drag from the palette ended (dropped or cancelled)
     * @param onToolChange runs after another tool was selected
     */
    public PalettePanel(Runnable onDragEnd, Runnable onToolChange) {
        this.onDragEnd = onDragEnd;
        this.onToolChange = onToolChange;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        add(heading("Tool"));
        add(Box.createVerticalStrut(6));
        add(toolButtons());
        add(Box.createVerticalStrut(4));
        toolHint = hint("");
        add(toolHint);
        add(Box.createVerticalStrut(12));

        add(heading("Elements"));
        add(Box.createVerticalStrut(6));
        for (val item : PaletteItem.values()) {
            val label = itemLabel(item);
            labels.put(item, label);
            add(label);
            add(Box.createVerticalStrut(4));
        }
        add(Box.createVerticalStrut(12));
        add(hint("Right-click: erase"));
        add(hint("Middle-click: open/close door"));
        add(hint("Doors go between two wall ends."));
        add(Box.createVerticalGlue());

        updateItems();
    }

    private JPanel toolButtons() {
        val panel = new JPanel(new GridLayout(0, 1, 0, 2));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        val group = new ButtonGroup();
        for (val t : Tool.values()) {
            val button = new JToggleButton(t.label, t == tool);
            button.setFocusable(false);
            button.addActionListener(e -> selectTool(t));
            group.add(button);
            panel.add(button);
        }
        panel.setMaximumSize(panel.getPreferredSize());
        return panel;
    }

    private void selectTool(Tool newTool) {
        if (newTool == tool) {
            return;
        }
        tool = newTool;
        if (!tool.supports(selected)) {
            selected = PaletteItem.LOW_OBJECT;
        }
        updateItems();
        onToolChange.run();
    }

    private void selectItem(PaletteItem item) {
        selected = item;
        updateItems();
    }

    /** Enables the items the current tool supports and marks the selected one. */
    private void updateItems() {
        toolHint.setText(tool.hint);
        val dragging = tool == Tool.DRAG_AND_DROP;
        for (val entry : labels.entrySet()) {
            val item = entry.getKey();
            val label = entry.getValue();
            label.setEnabled(tool.supports(item));
            label.setToolTipText(dragging ? "Drag onto the map" : "Select to " + tool.label.toLowerCase() + " with it");
            label.setCursor(Cursor.getPredefinedCursor(label.isEnabled() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            val isSelected = !dragging && item == selected;
            label.setOpaque(isSelected);
            label.setBackground(isSelected ? SELECTED_BACKGROUND : null);
            label.setBorder(isSelected
                    ? BorderFactory.createLineBorder(UIManager.getColor("List.selectionBackground"))
                    : BorderFactory.createEmptyBorder(1, 1, 1, 1));
        }
        repaint();
    }

    private JLabel itemLabel(PaletteItem item) {
        val icon = item.icon(ICON_SIZE);
        val label = new JLabel(item.label, new ImageIcon(icon), JLabel.LEFT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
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
                if (!tool.supports(item)) {
                    return;
                }
                if (tool == Tool.DRAG_AND_DROP) {
                    dragging = item;
                    handler.exportAsDrag(label, e, TransferHandler.COPY);
                } else {
                    selectItem(item);
                }
            }
        });
        return label;
    }

    private static JLabel heading(String text) {
        val label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static JLabel hint(String text) {
        val label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.PLAIN, label.getFont().getSize2D() - 1));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }
}
