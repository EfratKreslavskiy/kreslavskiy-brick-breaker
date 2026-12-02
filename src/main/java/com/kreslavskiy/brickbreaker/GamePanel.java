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
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.Timer;

public class GamePanel extends JPanel implements ActionListener, KeyListener {
    private static final int BOARD_WIDTH = 800;
    private static final int BOARD_HEIGHT = 600;
    private static final int PADDLE_WIDTH = 110;
    private static final int PADDLE_HEIGHT = 14;
    private static final int BRICK_COLUMNS = 10;
    private static final int BRICK_ROWS = 5;
    private static final int BRICK_WIDTH = 66;
    private static final int BRICK_HEIGHT = 22;
    private static final int BRICK_GAP = 8;
    private static final int BRICK_TOP = 76;
    private static final Color BACKGROUND = new Color(14, 22, 46);
    private static final Color[] BRICK_COLORS = {
        new Color(255, 91, 112),
        new Color(255, 157, 82),
        new Color(255, 211, 92),
        new Color(81, 214, 174),
        new Color(93, 161, 255)
    };

    private final Timer timer;
    private final List<Brick> bricks;
    private Paddle paddle;
    private Ball ball;
    private boolean leftPressed;
    private boolean rightPressed;
    private GameState gameState;

    public GamePanel() {
        setPreferredSize(new Dimension(BOARD_WIDTH, BOARD_HEIGHT));
        setBackground(BACKGROUND);
        setFocusable(true);
        addKeyListener(this);
        bricks = new ArrayList<>();
        // A 16 ms tick is approximately 60 game updates per second.
        timer = new Timer(16, this);
        startNewGame();
        timer.start();
    }

    private void startNewGame() {
        // Center the paddle, keep it 54 px above the floor, and move it 7 px per update.
        paddle = new Paddle(
            (BOARD_WIDTH - PADDLE_WIDTH) / 2,
            BOARD_HEIGHT - 54,
            PADDLE_WIDTH,
            PADDLE_HEIGHT,
            7
        );
        // Horizontally center the ball; start it 75 px above the floor, moving 4 px per tick.
        ball = new Ball(
            BOARD_WIDTH / 2.0,
            BOARD_HEIGHT - 75,
            9,
            4,
            -4
        );
        bricks.clear();
        // Leave a 26 px left margin and start the brick rows 76 px below the header.
        for (int row = 0; row < BRICK_ROWS; row++) {
            for (int column = 0; column < BRICK_COLUMNS; column++) {
                int x = 26 + column * (BRICK_WIDTH + BRICK_GAP);
                int y = BRICK_TOP + row * (BRICK_HEIGHT + BRICK_GAP);
                bricks.add(new Brick(x, y, BRICK_WIDTH, BRICK_HEIGHT, BRICK_COLORS[row]));
            }
        }
        leftPressed = false;
        rightPressed = false;
        gameState = GameState.PLAYING;
        repaint();
    }

    private void updateGame() {
        if (gameState != GameState.PLAYING) {
            return;
        }

        if (leftPressed) {
            paddle.moveLeft();
        }
        if (rightPressed) {
            paddle.moveRight();
        }
        paddle.keepInside(BOARD_WIDTH);

        double previousX = ball.getX();
        double previousY = ball.getY();
        ball.move();
        bounceOffWalls();
        bounceOffPaddle();
        checkBrickCollisions(previousX, previousY);

        if (ball.getY() - ball.getRadius() > BOARD_HEIGHT) {
            gameState = GameState.LOST;
        } else if (bricks.isEmpty()) {
            gameState = GameState.WON;
        }
    }

    private void bounceOffWalls() {
        double radius = ball.getRadius();
        if (ball.getX() - radius < 0) {
            // Zero is the left/top edge; reposition the ball at the wall before reversing it.
            ball.setPosition(radius, ball.getY());
            ball.bounceHorizontally();
        } else if (ball.getX() + radius > BOARD_WIDTH) {
            ball.setPosition(BOARD_WIDTH - radius, ball.getY());
            ball.bounceHorizontally();
        }
        if (ball.getY() - radius < 0) {
            ball.setPosition(ball.getX(), radius);
            ball.bounceVertically();
        }
    }

