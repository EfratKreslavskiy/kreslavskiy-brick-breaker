package com.kreslavskiy.brickbreaker;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TrainedNeuralNetworkPlayerTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void reportsWhenNoSavedNetworkExists() {
        Path missingNetwork = temporaryDirectory.resolve("missing-network.nnet");

        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> TrainedNeuralNetworkPlayer.main(new String[] {missingNetwork.toString()})
        );

        assertTrue(exception.getMessage().contains("Run GeneticAlgorithmTrainer first."));
    }
}
