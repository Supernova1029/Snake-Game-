# Snake Game

A snake game for desktop, made with Java and JavaFX.

![Snake Game](screenshot.png)

## Features

- Rocks on the field: 5 at the start, and a new one every 10 seconds, up to 15
- Red food gives 10 points, star food gives 100
- The snake gets faster after every 5 foods
- Score and high score (the high score resets when you close the game)
- Pause, restart and a game over screen

## Controls

| Key | Action |
|---|---|
| Arrow keys or WASD | Move |
| Space | Pause or resume |
| R | Restart |
| Esc | Exit |

## Run it

You need a JDK (17 or newer) and [JavaFX](https://openjfx.io).

The easiest way is a JavaFX project in IntelliJ IDEA. Put the files here:

```
src/main/java/ta/tugasakhir/Launcher.java
src/main/java/ta/tugasakhir/SnakeGame.java
src/main/resources/style.css
```

Then run `Launcher`.
