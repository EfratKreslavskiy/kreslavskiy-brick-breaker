package com.kreslavskiy.brickbreaker;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.geom.Rectangle2D;
import javax.swing.JPanel;
import javax.swing.Timer;

public class GamePanel extends JPanel implements ActionListener, KeyListener {
    private static final Color BACKGROUND = new Color(14, 22, 46);
    private static final Color[] BRICK_COLORS = {
        new Color(255, 91, 112),
        new Color(255, 157, 82),
        new Color(255, 211, 92),
        new Color(81, 214, 174),
        new Color(93, 161, 255)
    };

    private final BrickBreakerGame game;
    private final Timer timer;

    public GamePanel() {
        game = new BrickBreakerGame();
        setPreferredSize(new Dimension(game.getBoardWidth(), game.getBoardHeight()));
        setBackground(BACKGROUND);
        setFocusable(true);
        addKeyListener(this);
        // A 16 ms tick is approximately 60 game updates per second.
        timer = new Timer(16, this);
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawHud(canvas);
        drawBricks(canvas);
        drawPaddle(canvas);
        drawBall(canvas);
        if (!game.isPlaying()) {
            drawEndScreen(canvas);
        }
        canvas.dispose();
    }

    private void drawHud(Graphics2D canvas) {
        // Show the remaining bricks and movement keys in the header above the playfield.
        canvas.setColor(new Color(210, 221, 244));
        // Use 16 px for the counter and a smaller 13 px for the controls.
        canvas.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        // Draw the counter 28 px from the left edge, with its baseline 36 px from the top.
        canvas.drawString("BRICKS LEFT  " + game.getBricks().size(), 28, 36);
        canvas.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        canvas.setColor(new Color(145, 162, 199));
        canvas.drawString("LIVES  " + game.getLives(), 360, 36);
        // Place the control hint 170 px from the right edge, aligned with the counter.
        canvas.drawString(
            "MOVE  ← →  /  A D",
            game.getBoardWidth() - 170,
            35
        );

        // The 1 px divider sits 50 px down, leaving 24 px margins on each side.
        canvas.setColor(new Color(56, 70, 105));
        canvas.setStroke(new BasicStroke(1));
        canvas.drawLine(24, 50, game.getBoardWidth() - 24, 50);
    }

    private void drawBricks(Graphics2D canvas) {
        for (Brick brick : game.getBricks()) {
            Rectangle2D bounds = brick.getBounds();
            canvas.setColor(BRICK_COLORS[brick.getRow()]);
            // Round each brick's corners by 8 px.
            canvas.fillRoundRect(
                (int) bounds.getX(),
                (int) bounds.getY(),
                (int) bounds.getWidth(),
                (int) bounds.getHeight(),
                8,
                8
            );
            // A 65-alpha white highlight adds a subtle shine, inset from the top and sides.
            canvas.setColor(new Color(255, 255, 255, 65));
            canvas.drawLine(
                (int) bounds.getX() + 6,
                (int) bounds.getY() + 3,
                (int) bounds.getMaxX() - 6,
                (int) bounds.getY() + 3
            );
        }
    }

    private void drawPaddle(Graphics2D canvas) {
        Rectangle2D bounds = game.getPaddle().getBounds();
        canvas.setPaint(new GradientPaint(
            (float) bounds.getX(),
            (float) bounds.getY(),
            new Color(105, 202, 255),
            (float) bounds.getX(),
            (float) bounds.getMaxY(),
            new Color(101, 125, 255)
        ));
        // Round the paddle's corners by 12 px.
        canvas.fillRoundRect(
            (int) bounds.getX(),
            (int) bounds.getY(),
            (int) bounds.getWidth(),
            (int) bounds.getHeight(),
            12,
            12
        );
    }

    private void drawBall(Graphics2D canvas) {
        Ball ball = game.getBall();
        int diameter = (int) ball.getDiameter();
        canvas.setColor(new Color(247, 250, 255));
        canvas.fillOval(
            (int) (ball.getX() - ball.getRadius()),
            (int) (ball.getY() - ball.getRadius()),
            diameter,
            diameter
        );
    }

    private void drawEndScreen(Graphics2D canvas) {
        // The 185-alpha overlay dims the playfield while leaving it faintly visible.
        canvas.setColor(new Color(7, 12, 27, 185));
        canvas.fillRect(0, 0, game.getBoardWidth(), game.getBoardHeight());
        // Use a larger 42 px title to make the final state easy to spot.
        canvas.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 42));
        canvas.setColor(game.hasWon() ? new Color(105, 239, 190) : Color.WHITE);
        String title = game.hasWon() ? "YOU WIN!" : "GAME OVER";
        int titleWidth = canvas.getFontMetrics().stringWidth(title);
        // Center the title; place it 12 px above the board's vertical midpoint.
        canvas.drawString(
            title,
            (game.getBoardWidth() - titleWidth) / 2,
            game.getBoardHeight() / 2 - 12
        );
        // Place the 17 px prompt 28 px below the board's vertical midpoint.
        canvas.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17));
        canvas.setColor(new Color(190, 201, 224));
        String prompt = "Press Space to play again";
        int promptWidth = canvas.getFontMetrics().stringWidth(prompt);
        canvas.drawString(
            prompt,
            (game.getBoardWidth() - promptWidth) / 2,
            game.getBoardHeight() / 2 + 28
        );
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        game.update();
        repaint();
    }

    @Override
    public void keyPressed(KeyEvent event) {
        int key = event.getKeyCode();
        if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) {
            game.setPaddleMovingLeft(true);
        } else if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) {
            game.setPaddleMovingRight(true);
        } else if (key == KeyEvent.VK_SPACE && !game.isPlaying()) {
            game.restart();
        }
    }

    @Override
    public void keyReleased(KeyEvent event) {
        int key = event.getKeyCode();
        if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) {
            game.setPaddleMovingLeft(false);
        } else if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) {
            game.setPaddleMovingRight(false);
        }
    }

    @Override
    public void keyTyped(KeyEvent event) {
    }
}
