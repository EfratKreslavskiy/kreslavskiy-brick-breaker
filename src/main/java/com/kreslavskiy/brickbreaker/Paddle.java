package com.kreslavskiy.brickbreaker;

import java.awt.Rectangle;

public class Paddle {
    private final int width;
    private final int height;
    private final int speed;
    private int x;
    private final int y;

    public Paddle(int x, int y, int width, int height, int speed) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.speed = speed;
    }

    public void moveLeft() {
        x -= speed;
    }

    public void moveRight() {
        x += speed;
    }

    public void keepInside(int boardWidth) {
        // Clamp the paddle's left edge so it stays between the board's left and right edges.
        x = Math.max(0, Math.min(x, boardWidth - width));
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, width, height);
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public double getNormalizedHitPosition(double positionX) {
        // Divide the distance from the center by half the width, mapping the paddle edges to +/-1.
        double halfWidth = width / 2.0;
        double centerX = x + halfWidth;
        return (positionX - centerX) / halfWidth;
    }
}
