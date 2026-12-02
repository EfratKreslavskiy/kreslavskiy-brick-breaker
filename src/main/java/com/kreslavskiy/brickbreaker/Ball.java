package com.kreslavskiy.brickbreaker;

import java.awt.geom.Rectangle2D;

public class Ball {
    private final double radius;
    private double x;
    private double y;
    private double velocityX;
    private double velocityY;

    public Ball(double x, double y, double radius, double velocityX, double velocityY) {
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
    }

    public void move() {
        x += velocityX;
        y += velocityY;
    }

    public Rectangle2D getBounds() {
        double diameter = getDiameter();
        return new Rectangle2D.Double(x - radius, y - radius, diameter, diameter);
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getRadius() {
        return radius;
    }

    public double getDiameter() {
        return radius * 2; // The diameter is twice the radius.
    }

    public double getVelocityX() {
        return velocityX;
    }

    public double getVelocityY() {
        return velocityY;
    }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void setVelocity(double velocityX, double velocityY) {
        this.velocityX = velocityX;
        this.velocityY = velocityY;
    }

    public void bounceHorizontally() {
        velocityX = -velocityX;
    }

    public void bounceVertically() {
        velocityY = -velocityY;
    }

    public void bounceOffPaddle(double hitPosition) {
        double speed = Math.hypot(velocityX, velocityY);
        // A centered hit travels straight up; edge hits can deflect up to 60 degrees.
        double angle = hitPosition * Math.toRadians(60);
        velocityX = speed * Math.sin(angle);
        velocityY = -speed * Math.cos(angle);
    }
}
