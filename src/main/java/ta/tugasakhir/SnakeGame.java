package ta.tugasakhir;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.Random;
import java.util.prefs.Preferences;

/* Jendela permainan: tata letak, tombol, kontrol keyboard dan skor tertinggi */
public class SnakeGame extends Application {

    private static final int WINDOW_WIDTH = 900;
    private static final int WINDOW_HEIGHT = 650;

    private final Random random = new Random();
    private final Game game = new Game(random);
    private final Effects effects = new Effects(random);
    private final Preferences storage = Preferences.userNodeForPackage(SnakeGame.class);

    // Tampilan
    private BoardRenderer renderer;
    private Label scoreLabel, highScoreLabel, levelLabel, lengthLabel;
    private Button pauseButton;
    private StackPane overlay;
    private Label overlayTitle, overlayText, overlayHint;
    private Button overlayButton;

    private int highScore;
    private boolean newRecord;

    @Override
    public void start(Stage stage) {
        highScore = storage.getInt("highScore", 0);

        BorderPane root = new BorderPane();
        root.setTop(createHeader(stage));
        root.setCenter(createCenter());
        root.setBottom(createFooter());

        Scene scene = new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            handleKeyPress(event.getCode());
            event.consume();
        });

        stage.setTitle("Snake Game");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.initStyle(StageStyle.UNDECORATED);
        stage.show();

        game.setListener(new Game.Listener() {
            @Override
            public void foodEaten(Food food) {
                effects.celebrate(food);
                updateStats();
            }

            @Override
            public void gameOver() {
                effects.shake();
                if (newRecord) storage.putInt("highScore", highScore);
                showOverlay("GAME OVER", newRecord ? "New high score: " + game.score() + "!" : "Score: " + game.score(),
                        "PLAY AGAIN", "Press Space or R to restart");
            }
        });
        updateStats();
        showReady();

        new AnimationTimer() {
            private long last = -1;

            @Override
            public void handle(long now) {
                if (last >= 0) update(Math.min((now - last) / 1e9, 0.05));
                last = now;
                renderer.draw(game, effects);
            }
        }.start();
    }

    private void update(double seconds) {
        renderer.advance(seconds);
        effects.update(seconds);
        game.update(seconds);
    }

    /* ---------------- Tampilan ---------------- */

    private HBox createHeader(Stage stage) {
        Label title = new Label("SNAKE GAME");
        title.getStyleClass().add("title-label");

        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);

        pauseButton = createButton("PAUSE", "control-button", this::togglePause);
        Button restartButton = createButton("RESTART", "control-button", this::startGame);
        Button exitButton = createButton("EXIT", "exit-button", Platform::exit);

        HBox header = new HBox(10, title, space, pauseButton, restartButton, exitButton);
        header.getStyleClass().add("header");
        header.setAlignment(Pos.CENTER_LEFT);

        // Jendela tidak punya bingkai, jadi digeser lewat header
        double[] grab = new double[2];
        header.setOnMousePressed(e -> {
            grab[0] = e.getSceneX();
            grab[1] = e.getSceneY();
        });
        header.setOnMouseDragged(e -> {
            stage.setX(e.getScreenX() - grab[0]);
            stage.setY(e.getScreenY() - grab[1]);
        });
        return header;
    }

    private HBox createCenter() {
        double width = Game.WIDTH * BoardRenderer.CELL_SIZE, height = Game.HEIGHT * BoardRenderer.CELL_SIZE;
        Canvas gameCanvas = new Canvas(width, height);
        renderer = new BoardRenderer(gameCanvas.getGraphicsContext2D());

        StackPane board = new StackPane(gameCanvas, createOverlay());
        board.setMinSize(width, height);
        board.setMaxSize(width, height);
        Rectangle corners = new Rectangle(width, height);
        corners.setArcWidth(24);
        corners.setArcHeight(24);
        board.setClip(corners);

        StackPane frame = new StackPane(board);
        frame.getStyleClass().add("game-container");
        frame.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        HBox center = new HBox(24, frame, createStatsPanel());
        center.getStyleClass().add("center-container");
        center.setAlignment(Pos.CENTER);
        return center;
    }

    private StackPane createOverlay() {
        overlayTitle = createLabel("", "overlay-title");
        overlayText = createLabel("", "overlay-text");
        overlayHint = createLabel("", "overlay-hint");
        overlayButton = createButton("PLAY", "play-button", () -> handleKeyPress(KeyCode.SPACE));

        VBox content = new VBox(14, overlayTitle, overlayText, overlayButton, overlayHint);
        content.setAlignment(Pos.CENTER);
        overlay = new StackPane(content);
        overlay.getStyleClass().add("overlay");
        return overlay;
    }

    private VBox createStatsPanel() {
        scoreLabel = createLabel("0", "score-value");
        highScoreLabel = createLabel("0", "stat-value");
        levelLabel = createLabel("1", "stat-value");
        lengthLabel = createLabel("3", "stat-value");

        VBox controls = new VBox(7, createLabel("CONTROLS", "panel-title"),
                createRow("Move", createLabel("Arrows / WASD", "key")),
                createRow("Pause", createLabel("Space", "key")),
                createRow("Restart", createLabel("R", "key")),
                createRow("Exit", createLabel("Esc", "key")));
        controls.getStyleClass().add("panel-section");

        VBox panel = new VBox(10, createLabel("SCORE", "panel-title"), scoreLabel,
                createRow("High score", highScoreLabel),
                createRow("Level", levelLabel),
                createRow("Length", lengthLabel), controls);
        panel.getStyleClass().add("stats-panel");
        panel.setMaxHeight(Region.USE_PREF_SIZE);
        return panel;
    }

    private HBox createFooter() {
        HBox footer = new HBox(createLabel("Eat to grow. Stars are worth 100. Watch out for falling rocks!", "footer-label"));
        footer.getStyleClass().add("footer");
        footer.setAlignment(Pos.CENTER);
        return footer;
    }

    private Label createLabel(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }

    private HBox createRow(String name, Label value) {
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox row = new HBox(createLabel(name, "stat-name"), space, value);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Button createButton(String text, String style, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add(style);
        button.setFocusTraversable(false); // supaya Spasi tidak ikut menekan tombol
        button.setOnAction(e -> action.run());
        return button;
    }

    /* ---------------- Kontrol ---------------- */

    private void handleKeyPress(KeyCode code) {
        switch (code) {
            case UP: case W: turn(Direction.UP); break;
            case DOWN: case S: turn(Direction.DOWN); break;
            case LEFT: case A: turn(Direction.LEFT); break;
            case RIGHT: case D: turn(Direction.RIGHT); break;
            case SPACE: case ENTER:
                if (game.state() == Game.State.READY || game.state() == Game.State.GAME_OVER) startGame();
                else togglePause();
                break;
            case R: startGame(); break;
            case ESCAPE: Platform.exit(); break;
            default: break;
        }
    }

    private void turn(Direction next) {
        // Ular menghadap kanan, jadi tombol kiri tidak dipakai untuk memulai
        if (game.state() == Game.State.READY && next != Direction.LEFT) startGame();
        game.turn(next);
    }

    private void startGame() {
        game.start();
        effects.clear();
        newRecord = false;
        updateStats();
        overlay.setVisible(false);
        pauseButton.setText("PAUSE");
    }

    private void togglePause() {
        game.togglePause();
        if (game.state() == Game.State.PAUSED) {
            pauseButton.setText("RESUME");
            showOverlay("PAUSED", "Take a breath.", "RESUME", "Press Space to continue");
        } else if (game.state() == Game.State.PLAYING) {
            pauseButton.setText("PAUSE");
            overlay.setVisible(false);
        }
    }

    private void showReady() {
        showOverlay("SNAKE GAME", "Eat, grow and dodge the rocks.", "PLAY", "Press Space to start");
    }

    private void showOverlay(String title, String text, String button, String hint) {
        overlayTitle.setText(title);
        overlayText.setText(text);
        overlayButton.setText(button);
        overlayHint.setText(hint);
        overlay.setVisible(true);
    }

    private void updateStats() {
        if (game.score() > highScore) {
            highScore = game.score();
            newRecord = true;
        }
        scoreLabel.setText(String.valueOf(game.score()));
        highScoreLabel.setText(String.valueOf(highScore));
        levelLabel.setText(String.valueOf(game.level()));
        lengthLabel.setText(String.valueOf(game.length()));
    }

    public static void main(String[] args) {
        launch(args);
    }
}
