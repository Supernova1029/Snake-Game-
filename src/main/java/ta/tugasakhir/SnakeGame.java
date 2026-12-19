package ta.tugasakhir;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.prefs.Preferences;

/* Jendela permainan: berpindah antara menu utama dan layar permainan, dan menyimpan skor tertinggi */
public class SnakeGame extends Application {

    private static final int WINDOW_WIDTH = 900;
    private static final int WINDOW_HEIGHT = 650;

    private final Preferences storage = Preferences.userNodeForPackage(SnakeGame.class);
    private final StackPane root = new StackPane();
    private MenuScreen menu;
    private GameScreen gameScreen;
    private Screen current;
    private int highScore;

    @Override
    public void start(Stage stage) {
        Theme.loadFonts();
        highScore = storage.getInt("highScore", 0);
        menu = new MenuScreen(this);
        gameScreen = new GameScreen(this);

        Scene scene = new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            current.handleKey(event.getCode());
            event.consume();
        });

        stage.setTitle("Snake");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.focusedProperty().addListener((property, wasFocused, focused) -> {
            if (!focused) current.focusLost();
        });
        showMenu();
        stage.show();

        new AnimationTimer() {
            private long last = -1;

            @Override
            public void handle(long now) {
                double seconds = last < 0 ? 0 : Math.min((now - last) / 1e9, 0.05);
                last = now;
                current.tick(seconds);
            }
        }.start();
    }

    void showMenu() {
        menu.shown();
        show(menu);
    }

    void play() {
        gameScreen.ready();
        show(gameScreen);
    }

    void quit() {
        Platform.exit();
    }

    private void show(Screen screen) {
        current = screen;
        root.getChildren().setAll(screen.root());
    }

    int highScore() {
        return highScore;
    }

    /* Menyimpan skor kalau lebih tinggi dari rekor. Mengembalikan true kalau rekornya baru. */
    boolean recordScore(int score) {
        if (score <= highScore) return false;
        highScore = score;
        storage.putInt("highScore", highScore);
        return true;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
