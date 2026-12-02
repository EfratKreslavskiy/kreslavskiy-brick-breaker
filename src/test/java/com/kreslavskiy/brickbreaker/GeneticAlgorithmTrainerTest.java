package com.kreslavskiy.brickbreaker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.neuroph.core.NeuralNetwork;

class GeneticAlgorithmTrainerTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void trainsSmallPopulationAndSavesLoadableBestNetwork() throws Exception {
        Path networkFile = temporaryDirectory.resolve("best-network.nnet");
        GeneticAlgorithmTrainer trainer = new GeneticAlgorithmTrainer(8, 2, 100, 7);
        List<GeneticAlgorithmTrainer.TrainingProgress> progressUpdates = new ArrayList<>();
        List<BrickBreakerGame> displayedGames = new ArrayList<>();

        GeneticAlgorithmTrainer.TrainingResult result = trainer.train(
            networkFile,
            progressUpdates::add,
            displayedGames::add
        );

        assertTrue(result.getNetworkFile().isFile());
        assertEquals(networkFile.toAbsolutePath(), result.getNetworkFile().toPath());
        assertTrue(result.getFitness() >= 0);
        assertTrue(result.getGeneration() >= 1);

        NeuralNetwork<?> savedNetwork = NeuralNetwork.createFromFile(result.getNetworkFile());
        assertEquals(6, savedNetwork.getInputsCount());
        assertEquals(3, savedNetwork.getOutputsCount());
        assertEquals("Left", savedNetwork.getOutputLabels()[0]);
        assertEquals("Right", savedNetwork.getOutputLabels()[1]);
        assertEquals("Stay", savedNetwork.getOutputLabels()[2]);

        GeneticAlgorithmTrainer.TrainingProgress lastProgress =
            progressUpdates.get(progressUpdates.size() - 1);
        assertEquals(2, lastProgress.getGeneration());
        assertEquals(2, lastProgress.getGenerationCount());
        assertEquals(16, lastProgress.getTotalNetworksEvaluated());
        assertEquals(16, lastProgress.getTotalNetworkCount());
        assertTrue(displayedGames.size() > 0);
    }
}
