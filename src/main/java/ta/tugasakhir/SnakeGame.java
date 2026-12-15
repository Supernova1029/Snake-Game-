package ta.tugasakhir;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import java.util.prefs.Preferences;

public class SnakeGame extends Application {

    private static final int CELL_SIZE = 28;
    private static final int GAME_WIDTH = 20;
    private static final int GAME_HEIGHT = 15;
    private static final int WINDOW_WIDTH = 900;
    private static final int WINDOW_HEIGHT = 650;

    private static final double INITIAL_STEP = 0.150; // detik per langkah
    private static final double FASTEST_STEP = 0.080;
    private static final int FOODS_PER_LEVEL = 5;

    private static final int INITIAL_ROCKS = 5;
    private static final int MAX_ROCKS = 15;
    private static final double ROCK_INTERVAL = 10; // detik
    private static final double ROCK_WARNING = 1.5; // batu berkedip dulu sebelum jadi padat

    private enum State { READY, PLAYING, PAUSED, GAME_OVER }

    private enum Direction {
        UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);

        final int dx, dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }

        boolean isOpposite(Direction other) {
            return dx + other.dx == 0 && dy + other.dy == 0;
        }
    }

    private static class Point {
        final int x, y;

        Point(int x, int y) {
            this.x = x;
            this.y = y;
        }

        boolean at(int x, int y) {
            return this.x == x && this.y == y;
        }

        double centerX() {
            return (x + 0.5) * CELL_SIZE;
        }

        double centerY() {
            return (y + 0.5) * CELL_SIZE;
        }
    }

    private static class Food extends Point {
        final boolean special;
        final int points;

        Food(int x, int y, boolean special) {
            super(x, y);
            this.special = special;
            this.points = special ? 100 : 10;
        }
    }

    /* Serpihan kecil dan tulisan skor yang muncul saat makan */
    private static class Particle {
        double x, y, vx, vy, life, duration;
        Color color;
        String text;
    }

    // Tampilan
    private Canvas gameCanvas;
    private GraphicsContext gc;
    private Label scoreLabel, highScoreLabel, levelLabel, lengthLabel;
    private Button pauseButton;
    private StackPane overlay;
    private Label overlayTitle, overlayText, overlayHint;
    private Button overlayButton;

    // Keadaan permainan
    private final LinkedList<Point> snake = new LinkedList<>();
    private final List<Food> foods = new ArrayList<>();
    private final List<Point> rocks = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final Deque<Direction> turns = new ArrayDeque<>(); // tombol yang ditekan cepat tetap diingat
    private final Random random = new Random();
    private final Preferences storage = Preferences.userNodeForPackage(SnakeGame.class);

    private State state = State.READY;
    private Direction direction = Direction.RIGHT;
    private Point previousHead, previousTail; // untuk gerakan halus di antara dua langkah
    private Point warningRock;
    private int score, highScore, foodsEaten;
    private double stepTime, rockTime, warningTime, clock, shake;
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

        resetGame();
        showReady();

        new AnimationTimer() {
            private long last = -1;

            @Override
            public void handle(long now) {
                if (last >= 0) update(Math.min((now - last) / 1e9, 0.05));
                last = now;
                drawGame();
            }
        }.start();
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
        double width = GAME_WIDTH * CELL_SIZE, height = GAME_HEIGHT * CELL_SIZE;
        gameCanvas = new Canvas(width, height);
        gc = gameCanvas.getGraphicsContext2D();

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
                if (state == State.READY || state == State.GAME_OVER) startGame();
                else togglePause();
                break;
            case R: startGame(); break;
            case ESCAPE: Platform.exit(); break;
            default: break;
        }
    }

    private void turn(Direction next) {
        if (state == State.READY && next != Direction.LEFT) startGame();
        if (state != State.PLAYING) return;

        Direction last = turns.isEmpty() ? direction : turns.peekLast();
        if (next != last && !next.isOpposite(last) && turns.size() < 2) turns.addLast(next);
    }

    private void startGame() {
        resetGame();
        state = State.PLAYING;
        overlay.setVisible(false);
        pauseButton.setText("PAUSE");
    }

    private void togglePause() {
        if (state == State.PLAYING) {
            state = State.PAUSED;
            pauseButton.setText("RESUME");
            showOverlay("PAUSED", "Take a breath.", "RESUME", "Press Space to continue");
        } else if (state == State.PAUSED) {
            state = State.PLAYING;
            pauseButton.setText("PAUSE");
            overlay.setVisible(false);
        }
    }

    private void showReady() {
        state = State.READY;
        showOverlay("SNAKE GAME", "Eat, grow and dodge the rocks.", "PLAY", "Press Space to start");
    }

    private void showOverlay(String title, String text, String button, String hint) {
        overlayTitle.setText(title);
        overlayText.setText(text);
        overlayButton.setText(button);
        overlayHint.setText(hint);
        overlay.setVisible(true);
    }

    /* ---------------- Aturan permainan ---------------- */

    private void resetGame() {
        snake.clear();
        foods.clear();
        rocks.clear();
        particles.clear();
        turns.clear();

        for (int i = 0; i < 3; i++) snake.add(new Point(5 - i, 7));
        previousHead = snake.getFirst();
        previousTail = snake.getLast();
        direction = Direction.RIGHT;
        warningRock = null;
        score = foodsEaten = 0;
        stepTime = rockTime = warningTime = shake = 0;
        newRecord = false;

        for (int i = 0; i < INITIAL_ROCKS; i++) {
            Point cell = randomFreeCell(4);
            if (cell != null) rocks.add(cell);
        }
        spawnFood(false);
        spawnFood(true);
        updateStats();
    }

    private void update(double seconds) {
        clock += seconds;
        shake = Math.max(0, shake - seconds);
        updateParticles(seconds);
        if (state != State.PLAYING) return;

        updateRocks(seconds);
        stepTime += seconds;
        while (state == State.PLAYING && stepTime >= stepDuration()) {
            stepTime -= stepDuration();
            moveSnake();
        }
    }

    private int level() {
        return foodsEaten / FOODS_PER_LEVEL + 1;
    }

    private double stepDuration() {
        return Math.max(FASTEST_STEP, INITIAL_STEP - (level() - 1) * 0.020);
    }

    private void moveSnake() {
        if (!turns.isEmpty()) direction = turns.pollFirst();

        Point head = snake.getFirst();
        Point next = new Point(head.x + direction.dx, head.y + direction.dy);
        if (hitsSomething(next)) {
            endGame();
            return;
        }

        previousHead = head;
        previousTail = snake.getLast();
        snake.addFirst(next);

        Food eaten = null;
        for (Food food : foods) {
            if (food.at(next.x, next.y)) eaten = food;
        }

        if (eaten == null) {
            snake.removeLast();
        } else {
            foods.remove(eaten);
            foodsEaten++;
            score += eaten.points;
            celebrate(eaten);
            spawnFood(eaten.special);
        }
        updateStats();
    }

    private boolean hitsSomething(Point p) {
        if (p.x < 0 || p.x >= GAME_WIDTH || p.y < 0 || p.y >= GAME_HEIGHT) return true;
        // Ekor tidak dihitung, karena ikut maju pada langkah yang sama
        Point tail = snake.getLast();
        for (Point part : snake) {
            if (part != tail && part.at(p.x, p.y)) return true;
        }
        return contains(rocks, p.x, p.y);
    }

    private void endGame() {
        state = State.GAME_OVER;
        shake = 0.35;
        stepTime = 0;
        previousHead = snake.getFirst();
        previousTail = snake.getLast();
        if (newRecord) storage.putInt("highScore", highScore);
        showOverlay("GAME OVER", newRecord ? "New high score: " + score + "!" : "Score: " + score,
                "PLAY AGAIN", "Press Space or R to restart");
    }

    private void updateRocks(double seconds) {
        if (warningRock != null) {
            warningTime += seconds;
            if (warningTime >= ROCK_WARNING) {
                // Batal kalau ular sedang berada di situ
                if (!contains(snake, warningRock.x, warningRock.y)) rocks.add(warningRock);
                warningRock = null;
            }
            return;
        }
        rockTime += seconds;
        if (rockTime >= ROCK_INTERVAL - ROCK_WARNING && rocks.size() < MAX_ROCKS) {
            rockTime = 0;
            warningTime = 0;
            warningRock = randomFreeCell(4);
        }
    }

    private void spawnFood(boolean special) {
        Point cell = randomFreeCell(0);
        if (cell != null) foods.add(new Food(cell.x, cell.y, special));
    }

    /* Memilih kotak kosong secara acak, dengan jarak tertentu dari kepala ular */
    private Point randomFreeCell(int distanceFromHead) {
        Point head = snake.getFirst();
        List<Point> free = new ArrayList<>();
        for (int x = 0; x < GAME_WIDTH; x++) {
            for (int y = 0; y < GAME_HEIGHT; y++) {
                if (Math.abs(head.x - x) + Math.abs(head.y - y) < distanceFromHead) continue;
                if (contains(snake, x, y) || contains(rocks, x, y) || contains(foods, x, y)) continue;
                if (warningRock != null && warningRock.at(x, y)) continue;
                free.add(new Point(x, y));
            }
        }
        return free.isEmpty() ? null : free.get(random.nextInt(free.size()));
    }

    private boolean contains(List<? extends Point> points, int x, int y) {
        for (Point point : points) {
            if (point.at(x, y)) return true;
        }
        return false;
    }

    private void updateStats() {
        if (score > highScore) {
            highScore = score;
            newRecord = true;
        }
        scoreLabel.setText(String.valueOf(score));
        highScoreLabel.setText(String.valueOf(highScore));
        levelLabel.setText(String.valueOf(level()));
        lengthLabel.setText(String.valueOf(snake.size()));
    }

    /* ---------------- Efek ---------------- */

    private void celebrate(Food food) {
        Color color = food.special ? Color.web("#ffc93c") : Color.web("#ff5a5f");
        for (int i = 0; i < (food.special ? 18 : 10); i++) {
            double angle = random.nextDouble() * Math.PI * 2, speed = 50 + random.nextDouble() * 110;
            addParticle(food, Math.cos(angle) * speed, Math.sin(angle) * speed, 0.5, color, null);
        }
        addParticle(food, 0, -45, 0.8, Color.WHITE, "+" + food.points);
    }

    private void addParticle(Point from, double vx, double vy, double duration, Color color, String text) {
        Particle p = new Particle();
        p.x = from.centerX();
        p.y = from.centerY();
        p.vx = vx;
        p.vy = vy;
        p.life = p.duration = duration;
        p.color = color;
        p.text = text;
        particles.add(p);
    }

    private void updateParticles(double seconds) {
        for (Iterator<Particle> it = particles.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.x += p.vx * seconds;
            p.y += p.vy * seconds;
            p.life -= seconds;
            if (p.life <= 0) it.remove();
        }
    }

    /* ---------------- Menggambar ---------------- */

    private void drawGame() {
        gc.save();
        if (shake > 0) gc.translate(Math.sin(clock * 70) * shake * 18, Math.cos(clock * 55) * shake * 10);
        drawBackground();
        drawRocks();
        drawFoods();
        drawSnake();
        drawParticles();
        gc.restore();
    }

    private void drawBackground() {
        for (int x = -1; x <= GAME_WIDTH; x++) {
            for (int y = -1; y <= GAME_HEIGHT; y++) {
                gc.setFill((x + y) % 2 == 0 ? Color.web("#a9d65a") : Color.web("#a0ce50"));
                gc.fillRect(x * CELL_SIZE, y * CELL_SIZE, CELL_SIZE, CELL_SIZE);
            }
        }
    }

    private void drawRocks() {
        for (Point rock : rocks) drawRock(rock);
        if (warningRock == null) return;

        double blink = 0.35 + 0.3 * Math.sin(clock * 14);
        gc.setFill(Color.web("#e5383b", blink));
        gc.fillRoundRect(warningRock.x * CELL_SIZE + 2, warningRock.y * CELL_SIZE + 2, CELL_SIZE - 4, CELL_SIZE - 4, 8, 8);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("!", warningRock.centerX(), warningRock.centerY() + 6);
    }

    private void drawRock(Point rock) {
        double x = rock.x * CELL_SIZE, y = rock.y * CELL_SIZE;
        gc.setFill(Color.web("#23402a", 0.3));
        gc.fillOval(x + 1, y + 17, 27, 11);

        double[] px = {3, 8, 18, 25, 26, 20, 7, 2};
        double[] py = {13, 5, 3, 9, 19, 25, 25, 20};
        fillShape(px, py, x, y, Color.web("#6b7280"));
        fillShape(new double[]{3, 8, 18, 15, 9}, new double[]{13, 5, 3, 11, 15}, x, y, Color.web("#a3abb8"));
        fillShape(new double[]{18, 25, 26, 17, 15}, new double[]{3, 9, 19, 17, 11}, x, y, Color.web("#868e9c"));
    }

    private void fillShape(double[] px, double[] py, double x, double y, Color color) {
        double[] ax = new double[px.length], ay = new double[py.length];
        for (int i = 0; i < px.length; i++) {
            ax[i] = x + px[i];
            ay[i] = y + py[i];
        }
        gc.setFill(color);
        gc.fillPolygon(ax, ay, ax.length);
    }

    private void drawFoods() {
        for (Food food : foods) {
            double beat = 1 + Math.sin(clock * 5 + food.x) * 0.06;
            double x = food.centerX(), y = food.centerY();
            gc.setFill(Color.web("#23402a", 0.25));
            gc.fillOval(x - 8, y + 7, 16, 6);
            if (food.special) drawStar(x, y, 13 * beat);
            else drawApple(x, y, 10 * beat);
        }
    }

    private void drawApple(double x, double y, double r) {
        gc.setFill(new RadialGradient(0, 0, x - r * 0.35, y - r * 0.35, r * 1.5, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#ff8a80")), new Stop(0.5, Color.web("#f0373c")), new Stop(1, Color.web("#b3161f"))));
        gc.fillOval(x - r, y - r * 0.9, r * 2, r * 1.9);
        gc.setStroke(Color.web("#6b4226"));
        gc.setLineWidth(2);
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.strokeLine(x, y - r * 0.8, x + 1.5, y - r * 1.25);
        gc.setFill(Color.web("#3f9b3a"));
        gc.fillOval(x + 1.5, y - r * 1.35, 7, 4);
        gc.setFill(Color.web("#ffffff", 0.65));
        gc.fillOval(x - r * 0.6, y - r * 0.55, r * 0.5, r * 0.4);
    }

    private void drawStar(double x, double y, double r) {
        gc.setFill(Color.web("#fff3b0", 0.35 + 0.15 * Math.sin(clock * 5)));
        gc.fillOval(x - r * 1.15, y - r * 1.15, r * 2.3, r * 2.3);

        double[] px = new double[10], py = new double[10];
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI / 5 * i - Math.PI / 2, length = i % 2 == 0 ? r : r * 0.48;
            px[i] = x + Math.cos(angle) * length;
            py[i] = y + Math.sin(angle) * length;
        }
        gc.setFill(Color.web("#ffc21a"));
        gc.fillPolygon(px, py, 10);
        gc.setStroke(Color.web("#e08600"));
        gc.setLineWidth(1.6);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        gc.strokePolygon(px, py, 10);
    }

    private void drawSnake() {
        // Kepala dan ekor digeser sedikit demi sedikit, jadi gerakannya halus dan tidak melompat
        double progress = state == State.GAME_OVER ? 1 : Math.min(1, stepTime / stepDuration());
        int count = snake.size() + 1;
        double[] px = new double[count], py = new double[count];
        Point head = snake.getFirst(), tail = snake.getLast();

        px[0] = between(previousHead.centerX(), head.centerX(), progress);
        py[0] = between(previousHead.centerY(), head.centerY(), progress);
        int i = 1;
        for (Point part : snake) {
            if (part == head) continue;
            px[i] = part.centerX();
            py[i++] = part.centerY();
        }
        px[i] = between(previousTail.centerX(), tail.centerX(), progress);
        py[i++] = between(previousTail.centerY(), tail.centerY(), progress);

        boolean dead = state == State.GAME_OVER;
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        strokeBody(px, py, i, 24, Color.web("#23402a", 0.22), 3);
        strokeBody(px, py, i, 24, dead ? Color.web("#3b4453") : Color.web("#14275e"), 0);
        strokeBody(px, py, i, 19, dead ? Color.web("#8790a0") : Color.web("#2f5bff"), 0);
        strokeBody(px, py, i, 6, dead ? Color.web("#a9b1bf") : Color.web("#86a3ff"), -3);
        drawHead(px[0], py[0], dead);
    }

    private double between(double from, double to, double progress) {
        return from + (to - from) * progress;
    }

    private void strokeBody(double[] px, double[] py, int count, double width, Color color, double offsetY) {
        gc.setStroke(color);
        gc.setLineWidth(width);
        gc.beginPath();
        gc.moveTo(px[0], py[0] + offsetY);
        for (int i = 1; i < count; i++) gc.lineTo(px[i], py[i] + offsetY);
        gc.stroke();
    }

    private void drawHead(double x, double y, boolean dead) {
        double dx = direction.dx, dy = direction.dy;

        if (!dead && clock % 1.6 < 0.3) { // lidah menjulur sebentar
            gc.setStroke(Color.web("#ff4d6d"));
            gc.setLineWidth(2.5);
            gc.strokeLine(x + dx * 12, y + dy * 12, x + dx * 19, y + dy * 19);
        }
        gc.setFill(dead ? Color.web("#3b4453") : Color.web("#14275e"));
        gc.fillOval(x - 14, y - 14, 28, 28);
        gc.setFill(dead ? Color.web("#8790a0") : Color.web("#4a72ff"));
        gc.fillOval(x - 11.5, y - 11.5, 23, 23);

        for (int side = -1; side <= 1; side += 2) {
            double ex = x + dx * 4 - dy * side * 6, ey = y + dy * 4 + dx * side * 6;
            if (dead) {
                gc.setStroke(Color.web("#1f2937"));
                gc.setLineWidth(2);
                gc.strokeLine(ex - 3, ey - 3, ex + 3, ey + 3);
                gc.strokeLine(ex - 3, ey + 3, ex + 3, ey - 3);
            } else {
                gc.setFill(Color.WHITE);
                gc.fillOval(ex - 4.5, ey - 4.5, 9, 9);
                gc.setFill(Color.web("#0b1230"));
                gc.fillOval(ex + dx * 1.6 - 2.4, ey + dy * 1.6 - 2.4, 4.8, 4.8);
            }
        }
    }

    private void drawParticles() {
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        gc.setTextAlign(TextAlignment.CENTER);
        for (Particle p : particles) {
            double left = Math.max(0, p.life / p.duration);
            gc.setGlobalAlpha(left);
            if (p.text == null) {
                gc.setFill(p.color);
                gc.fillOval(p.x - 3.5 * left, p.y - 3.5 * left, 7 * left, 7 * left);
            } else {
                gc.setFill(Color.web("#14275e"));
                gc.fillText(p.text, p.x + 1.5, p.y + 1.5);
                gc.setFill(p.color);
                gc.fillText(p.text, p.x, p.y);
            }
        }
        gc.setGlobalAlpha(1);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
