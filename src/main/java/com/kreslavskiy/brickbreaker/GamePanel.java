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
    private final NeurophPaddleAgent paddleAgent;

    public GamePanel() {
        this(null);
    }

    GamePanel(NeurophPaddleAgent paddleAgent) {
        game = new BrickBreakerGame();
        this.paddleAgent = paddleAgent;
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
        BrickBreakerGame displayedGame = game;
        synchronized (displayedGame) {
            drawHud(canvas, displayedGame);
            drawBricks(canvas, displayedGame);
            drawPaddle(canvas, displayedGame);
            drawBall(canvas, displayedGame);
            if (!displayedGame.isPlaying()) {
                drawEndScreen(canvas, displayedGame);
            }
        }
        canvas.dispose();
    }

    private void drawHud(Graphics2D canvas, BrickBreakerGame displayedGame) {
        // Show the remaining bricks and movement keys in the header above the playfield.
        canvas.setColor(new Color(210, 221, 244));
        // Use 16 px for the counter and a smaller 13 px for the controls.
        canvas.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        // Draw the counter 28 px from the left edge, with its baseline 36 px from the top.
        canvas.drawString("BRICKS LEFT  " + displayedGame.getBricks().size(), 28, 36);
        canvas.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        canvas.setColor(new Color(145, 162, 199));
        canvas.drawString("SCORE  " + displayedGame.getScore(), 250, 36);
        canvas.drawString("LIVES  " + displayedGame.getLives(), 430, 36);
        // Place the control hint 170 px from the right edge, aligned with the counter.
        String controls = paddleAgent == null ? "MOVE  ← →  /  A D" : "AI PLAYER";
        canvas.drawString(controls, displayedGame.getBoardWidth() - 170, 35);

        // The 1 px divider sits 50 px down, leaving 24 px margins on each side.
        canvas.setColor(new Color(56, 70, 105));
        canvas.setStroke(new BasicStroke(1));
        canvas.drawLine(24, 50, displayedGame.getBoardWidth() - 24, 50);
        canvas.setColor(new Color(145, 162, 199));
        canvas.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        if (paddleAgent != null) {
            canvas.drawString(
                "Playing saved trained network",
                28,
                displayedGame.getBoardHeight() - 12
            );
        } else {
            canvas.drawString(
                "Press Space to restart after a game",
                28,
                displayedGame.getBoardHeight() - 12
            );
        }
    }

    private void drawBricks(Graphics2D canvas, BrickBreakerGame displayedGame) {
        for (Brick brick : displayedGame.getBricks()) {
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

    private void drawPaddle(Graphics2D canvas, BrickBreakerGame displayedGame) {
        Rectangle2D bounds = displayedGame.getPaddle().getBounds();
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

    private void drawBall(Graphics2D canvas, BrickBreakerGame displayedGame) {
        Ball ball = displayedGame.getBall();
        int diameter = (int) ball.getDiameter();
        canvas.setColor(new Color(247, 250, 255));
        canvas.fillOval(
            (int) (ball.getX() - ball.getRadius()),
            (int) (ball.getY() - ball.getRadius()),
            diameter,
            diameter
        );
    }

    private void drawEndScreen(Graphics2D canvas, BrickBreakerGame displayedGame) {
        // The 185-alpha overlay dims the playfield while leaving it faintly visible.
        canvas.setColor(new Color(7, 12, 27, 185));
        canvas.fillRect(0, 0, displayedGame.getBoardWidth(), displayedGame.getBoardHeight());
        // Use a larger 42 px title to make the final state easy to spot.
        canvas.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 42));
        canvas.setColor(displayedGame.hasWon() ? new Color(105, 239, 190) : Color.WHITE);
        String title = displayedGame.hasWon() ? "YOU WIN!" : "GAME OVER";
        int titleWidth = canvas.getFontMetrics().stringWidth(title);
        // Center the title; place it 12 px above the board's vertical midpoint.
        canvas.drawString(
            title,
            (displayedGame.getBoardWidth() - titleWidth) / 2,
            displayedGame.getBoardHeight() / 2 - 12
        );
        // Place the 17 px prompt 28 px below the board's vertical midpoint.
        canvas.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17));
        canvas.setColor(new Color(190, 201, 224));
        String prompt = "Press Space to play again";
        int promptWidth = canvas.getFontMetrics().stringWidth(prompt);
        canvas.drawString(
            prompt,
            (displayedGame.getBoardWidth() - promptWidth) / 2,
            displayedGame.getBoardHeight() / 2 + 28
        );
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        if (paddleAgent != null && game.isPlaying()) {
            NeurophPaddleAgent.Action action = paddleAgent.chooseAction(game);
            game.setPaddleMovingLeft(action == NeurophPaddleAgent.Action.LEFT);
            game.setPaddleMovingRight(action == NeurophPaddleAgent.Action.RIGHT);
        }
        game.update();
        repaint();
    }

    @Override
    public void keyPressed(KeyEvent event) {
        int key = event.getKeyCode();
        if (key == KeyEvent.VK_SPACE && !game.isPlaying()) {
            game.restart();
        } else if (paddleAgent != null) {
            return;
        } else if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) {
            game.setPaddleMovingLeft(true);
        } else if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) {
            game.setPaddleMovingRight(true);
        }
    }

    @Override
    public void keyReleased(KeyEvent event) {
        if (paddleAgent != null) {
            return;
        }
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
