# Brick Breaker

A simple object-oriented Brick Breaker game built with Java Swing.

Move the paddle with the left/right arrow keys or **A**/**D**. Break every brick
to win, and press **Space** to play again after winning or losing.

## Run

With Java 17 or newer:

```shell
./gradlew run
```

On Windows, use `gradlew.bat run`.

## Train a neural-network player

The Neuroph-backed genetic algorithm uses six inputs (ball position, paddle position,
and ball velocity) and three outputs (**Left**, **Right**, **Stay**). Fitness adds
100 points per brick and 10 points per paddle hit; a run ends after six paddle hits
without breaking a brick, and resets that streak when a brick is broken. Training defaults to 1,000 networks per generation for
30 generations and saves the best Neuroph network to
`build/brick-breaker-best.nnet`.

Run the trainer with:

```shell
./gradlew trainAgent
```

On Windows, use `gradlew.bat trainAgent`.

Run `./gradlew run` (or `gradlew.bat run` on Windows) to open the game. Neural
network training starts automatically; the paddle and ball show the current
network playing while the HUD displays generation and best-score progress.
Press **N** to run training again after it completes.