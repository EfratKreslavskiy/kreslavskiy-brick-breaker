package com.kreslavskiy.brickbreaker;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import java.util.function.Consumer;
import org.neuroph.core.NeuralNetwork;
import org.neuroph.nnet.MultiLayerPerceptron;
import org.neuroph.util.TransferFunctionType;

public class GeneticAlgorithmTrainer {
    private static final int POPULATION_SIZE = 1000;
    private static final int GENERATION_COUNT = 30;
    private static final int INPUT_COUNT = 6;
    private static final int HIDDEN_NEURON_COUNT = 8;
    private static final int OUTPUT_COUNT = 3;
    private static final int LEFT_OUTPUT = 0;
    private static final int RIGHT_OUTPUT = 1;
    private static final int MAX_GAME_TICKS = 5000;
    private static final int GAME_VIEW_UPDATE_INTERVAL = 10;
    private static final int PROGRESS_UPDATE_INTERVAL = 10;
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
    }

    public static void main(String[] args) throws IOException {
        Path outputPath = args.length == 0
            ? Path.of("build", "brick-breaker-best.nnet")
            : Path.of(args[0]);
        new GeneticAlgorithmTrainer().train(outputPath);
    }

    public TrainingResult train(Path outputPath) throws IOException {
        return train(outputPath, progress -> { }, game -> { });
    }

    public TrainingResult train(Path outputPath, Consumer<TrainingProgress> progressListener)
        throws IOException {
        return train(outputPath, progressListener, game -> { });
    }

    public TrainingResult train(
        Path outputPath,
        Consumer<TrainingProgress> progressListener,
        Consumer<BrickBreakerGame> gameListener
    ) throws IOException {
        Individual[] population = createInitialPopulation();
        Individual best = null;
        int bestGeneration = 0;
        int bestScore = 0;

        for (int generation = 1; generation <= generationCount; generation++) {
            evaluate(population, generation, bestScore, progressListener, gameListener);
            Arrays.sort(population, Comparator.comparingInt(Individual::getFitness).reversed());
            if (best == null || population[0].fitness > best.fitness) {
                best = population[0].copy();
                bestGeneration = generation;
                bestScore = best.fitness;
            }

            progressListener.accept(new TrainingProgress(
                generation,
                generationCount,
                populationSize,
                populationSize,
                generation * populationSize,
                generationCount * populationSize,
                population[0].fitness,
                best.fitness
            ));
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

    private void evaluate(
        Individual[] population,
        int generation,
        int bestPreviousScore,
        Consumer<TrainingProgress> progressListener,
        Consumer<BrickBreakerGame> gameListener
    ) {
        int generationBestScore = 0;
        for (int index = 0; index < population.length; index++) {
            Individual individual = population[index];
            neuralNetwork.setWeights(individual.weights);
            BrickBreakerGame game = new BrickBreakerGame(new Random(EPISODE_RANDOM_SEED));
            gameListener.accept(game);
            int tick = 0;
            while (game.isPlaying() && tick < maxGameTicks) {
                double[] input = createInputs(game);
                neuralNetwork.setInput(input);
                neuralNetwork.calculate();
                int action = getBestOutputIndex(neuralNetwork.getOutput());
                game.setPaddleMovingLeft(action == LEFT_OUTPUT);
                game.setPaddleMovingRight(action == RIGHT_OUTPUT);
                game.update();
                tick++;
                if (tick % GAME_VIEW_UPDATE_INTERVAL == 0) {
                    gameListener.accept(game);
                }
            }
            individual.fitness = game.getScore();
            generationBestScore = Math.max(generationBestScore, individual.fitness);

            int networksEvaluated = index + 1;
            if (networksEvaluated % PROGRESS_UPDATE_INTERVAL == 0
                || networksEvaluated == population.length) {
                progressListener.accept(new TrainingProgress(
                    generation,
                    generationCount,
                    networksEvaluated,
                    populationSize,
                    (generation - 1) * populationSize + networksEvaluated,
                    generationCount * populationSize,
                    generationBestScore,
                    Math.max(bestPreviousScore, generationBestScore)
                ));
            }
        }
    }

    private double[] createInputs(BrickBreakerGame game) {
        Ball ball = game.getBall();
        Paddle paddle = game.getPaddle();
        // Normalize positions and velocities to keep the six sensor values in the [-1, 1] range.
        return new double[] {
            normalizePosition(ball.getX(), game.getBoardWidth()),
            normalizePosition(ball.getY(), game.getBoardHeight()),
            normalizePosition(paddle.getX(), game.getBoardWidth()),
            normalizePosition(paddle.getY(), game.getBoardHeight()),
            normalizeVelocity(ball.getVelocityX()),
            normalizeVelocity(ball.getVelocityY())
        };
    }

    private double normalizePosition(double position, int dimension) {
        return position * 2 / dimension - 1;
    }

    private double normalizeVelocity(double velocity) {
        return Math.max(-1, Math.min(1, velocity / 8));
    }

    private int getBestOutputIndex(double[] output) {
        int bestIndex = 0;
        for (int index = 1; index < output.length; index++) {
            if (output[index] > output[bestIndex]) {
                bestIndex = index;
            }
        }
        return bestIndex;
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

    public static class TrainingProgress {
        private final int generation;
        private final int generationCount;
        private final int networksEvaluatedInGeneration;
        private final int populationSize;
        private final int totalNetworksEvaluated;
        private final int totalNetworkCount;
        private final int generationBestScore;
        private final int overallBestScore;

        TrainingProgress(
            int generation,
            int generationCount,
            int networksEvaluatedInGeneration,
            int populationSize,
            int totalNetworksEvaluated,
            int totalNetworkCount,
            int generationBestScore,
            int overallBestScore
        ) {
            this.generation = generation;
            this.generationCount = generationCount;
            this.networksEvaluatedInGeneration = networksEvaluatedInGeneration;
            this.populationSize = populationSize;
            this.totalNetworksEvaluated = totalNetworksEvaluated;
            this.totalNetworkCount = totalNetworkCount;
            this.generationBestScore = generationBestScore;
            this.overallBestScore = overallBestScore;
        }

        public int getGeneration() {
            return generation;
        }

        public int getGenerationCount() {
            return generationCount;
        }

        public int getNetworksEvaluatedInGeneration() {
            return networksEvaluatedInGeneration;
        }

        public int getPopulationSize() {
            return populationSize;
        }

        public int getTotalNetworksEvaluated() {
            return totalNetworksEvaluated;
        }

        public int getTotalNetworkCount() {
            return totalNetworkCount;
        }

        public int getGenerationBestScore() {
            return generationBestScore;
        }

        public int getOverallBestScore() {
            return overallBestScore;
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
