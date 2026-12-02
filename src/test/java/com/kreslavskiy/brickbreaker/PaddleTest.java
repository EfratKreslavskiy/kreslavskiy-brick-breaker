package com.kreslavskiy.brickbreaker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PaddleTest {
    @Test
    void remainsInsideBoardAfterMovingPastEitherEdge() {
        Paddle paddle = new Paddle(0, 500, 100, 14, 8);

        paddle.moveLeft();
        paddle.keepInside(800);
        assertEquals(0, paddle.getX());

        paddle.moveRight();
        paddle.keepInside(800);
        assertEquals(8, paddle.getX());

        paddle = new Paddle(800, 500, 100, 14, 8);
        paddle.keepInside(800);
        assertEquals(700, paddle.getX());
    }

    @Test
    void normalizesImpactPositionFromCenterToPaddleEdges() {
        Paddle paddle = new Paddle(100, 500, 100, 14, 8);

        assertEquals(-1.0, paddle.getNormalizedHitPosition(100), 0.0001);
        assertEquals(0.0, paddle.getNormalizedHitPosition(150), 0.0001);
        assertEquals(1.0, paddle.getNormalizedHitPosition(200), 0.0001);
    }
}
