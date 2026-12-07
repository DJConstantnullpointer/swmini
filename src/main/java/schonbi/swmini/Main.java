package schonbi.swmini;

import schonbi.swmini.draw.Frame;

import javax.swing.SwingUtilities;

public class Main {

    static void main() {
        SwingUtilities.invokeLater(Frame::new);
    }
}
