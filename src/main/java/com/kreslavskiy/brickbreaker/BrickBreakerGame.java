package com.kreslavskiy.brickbreaker;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class BrickBreakerGame {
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
    private static final int STARTING_LIVES = 3;
    private static final int BRICK_HIT_SCORE = 100;
    private static final int PADDLE_HIT_SCORE = 10;
    private static final int MAX_PADDLE_HITS_WITHOUT_BRICK = 5;

    private final Random random;
    private final List<Brick> bricks;
    private Paddle paddle;
    private Ball ball;
    private int lives;
    private int score;
    private int paddleHitsWithoutBrick;
    private boolean leftPressed;
    private boolean rightPressed;
    private GameState gameState;

    public BrickBreakerGame() {
        this(new Random());
    }

    BrickBreakerGame(Random random) {
        this.random = random;
        bricks = new ArrayList<>();
        restart();
    }

    public void restart() {
        // Pick any paddle position that keeps the full paddle inside the board.
        int paddleX = random.nextInt(BOARD_WIDTH - PADDLE_WIDTH + 1);
        paddle = new Paddle(
            paddleX,
            BOARD_HEIGHT - 54,
            PADDLE_WIDTH,
            PADDLE_HEIGHT,
            7
        );
        lives = STARTING_LIVES;
        score = 0;
        paddleHitsWithoutBrick = 0;
        launchBallFromPaddle();

        bricks.clear();
        // Leave a 26 px left margin and start the brick rows 76 px below the header.
        for (int row = 0; row < BRICK_ROWS; row++) {
            for (int column = 0; column < BRICK_COLUMNS; column++) {
                int x = 26 + column * (BRICK_WIDTH + BRICK_GAP);
                int y = BRICK_TOP + row * (BRICK_HEIGHT + BRICK_GAP);
                bricks.add(new Brick(x, y, BRICK_WIDTH, BRICK_HEIGHT, row));
            }
        }
        leftPressed = false;
        rightPressed = false;
        gameState = GameState.PLAYING;
    }

    private void launchBallFromPaddle() {
        // Keep the ball on the paddle, away from its edges by one ball radius.
        double ballRadius = 9;
        double leftmostBallX = paddle.getX() + ballRadius;
        double rightmostBallX = paddle.getX() + PADDLE_WIDTH - ballRadius;
        double ballX = leftmostBallX + random.nextDouble() * (rightmostBallX - leftmostBallX);

        // Launch upward at a random 25-to-55-degree angle and preserve the original game speed.
        double angle = Math.toRadians(25 + random.nextDouble() * 30);
        if (random.nextBoolean()) {
            angle = -angle;
        }
        double launchSpeed = Math.hypot(4, 4);
        double velocityX = launchSpeed * Math.sin(angle);
        double velocityY = -launchSpeed * Math.cos(angle);
        ball = new Ball(ballX, paddle.getY() - ballRadius, ballRadius, velocityX, velocityY);
    }

    public synchronized void update() {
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

        final double previousX = ball.getX();
        final double previousY = ball.getY();
        ball.move();
        bounceOffWalls();
        bounceOffPaddle();
        checkBrickCollisions(previousX, previousY);

        if (ball.getY() - ball.getRadius() > BOARD_HEIGHT) {
            lives--;
            if (lives == 0) {
                gameState = GameState.LOST;
            } else {
                launchBallFromPaddle();
            }
        } else if (paddleHitsWithoutBrick > MAX_PADDLE_HITS_WITHOUT_BRICK) {
            gameState = GameState.LOST;
        } else if (bricks.isEmpty()) {
            gameState = GameState.WON;
        }
    }

    public void setPaddleMovingLeft(boolean moving) {
        leftPressed = moving;
    }

    public void setPaddleMovingRight(boolean moving) {
        rightPressed = moving;
    }

    public int getBoardWidth() {
        return BOARD_WIDTH;
    }

    public int getBoardHeight() {
        return BOARD_HEIGHT;
    }

    public int getLives() {
        return lives;
    }

    public int getScore() {
        return score;
    }

    public List<Brick> getBricks() {
        return Collections.unmodifiableList(bricks);
    }

    public Paddle getPaddle() {
        return paddle;
    }

    public Ball getBall() {
        return ball;
    }

    public boolean isPlaying() {
        return gameState == GameState.PLAYING;
    }

    public boolean hasWon() {
        return gameState == GameState.WON;
    }

    private void bounceOffWalls() {
        double radius = ball.getRadius();
        if (ball.getX() - radius < 0) {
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
            score += PADDLE_HIT_SCORE;
            paddleHitsWithoutBrick++;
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
                score += BRICK_HIT_SCORE;
                paddleHitsWithoutBrick = 0;
                iterator.remove();
                break;
            }
        }
    }

    private enum GameState {
        PLAYING,
        WON,
        LOST
    }
}
