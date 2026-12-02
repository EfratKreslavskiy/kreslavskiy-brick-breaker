package com.kreslavskiy.brickbreaker;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class BrickBreaker extends JFrame {
    private final GamePanel gamePanel;

    public BrickBreaker() {
        setTitle("Brick Breaker");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        gamePanel = new GamePanel();
        add(gamePanel);
        pack();
        setLocationRelativeTo(null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            BrickBreaker game = new BrickBreaker();
            game.setVisible(true);
            game.gamePanel.requestFocusInWindow();
        });
    }
}
