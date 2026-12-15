package ta.tugasakhir;

import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/* Menu utama: judul, pilihan menu, skor tertinggi dan ular demo yang bermain sendiri */
class MenuScreen implements Screen {

    private static final double DEMO_SCALE = 0.7;
    private static final double DEMO_RESTART_DELAY = 1.5; // detik setelah ular demo menabrak

    private final SnakeGame app;
    private final HBox root;
    private final StackPane content = new StackPane();
    private final VBox menuList = new VBox(4);
    private final VBox howTo;
    private final List<Label> items = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private final Label bestValue = Ui.label("0", "best-value");
    private int selected;

    private final Game demo = new Game(new Random());
    private final Effects demoEffects = new Effects(new Random());
    private final BoardRenderer demoRenderer;
    private double deadTime;

    MenuScreen(SnakeGame app) {
        this.app = app;

        addItem("Play", app::play);
        addItem("How to play", this::showHowTo);
        addItem("Quit", app::quit);
        howTo = createHowTo();
        content.getChildren().addAll(menuList, howTo);
        content.setAlignment(Pos.TOP_LEFT);

        Label title = Ui.label("SNAKE", "menu-title");
        title.setMinWidth(Region.USE_PREF_SIZE);
        Region grow = new Region();
        VBox.setVgrow(grow, Priority.ALWAYS);
        VBox best = new VBox(Ui.label("BEST SCORE", "caption"), bestValue);
        VBox left = new VBox(18, title, content, grow, best);
        left.getStyleClass().add("menu-left");

        Canvas canvas = new Canvas(BoardRenderer.BOARD_WIDTH * DEMO_SCALE, BoardRenderer.BOARD_HEIGHT * DEMO_SCALE);
        demoRenderer = new BoardRenderer(canvas.getGraphicsContext2D(), DEMO_SCALE);
        StackPane frame = new StackPane(canvas);
        frame.getStyleClass().add("board-frame");
        frame.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        HBox demoHeader = new HBox(10, Ui.label("DEMO", "tag"), Ui.label("the snake is playing by itself", "caption"));
        demoHeader.setAlignment(Pos.CENTER_LEFT);
        VBox right = new VBox(12, demoHeader, frame);
        right.setAlignment(Pos.CENTER_LEFT);

        root = new HBox(36, left, right);
        root.getStyleClass().add("menu");
        root.setAlignment(Pos.CENTER_LEFT);

        demo.setListener(new Game.Listener() {
            @Override
            public void foodEaten(Food food) {
                demoEffects.celebrate(food);
            }

            @Override
            public void gameOver() {
                demoEffects.shake();
                deadTime = 0;
            }
        });
        demo.start();
    }

    private void addItem(String text, Runnable action) {
        int index = items.size();
        Label item = Ui.label(text, "menu-item");
        item.setMaxWidth(Double.MAX_VALUE);
        item.setOnMouseEntered(e -> select(index));
        item.setOnMouseClicked(e -> action.run());
        items.add(item);
        actions.add(action);
        menuList.getChildren().add(item);
    }

    private VBox createHowTo() {
        GraphicsContext apple = iconContext(), star = iconContext(), warning = iconContext(), rock = iconContext();
        new BoardRenderer(apple).drawApple(14, 14, 10);
        new BoardRenderer(star).drawStar(14, 14, 12);
        new BoardRenderer(warning).drawWarning(new Point(0, 0), 0.5);
        new BoardRenderer(rock).drawRock(new Point(0, 0));

        VBox box = new VBox(10,
                Ui.label("HOW TO PLAY", "caption"),
                Ui.iconRow(apple.getCanvas(), "Apple: 10 points, and one segment longer"),
                Ui.iconRow(star.getCanvas(), "Star: 100 points"),
                Ui.iconRow(warning.getCanvas(), "A rock will land here soon. Get out of the way"),
                Ui.iconRow(rock.getCanvas(), "Rocks, walls and your own body end the run"),
                Ui.label("Every 5 foods, the snake gets faster.", "rule-text"),
                Ui.button("Back", this::showList));
        box.setVisible(false);
        return box;
    }

    private static GraphicsContext iconContext() {
        GraphicsContext gc = Ui.icon().getGraphicsContext2D();
        gc.translate(2, 2);
        return gc;
    }

    /* Dipanggil setiap kali menu muncul lagi */
    void shown() {
        bestValue.setText(String.valueOf(app.highScore()));
        showList();
        select(0);
    }

    private void showList() {
        howTo.setVisible(false);
        menuList.setVisible(true);
    }

    private void showHowTo() {
        menuList.setVisible(false);
        howTo.setVisible(true);
    }

    private void select(int index) {
        selected = Math.floorMod(index, items.size());
        for (int i = 0; i < items.size(); i++) {
            items.get(i).getStyleClass().remove("selected");
            if (i == selected) items.get(i).getStyleClass().add("selected");
        }
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public void tick(double seconds) {
        demoRenderer.advance(seconds);
        demoEffects.update(seconds);
        if (demo.state() == Game.State.GAME_OVER) {
            deadTime += seconds;
            if (deadTime >= DEMO_RESTART_DELAY) {
                demo.start();
                demoEffects.clear();
            }
        } else {
            Autopilot.steer(demo);
            demo.update(seconds);
        }
        demoRenderer.draw(demo, demoEffects);
    }

    @Override
    public void handleKey(KeyCode code) {
        if (howTo.isVisible()) {
            if (code == KeyCode.ESCAPE || code == KeyCode.ENTER || code == KeyCode.SPACE || code == KeyCode.BACK_SPACE) showList();
            return;
        }
        switch (code) {
            case UP: case W: select(selected - 1); break;
            case DOWN: case S: select(selected + 1); break;
            case ENTER: case SPACE: actions.get(selected).run(); break;
            default: break;
        }
    }
}
