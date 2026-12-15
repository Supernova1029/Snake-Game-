# Snake Game

A snake game for desktop, made with Java and JavaFX.

![Snake Game](screenshot.png)

## Features

- Rocks on the field: 5 at the start, then more over time, up to 15. A blinking "!" shows where the next one lands
- Red food gives 10 points, star food gives 100
- The snake gets faster after every 5 foods
- Smooth movement, with small effects when you eat or crash
- Score, level and a high score that is saved between games
- Start, pause and game over screens

## Controls

| Key | Action |
|---|---|
| Arrow keys or WASD | Move |
| Space | Start, pause or resume |
| R | Restart |
| Esc | Exit |

## Run it

You need a JDK (17 or newer) and [Maven](https://maven.apache.org). Maven downloads JavaFX for you.

```
mvn javafx:run
```

In IntelliJ IDEA, open the folder as a Maven project and run `SnakeGame`.

To run the tests:

```
mvn test
```

## Code

| File | What it does |
|---|---|
| `Game.java` | The rules: moving, eating, rocks and levels. No JavaFX, so it is easy to test |
| `BoardRenderer.java` | Draws the board, rocks, food, snake and effects |
| `Effects.java` | Particles, score pop-ups and screen shake |
| `SnakeGame.java` | The window, buttons, keyboard and high score |
| `GameTest.java` | Tests for the rules |
