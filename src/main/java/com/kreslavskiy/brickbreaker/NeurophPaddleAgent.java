package com.kreslavskiy.brickbreaker;

import org.neuroph.core.NeuralNetwork;

public class NeurophPaddleAgent {
    private static final int LEFT_OUTPUT = 0;
    private static final int RIGHT_OUTPUT = 1;

    private final NeuralNetwork<?> neuralNetwork;

    public NeurophPaddleAgent(NeuralNetwork<?> neuralNetwork) {
        this.neuralNetwork = neuralNetwork;
    }

    public Action chooseAction(BrickBreakerGame game) {
        Ball ball = game.getBall();
        Paddle paddle = game.getPaddle();
        neuralNetwork.setInput(
            normalizePosition(ball.getX(), game.getBoardWidth()),
            normalizePosition(ball.getY(), game.getBoardHeight()),
            normalizePosition(paddle.getX(), game.getBoardWidth()),
            normalizePosition(paddle.getY(), game.getBoardHeight()),
            normalizeVelocity(ball.getVelocityX()),
            normalizeVelocity(ball.getVelocityY())
        );
        neuralNetwork.calculate();
        return getBestAction(neuralNetwork.getOutput());
    }

    private double normalizePosition(double position, int dimension) {
        return position * 2 / dimension - 1;
    }

    private double normalizeVelocity(double velocity) {
        return Math.max(-1, Math.min(1, velocity / 8));
    }

    private Action getBestAction(double[] output) {
        int bestIndex = 0;
        for (int index = 1; index < output.length; index++) {
            if (output[index] > output[bestIndex]) {
                bestIndex = index;
            }
        }
        if (bestIndex == LEFT_OUTPUT) {
            return Action.LEFT;
        }
        if (bestIndex == RIGHT_OUTPUT) {
            return Action.RIGHT;
        }
        return Action.STAY;
    }

    public enum Action {
        LEFT,
        RIGHT,
        STAY
    }
}
