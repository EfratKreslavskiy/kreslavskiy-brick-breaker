package com.kreslavskiy.brickbreaker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class BrickBreakerGameTest {
    @Test
    void startsWithAllBricksAndAnActiveGame() {
        BrickBreakerGame game = new BrickBreakerGame();

        assertTrue(game.isPlaying());
        assertEquals(50, game.getBricks().size());
    }

    @Test
    void updatesPaddleMovementFromInputState() {
        BrickBreakerGame game = new BrickBreakerGame();
        int startingX = game.getPaddle().getX();

        game.setPaddleMovingLeft(true);
        game.update();

        assertEquals(startingX - 7, game.getPaddle().getX());
    }

    @Test
    void startsWithBallOnPaddleAndMovingUpAtAnAngle() {
        BrickBreakerGame game = new BrickBreakerGame();
        Paddle paddle = game.getPaddle();
        Ball ball = game.getBall();

        assertTrue(paddle.getX() >= 0);
        assertTrue(paddle.getX() + paddle.getWidth() <= game.getBoardWidth());
        assertTrue(ball.getX() - ball.getRadius() >= paddle.getX());
        assertTrue(ball.getX() + ball.getRadius() <= paddle.getX() + paddle.getWidth());
        assertEquals(paddle.getY() - ball.getRadius(), ball.getY());
        assertTrue(ball.getVelocityY() < 0);
        assertNotEquals(0.0, ball.getVelocityX());
    }

    @Test
    void differentRandomSeedsProduceDifferentStartingPositions() {
        BrickBreakerGame firstGame = new BrickBreakerGame(new Random(1));
        BrickBreakerGame secondGame = new BrickBreakerGame(new Random(2));

        assertNotEquals(firstGame.getPaddle().getX(), secondGame.getPaddle().getX());
        assertNotEquals(firstGame.getBall().getX(), secondGame.getBall().getX());
    }

    @Test
    void losesAfterThreeMissesAndRestartsEachRemainingLifeOnThePaddle() {
        BrickBreakerGame game = new BrickBreakerGame(new Random(3));
        assertEquals(3, game.getLives());

        for (int livesRemaining = 2; livesRemaining >= 0; livesRemaining--) {
            Ball ball = game.getBall();
            ball.bounceVertically();
            ball.setPosition(ball.getX(), game.getBoardHeight() + ball.getRadius());
            game.update();

            assertEquals(livesRemaining, game.getLives());
            if (livesRemaining > 0) {
                assertTrue(game.isPlaying());
                assertEquals(50, game.getBricks().size());
                assertEquals(game.getPaddle().getY() - ball.getRadius(), game.getBall().getY());
            } else {
                assertFalse(game.isPlaying());
            }
        }

        game.restart();
        assertEquals(3, game.getLives());
        assertTrue(game.isPlaying());
    }

    @Test
    void awardsOneHundredPointsForBreakingABrick() {
        BrickBreakerGame game = new BrickBreakerGame(new Random(5));
        Brick brick = game.getBricks().get(0);
        Ball ball = game.getBall();
        double brickCenterX = brick.getBounds().getCenterX();

        ball.setPosition(brickCenterX, brick.getBounds().getY() - ball.getRadius() - 0.1);
        ball.setVelocity(0, 1);
        game.update();

        assertEquals(100, game.getScore());
        assertEquals(49, game.getBricks().size());
    }

    @Test
    void endsAfterMoreThanFivePaddleHitsWithoutBreakingBricks() {
        BrickBreakerGame game = new BrickBreakerGame(new Random(6));

        for (int hit = 0; hit < 6; hit++) {
            Ball ball = game.getBall();
            ball.setPosition(
                game.getPaddle().getBounds().getCenterX(),
                game.getPaddle().getY() - ball.getRadius() - 0.1
            );
            ball.setVelocity(0, 1);
            game.update();
        }

        assertEquals(60, game.getScore());
        assertEquals(50, game.getBricks().size());
        assertFalse(game.isPlaying());
    }

    @Test
    void breakingBrickResetsPaddleHitLimit() {
        BrickBreakerGame game = new BrickBreakerGame(new Random(8));

        for (int hit = 0; hit < 5; hit++) {
            Ball ball = game.getBall();
            ball.setPosition(
                game.getPaddle().getBounds().getCenterX(),
                game.getPaddle().getY() - ball.getRadius() - 0.1
            );
            ball.setVelocity(0, 1);
            game.update();
        }

        Brick brick = game.getBricks().get(0);
        Ball ball = game.getBall();
        ball.setPosition(brick.getBounds().getCenterX(), brick.getBounds().getY() - ball.getRadius() - 0.1);
        ball.setVelocity(0, 1);
        game.update();

        ball = game.getBall();
        ball.setPosition(
            game.getPaddle().getBounds().getCenterX(),
            game.getPaddle().getY() - ball.getRadius() - 0.1
        );
        ball.setVelocity(0, 1);
        game.update();

        assertEquals(160, game.getScore());
        assertTrue(game.isPlaying());
    }
}
