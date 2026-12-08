package schonbi.swmini.game.ui;

import lombok.val;
import schonbi.swmini.commons.map.GameMap;

import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/**
 * Game window. Starts with the {@link LoadScreen}; a chosen map is played on a {@link Screen}.
 * Game → Load map… goes back to the load screen.
 */
public class Frame extends JFrame {

    private static final String TITLE = "SwMini";

    private final LoadScreen loadScreen = new LoadScreen(this::play);

    public Frame() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setJMenuBar(menuBar());
        setResizable(false);
        showLoadScreen();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private JMenuBar menuBar() {
        val game = new JMenu("Game");
        game.setMnemonic(KeyEvent.VK_G);
        game.add(menuItem("Load map…", KeyEvent.VK_L, e -> showLoadScreen()));
        game.addSeparator();
        game.add(menuItem("Quit", KeyEvent.VK_Q, e -> dispose()));
        val bar = new JMenuBar();
        bar.add(game);
        return bar;
    }

    private static JMenuItem menuItem(String text, int key, ActionListener action) {
        val item = new JMenuItem(text);
        item.setAccelerator(KeyStroke.getKeyStroke(key, InputEvent.CTRL_DOWN_MASK));
        item.addActionListener(action);
        return item;
    }

    private void showLoadScreen() {
        loadScreen.refresh();
        setTitle(TITLE + " – Load map");
        setContentPane(loadScreen);
        getRootPane().setDefaultButton(loadScreen.loadButton());
        pack();
    }

    private void play(String name, GameMap map) {
        setTitle(TITLE + " – " + name);
        setContentPane(new Screen(map));
        getRootPane().setDefaultButton(null);
        pack();
    }
}
