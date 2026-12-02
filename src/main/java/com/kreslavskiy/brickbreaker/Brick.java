package com.kreslavskiy.brickbreaker;

import java.awt.Rectangle;

public class Brick {
    private final Rectangle bounds;
    private final int row;

    public Brick(int x, int y, int width, int height, int row) {
        bounds = new Rectangle(x, y, width, height);
        this.row = row;
    }

    public Rectangle getBounds() {
        return bounds;
    }

    public int getRow() {
        return row;
    }
}
