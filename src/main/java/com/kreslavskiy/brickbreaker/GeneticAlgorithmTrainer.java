package com.kreslavskiy.brickbreaker;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import org.neuroph.core.NeuralNetwork;
import org.neuroph.nnet.MultiLayerPerceptron;
import org.neuroph.util.TransferFunctionType;

public class GeneticAlgorithmTrainer {
    private static final int POPULATION_SIZE = 1000;
    private static final int GENERATION_COUNT = 75;
    private static final int INPUT_COUNT = 6;
    private static final int HIDDEN_NEURON_COUNT = 8;
    private static final int OUTPUT_COUNT = 3;
    private static final int MAX_GAME_TICKS = 5000;
    private static final int ELITE_COUNT = 50;
    private static final int TOURNAMENT_SIZE = 5;
    private static final double MUTATION_RATE = 0.1;
    private static final double MUTATION_STRENGTH = 0.25;
    private static final double MAX_WEIGHT_MAGNITUDE = 5;
    private static final long DEFAULT_RANDOM_SEED = 1;
    private static final long EPISODE_RANDOM_SEED = 41041;

    private final int populationSize;
    private final int generationCount;
    private final int maxGameTicks;
    private final Random random;
    private final NeuralNetwork<?> neuralNetwork;
    private final NeurophPaddleAgent paddleAgent;

    public GeneticAlgorithmTrainer() {
        this(POPULATION_SIZE, GENERATION_COUNT, MAX_GAME_TICKS, DEFAULT_RANDOM_SEED);
    }

    GeneticAlgorithmTrainer(int populationSize, int generationCount, int maxGameTicks, long seed) {
        this.populationSize = populationSize;
        this.generationCount = generationCount;
        this.maxGameTicks = maxGameTicks;
        random = new Random(seed);
        neuralNetwork = new MultiLayerPerceptron(
            TransferFunctionType.TANH,
            INPUT_COUNT,
            HIDDEN_NEURON_COUNT,
            OUTPUT_COUNT
        );
        neuralNetwork.setLabel("Brick Breaker Paddle Agent");
        neuralNetwork.setOutputLabels(new String[] {"Left", "Right", "Stay"});
        paddleAgent = new NeurophPaddleAgent(neuralNetwork);
    }

    public static void main(String[] args) throws IOException {
        Path outputPath = args.length == 0
            ? Path.of("build", "brick-breaker-best.nnet")
            : Path.of(args[0]);
        new GeneticAlgorithmTrainer().train(outputPath);
    }

    public TrainingResult train(Path outputPath) throws IOException {
        Individual[] population = createInitialPopulation();
        Individual best = null;
        int bestGeneration = 0;

        for (int generation = 1; generation <= generationCount; generation++) {
            evaluate(population);
            Arrays.sort(population, Comparator.comparingInt(Individual::getFitness).reversed());
            if (best == null || population[0].fitness > best.fitness) {
                best = population[0].copy();
                bestGeneration = generation;
            }

            System.out.printf(
                "Generation %d/%d: best score %d, overall best %d%n",
                generation,
                generationCount,
                population[0].fitness,
                best.fitness
            );
            if (generation < generationCount) {
                population = createNextGeneration(population);
            }
        }

        Path absolutePath = outputPath.toAbsolutePath();
        Files.createDirectories(absolutePath.getParent());
        neuralNetwork.setWeights(best.weights);
        neuralNetwork.save(absolutePath.toString());
        System.out.printf(
            "Saved best Neuroph network (score %d, generation %d) to %s%n",
            best.fitness,
            bestGeneration,
            absolutePath
        );
        return new TrainingResult(best.fitness, bestGeneration, absolutePath);
    }

    private Individual[] createInitialPopulation() {
        Individual[] population = new Individual[populationSize];
        int weightCount = neuralNetwork.getWeights().length;
        for (int index = 0; index < population.length; index++) {
            double[] weights = new double[weightCount];
            for (int weight = 0; weight < weights.length; weight++) {
                weights[weight] = random.nextDouble() * 2 - 1;
            }
            population[index] = new Individual(weights);
        }
        return population;
    }

    private void evaluate(Individual[] population) {
        for (Individual individual : population) {
            neuralNetwork.setWeights(individual.weights);
            BrickBreakerGame game = new BrickBreakerGame(new Random(EPISODE_RANDOM_SEED));
            int tick = 0;
            while (game.isPlaying() && tick < maxGameTicks) {
                NeurophPaddleAgent.Action action = paddleAgent.chooseAction(game);
                game.setPaddleMovingLeft(action == NeurophPaddleAgent.Action.LEFT);
                game.setPaddleMovingRight(action == NeurophPaddleAgent.Action.RIGHT);
                game.update();
                tick++;
            }
            individual.fitness = game.getScore();
        }
    }

    private Individual[] createNextGeneration(Individual[] population) {
        int eliteCount = Math.min(ELITE_COUNT, Math.max(1, populationSize / 20));
        Individual[] nextGeneration = new Individual[populationSize];
        for (int index = 0; index < eliteCount; index++) {
            nextGeneration[index] = population[index].copy();
        }
        for (int index = eliteCount; index < nextGeneration.length; index++) {
            Individual firstParent = selectParent(population);
            Individual secondParent = selectParent(population);
            nextGeneration[index] = createChild(firstParent, secondParent);
        }
        return nextGeneration;
    }

    private Individual selectParent(Individual[] population) {
        Individual bestCandidate = population[random.nextInt(population.length)];
        for (int candidate = 1; candidate < TOURNAMENT_SIZE; candidate++) {
            Individual contender = population[random.nextInt(population.length)];
            if (contender.fitness > bestCandidate.fitness) {
                bestCandidate = contender;
            }
        }
        return bestCandidate;
    }

    private Individual createChild(Individual firstParent, Individual secondParent) {
        double[] weights = new double[firstParent.weights.length];
        for (int index = 0; index < weights.length; index++) {
            double inheritedWeight = random.nextBoolean()
                ? firstParent.weights[index]
                : secondParent.weights[index];
            if (random.nextDouble() < MUTATION_RATE) {
                inheritedWeight += random.nextGaussian() * MUTATION_STRENGTH;
            }
            weights[index] = Math.max(
                -MAX_WEIGHT_MAGNITUDE,
                Math.min(MAX_WEIGHT_MAGNITUDE, inheritedWeight)
            );
        }
        return new Individual(weights);
    }

    private static class Individual {
        private final double[] weights;
        private int fitness;

        Individual(double[] weights) {
            this.weights = weights;
        }

        int getFitness() {
            return fitness;
        }

        Individual copy() {
            Individual copy = new Individual(weights.clone());
            copy.fitness = fitness;
            return copy;
        }
    }

    public static class TrainingResult {
        private final int fitness;
        private final int generation;
        private final Path networkPath;

        TrainingResult(int fitness, int generation, Path networkPath) {
            this.fitness = fitness;
            this.generation = generation;
            this.networkPath = networkPath;
        }

        public int getFitness() {
            return fitness;
        }

        public int getGeneration() {
            return generation;
        }

        public File getNetworkFile() {
            return networkPath.toFile();
        }
    }
}
