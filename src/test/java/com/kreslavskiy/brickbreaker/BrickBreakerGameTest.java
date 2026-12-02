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
}
