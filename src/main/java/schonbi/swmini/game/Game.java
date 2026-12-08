package schonbi.swmini.game;

import schonbi.swmini.game.ui.Frame;

import javax.swing.SwingUtilities;

public class Game {

    static void main() {
        SwingUtilities.invokeLater(Frame::new);
    }
}
