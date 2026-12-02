package com.kreslavskiy.brickbreaker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BallTest {
    @Test
    void paddleBounceAlwaysSendsBallUpwardAndChangesItsAngle() {
        Ball ball = new Ball(100, 100, 9, 4, 4);

        ball.bounceOffPaddle(1);

        assertTrue(ball.getVelocityY() < 0);
        assertTrue(ball.getVelocityX() > 0);
        assertEquals(Math.hypot(4, 4), Math.hypot(ball.getVelocityX(), ball.getVelocityY()), 0.0001);
    }

}
