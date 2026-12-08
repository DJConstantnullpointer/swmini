package schonbi.swmini;

import schonbi.swmini.draw.Frame;

import javax.swing.SwingUtilities;

public class Game {

    static void main() {
        SwingUtilities.invokeLater(Frame::new);
    }
}
