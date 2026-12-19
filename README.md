# Snake Game

A snake game for desktop, made with Java and JavaFX.

![Snake Game](screenshot.png)

## Features

- A main menu with a demo snake that plays by itself, and a short how-to-play page
- Rocks on the field: 5 at the start, then more over time, up to 15. A blinking "!" shows where the next one lands
- Apples give 10 points, stars give 100
- The snake gets faster after every 5 foods
- Smooth movement, with small effects when you eat or crash
- Score, level and a high score that is saved between games

## Controls

| Key | Action |
|---|---|
| Arrow keys or WASD | Move (also starts the game) |
| Space or P | Pause or resume |
| R | Restart |
| Esc | Pause, or back to the menu |

The game also pauses by itself when you switch to another window.

In the menu, use the arrow keys or W/S to choose, and Enter or Space to select.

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
| `Autopilot.java` | Steers the demo snake in the menu |
| `SnakeGame.java` | The window. Switches between the menu and the game, and keeps the high score |
| `MenuScreen.java` | The main menu, how-to-play page and demo |
| `GameScreen.java` | The board, the score panel, and the ready, pause and game over cards |
| `BoardRenderer.java` | Draws the board, rocks, food, snake and effects |
| `Effects.java` | Particles, score pop-ups and screen shake |
| `Theme.java`, `style.css` | Colors and fonts |
| `GameTest.java` | Tests for the rules |

## Fonts

The game uses [Archivo Black](https://github.com/Omnibus-Type/ArchivoBlack) and [Space Mono](https://github.com/googlefonts/spacemono), both under the SIL Open Font License. Their license files are in `src/main/resources/fonts`.

## License

MIT, see [LICENSE](LICENSE).