    private void bounceOffPaddle() {
        Rectangle2D ballBounds = ball.getBounds();
        Rectangle2D paddleBounds = paddle.getBounds();
        if (ball.getVelocityY() > 0 && ballBounds.intersects(paddleBounds)) {
            // The normalized impact point maps the paddle center to zero and the edges to +/-1.
            double hitPosition = paddle.getNormalizedHitPosition(ball.getX());
            hitPosition = Math.max(-1, Math.min(1, hitPosition));
            ball.setPosition(ball.getX(), paddle.getY() - ball.getRadius());
            ball.bounceOffPaddle(hitPosition);
        }
    }

    private void checkBrickCollisions(double previousX, double previousY) {
        Iterator<Brick> iterator = bricks.iterator();
        while (iterator.hasNext()) {
            Brick brick = iterator.next();
            Rectangle2D brickBounds = brick.getBounds();
            if (ball.getBounds().intersects(brickBounds)) {
                if (previousY + ball.getRadius() <= brickBounds.getY()
                    || previousY - ball.getRadius() >= brickBounds.getMaxY()) {
                    ball.bounceVertically();
                } else if (previousX + ball.getRadius() <= brickBounds.getX()
                    || previousX - ball.getRadius() >= brickBounds.getMaxX()) {
                    ball.bounceHorizontally();
                } else {
                    ball.bounceVertically();
                }
                iterator.remove();
                break;
            }
        }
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
        if (gameState != GameState.PLAYING) {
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
        canvas.drawString("BRICKS LEFT  " + bricks.size(), 28, 36);
        canvas.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        canvas.setColor(new Color(145, 162, 199));
        // Place the control hint 170 px from the right edge, aligned with the counter.
        canvas.drawString(
            "MOVE  ← →  /  A D",
            BOARD_WIDTH - 170,
            35
        );

        // The 1 px divider sits 50 px down, leaving 24 px margins on each side.
        canvas.setColor(new Color(56, 70, 105));
        canvas.setStroke(new BasicStroke(1));
        canvas.drawLine(24, 50, BOARD_WIDTH - 24, 50);
    }

    private void drawBricks(Graphics2D canvas) {
        for (Brick brick : bricks) {
            Rectangle2D bounds = brick.getBounds();
            canvas.setColor(brick.getColor());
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
        Rectangle2D bounds = paddle.getBounds();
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
        canvas.fillRect(0, 0, BOARD_WIDTH, BOARD_HEIGHT);
        // Use a larger 42 px title to make the final state easy to spot.
        canvas.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 42));
        canvas.setColor(gameState == GameState.WON ? new Color(105, 239, 190) : Color.WHITE);
        String title = gameState == GameState.WON ? "YOU WIN!" : "GAME OVER";
        int titleWidth = canvas.getFontMetrics().stringWidth(title);
        // Center the title; place it 12 px above the board's vertical midpoint.
        canvas.drawString(
            title,
            (BOARD_WIDTH - titleWidth) / 2,
            BOARD_HEIGHT / 2 - 12
        );
        // Place the 17 px prompt 28 px below the board's vertical midpoint.
        canvas.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17));
        canvas.setColor(new Color(190, 201, 224));
        String prompt = "Press Space to play again";
        int promptWidth = canvas.getFontMetrics().stringWidth(prompt);
        canvas.drawString(
            prompt,
            (BOARD_WIDTH - promptWidth) / 2,
            BOARD_HEIGHT / 2 + 28
        );
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        updateGame();
        repaint();
    }

    @Override
    public void keyPressed(KeyEvent event) {
        int key = event.getKeyCode();
        if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) {
            leftPressed = true;
        } else if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) {
            rightPressed = true;
        } else if (key == KeyEvent.VK_SPACE && gameState != GameState.PLAYING) {
            startNewGame();
        }
    }

    @Override
    public void keyReleased(KeyEvent event) {
        int key = event.getKeyCode();
        if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) {
            leftPressed = false;
        } else if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) {
            rightPressed = false;
        }
    }

    @Override
    public void keyTyped(KeyEvent event) {
    }

    private enum GameState {
        PLAYING,
        WON,
        LOST
    }
}
