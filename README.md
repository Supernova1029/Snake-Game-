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

You need a JDK (17 or newer) and [JavaFX](https://openjfx.io).

The easiest way is a JavaFX project in IntelliJ IDEA. Put the files here:

```
src/main/java/ta/tugasakhir/Launcher.java
src/main/java/ta/tugasakhir/SnakeGame.java
src/main/resources/style.css
```

Then run `Launcher`.
