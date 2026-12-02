package com.kreslavskiy.brickbreaker;

import java.awt.Color;
import java.awt.Rectangle;

public class Brick {
    private final Rectangle bounds;
    private final Color color;

    public Brick(int x, int y, int width, int height, Color color) {
        bounds = new Rectangle(x, y, width, height);
        this.color = color;
    }

    public Rectangle getBounds() {
        return bounds;
    }

    public Color getColor() {
        return color;
    }
}
