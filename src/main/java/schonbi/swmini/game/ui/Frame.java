package schonbi.swmini.game.ui;

import javax.swing.*;

public class Frame extends JFrame {

    public Frame() {
        setTitle("SwMini");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(new Screen());
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
        setVisible(true);
    }
}
