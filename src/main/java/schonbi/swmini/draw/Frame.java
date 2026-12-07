package schonbi.swmini.draw;

import javax.swing.*;

public class Frame extends JFrame {

    public Frame() {
        setTitle("SwMini");
        setSize(840, 640);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        add(new Screen());
        setVisible(true);
    }
}
