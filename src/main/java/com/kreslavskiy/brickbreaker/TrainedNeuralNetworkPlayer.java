package com.kreslavskiy.brickbreaker;

import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.SwingUtilities;
import org.neuroph.core.NeuralNetwork;

public class TrainedNeuralNetworkPlayer {
    private static final Path DEFAULT_NETWORK_PATH =
        Path.of("build", "brick-breaker-best.nnet");

    public static void main(String[] args) {
        Path networkPath = args.length == 0 ? DEFAULT_NETWORK_PATH : Path.of(args[0]);
        if (!Files.isRegularFile(networkPath)) {
            throw new IllegalStateException(
                "No trained network found at " + networkPath.toAbsolutePath()
                    + ". Run GeneticAlgorithmTrainer first."
            );
        }

        NeuralNetwork<?> neuralNetwork = NeuralNetwork.createFromFile(networkPath.toFile());
        NeurophPaddleAgent paddleAgent = new NeurophPaddleAgent(neuralNetwork);
        SwingUtilities.invokeLater(() -> {
            BrickBreaker game = new BrickBreaker(paddleAgent);
            game.setVisible(true);
            game.requestGameFocus();
        });
    }
}
