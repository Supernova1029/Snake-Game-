package ta.tugasakhir;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.Random;

/* Layar permainan: papan, skor di samping, dan kartu untuk mulai, jeda dan kalah */
class GameScreen implements Screen {

    private final SnakeGame app;
    private final Random random = new Random();
    private final Game game = new Game(random);
    private final Effects effects = new Effects(random);
    private final BoardRenderer renderer;
    private final VBox root;

    private final Label scoreValue = Ui.label("0", "score-value");
    private final Label bestValue = Ui.label("0", "stat-value");
    private final Label levelValue = Ui.label("1", "stat-value");
    private final Label lengthValue = Ui.label("3", "stat-value");
    private final Button pauseButton = Ui.button("Pause", this::togglePause);
    private final StackPane overlay = new StackPane();

    GameScreen(SnakeGame app) {
        this.app = app;

        Canvas canvas = new Canvas(BoardRenderer.BOARD_WIDTH, BoardRenderer.BOARD_HEIGHT);
        renderer = new BoardRenderer(canvas.getGraphicsContext2D());
        overlay.getStyleClass().add("overlay");
        StackPane frame = new StackPane(canvas, overlay);
        frame.getStyleClass().add("board-frame");
        frame.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        HBox top = new HBox(10, Ui.label("SNAKE", "game-title"), Ui.spacer(), pauseButton,
                Ui.button("Menu", app::showMenu));
        top.setAlignment(Pos.CENTER_LEFT);

        HBox middle = new HBox(28, frame, createSidebar());
        middle.setAlignment(Pos.TOP_LEFT);

        root = new VBox(20, top, middle);
        root.getStyleClass().add("game-screen");
        root.setAlignment(Pos.CENTER);

        game.setListener(new Game.Listener() {
            @Override
            public void foodEaten(Food food) {
                effects.celebrate(food);
                updateStats();
            }

            @Override
            public void gameOver() {
                effects.shake();
                boolean newBest = app.recordScore(game.score());
                showGameOver(newBest);
            }
        });
    }

    private VBox createSidebar() {
        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);
        VBox keys = new VBox(8, Ui.label("KEYS", "caption"),
                Ui.keyRow("Arrows / WASD", "move"),
                Ui.keyRow("Space", "pause"),
                Ui.keyRow("R", "restart"),
                Ui.keyRow("Esc", "menu"));

        VBox sidebar = new VBox(6, Ui.label("SCORE", "caption"), scoreValue,
                Ui.statRow("Best", bestValue),
                Ui.statRow("Level", levelValue),
                Ui.statRow("Length", lengthValue),
                grow, keys);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefHeight(BoardRenderer.BOARD_HEIGHT + 12);
        return sidebar;
    }

    /* Papan baru, menunggu pemain menekan tombol arah */
    void ready() {
        game.ready();
        effects.clear();
        updateStats();
        pauseButton.setText("Pause");
        showCard("Ready?", "Steer with the arrow keys or WASD. Press one to start.",
                Ui.button("Start", this::start, "primary"));
        // Di pojok kanan bawah, supaya ular di sebelah kiri tetap terlihat
        StackPane.setAlignment(overlay.getChildren().get(0), Pos.BOTTOM_RIGHT);
    }

    private void start() {
        game.start();
        effects.clear();
        updateStats();
        pauseButton.setText("Pause");
        overlay.setVisible(false);
    }

    private void togglePause() {
        game.togglePause();
        if (game.state() == Game.State.PAUSED) {
            pauseButton.setText("Resume");
            showCard("Paused", null, Ui.button("Resume", this::togglePause, "primary"), Ui.button("Menu", app::showMenu));
        } else if (game.state() == Game.State.PLAYING) {
            pauseButton.setText("Pause");
            overlay.setVisible(false);
        }
    }

    private void showGameOver(boolean newBest) {
        VBox lines = new VBox(4,
                Ui.statRow("Score", Ui.label(String.valueOf(game.score()), "stat-value")),
                Ui.statRow("Best", Ui.label(String.valueOf(app.highScore()), "stat-value")));
        if (newBest) lines.getChildren().add(0, Ui.label("NEW BEST", "tag", "tag-hot"));
        showCard("Game over", lines,
                Ui.button("Play again", this::start, "primary"), Ui.button("Menu", app::showMenu));
    }

    private void showCard(String title, Object body, Button... buttons) {
        VBox card = new VBox(14, Ui.label(title, "card-title"));
        if (body instanceof String) {
            Label text = Ui.label((String) body, "card-text");
            text.setWrapText(true);
            card.getChildren().add(text);
        } else if (body instanceof Node) {
            card.getChildren().add((Node) body);
        }
        HBox row = new HBox(10, buttons);
        row.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().add(row);
        card.getStyleClass().add("card");
        card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        StackPane.setMargin(card, new Insets(24));
        overlay.getChildren().setAll(card);
        overlay.setVisible(true);
    }

    private void updateStats() {
        scoreValue.setText(String.valueOf(game.score()));
        bestValue.setText(String.valueOf(Math.max(app.highScore(), game.score())));
        levelValue.setText(String.valueOf(game.level()));
        lengthValue.setText(String.valueOf(game.length()));
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public void tick(double seconds) {
        renderer.advance(seconds);
        effects.update(seconds);
        game.update(seconds);
        renderer.draw(game, effects);
        pauseButton.setDisable(game.state() != Game.State.PLAYING && game.state() != Game.State.PAUSED);
    }

    @Override
    public void handleKey(KeyCode code) {
        Game.State state = game.state();
        switch (code) {
            case UP: case W: turn(Direction.UP); break;
            case DOWN: case S: turn(Direction.DOWN); break;
            case LEFT: case A: turn(Direction.LEFT); break;
            case RIGHT: case D: turn(Direction.RIGHT); break;
            case SPACE: case ENTER: case P:
                if (state == Game.State.READY || state == Game.State.GAME_OVER) start();
                else togglePause();
                break;
            case R: start(); break;
            case ESCAPE:
                if (state == Game.State.PLAYING) togglePause();
                else app.showMenu();
                break;
            default: break;
        }
    }

    @Override
    public void focusLost() {
        // Ular tidak boleh terus berjalan saat pemain tidak melihat jendelanya
        if (game.state() == Game.State.PLAYING) togglePause();
    }

    private void turn(Direction next) {
        // Ular menghadap kanan, jadi tombol kiri tidak dipakai untuk memulai
        if (game.state() == Game.State.READY && next != Direction.LEFT) start();
        game.turn(next);
    }
}
