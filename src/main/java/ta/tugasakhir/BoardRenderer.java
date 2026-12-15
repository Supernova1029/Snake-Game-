package ta.tugasakhir;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/* Menggambar papan, batu, makanan, ular dan efek ke kanvas */
class BoardRenderer {

    static final int CELL_SIZE = 28;

    private final GraphicsContext gc;
    private double clock; // untuk animasi: kedipan, detak makanan, lidah ular

    BoardRenderer(GraphicsContext gc) {
        this.gc = gc;
    }

    static double centerX(Point p) {
        return (p.x + 0.5) * CELL_SIZE;
    }

    static double centerY(Point p) {
        return (p.y + 0.5) * CELL_SIZE;
    }

    void advance(double seconds) {
        clock += seconds;
    }

    void draw(Game game, Effects effects) {
        gc.save();
        double shake = effects.shakeAmount();
        if (shake > 0) gc.translate(Math.sin(clock * 70) * shake * 18, Math.cos(clock * 55) * shake * 10);
        drawBackground();
        drawRocks(game);
        drawFoods(game);
        drawSnake(game);
        drawParticles(effects);
        gc.restore();
    }

    private void drawBackground() {
        for (int x = -1; x <= Game.WIDTH; x++) {
            for (int y = -1; y <= Game.HEIGHT; y++) {
                gc.setFill((x + y) % 2 == 0 ? Color.web("#a9d65a") : Color.web("#a0ce50"));
                gc.fillRect(x * CELL_SIZE, y * CELL_SIZE, CELL_SIZE, CELL_SIZE);
            }
        }
    }

    private void drawRocks(Game game) {
        for (Point rock : game.rocks()) drawRock(rock);
        Point warningRock = game.warningRock();
        if (warningRock == null) return;

        double blink = 0.35 + 0.3 * Math.sin(clock * 14);
        gc.setFill(Color.web("#e5383b", blink));
        gc.fillRoundRect(warningRock.x * CELL_SIZE + 2, warningRock.y * CELL_SIZE + 2, CELL_SIZE - 4, CELL_SIZE - 4, 8, 8);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("!", centerX(warningRock), centerY(warningRock) + 6);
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

    private void drawFoods(Game game) {
        for (Food food : game.foods()) {
            double beat = 1 + Math.sin(clock * 5 + food.x) * 0.06;
            double x = centerX(food), y = centerY(food);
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

    private void drawSnake(Game game) {
        // Kepala dan ekor digeser sedikit demi sedikit, jadi gerakannya halus dan tidak melompat
        double progress = game.stepProgress();
        int count = game.length() + 1;
        double[] px = new double[count], py = new double[count];
        Point head = game.head(), tail = game.tail();
        Point previousHead = game.previousHead(), previousTail = game.previousTail();

        px[0] = between(centerX(previousHead), centerX(head), progress);
        py[0] = between(centerY(previousHead), centerY(head), progress);
        int i = 1;
        for (Point part : game.snake()) {
            if (part == head) continue;
            px[i] = centerX(part);
            py[i++] = centerY(part);
        }
        px[i] = between(centerX(previousTail), centerX(tail), progress);
        py[i++] = between(centerY(previousTail), centerY(tail), progress);

        boolean dead = game.state() == Game.State.GAME_OVER;
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        strokeBody(px, py, i, 24, Color.web("#23402a", 0.22), 3);
        strokeBody(px, py, i, 24, dead ? Color.web("#3b4453") : Color.web("#14275e"), 0);
        strokeBody(px, py, i, 19, dead ? Color.web("#8790a0") : Color.web("#2f5bff"), 0);
        strokeBody(px, py, i, 6, dead ? Color.web("#a9b1bf") : Color.web("#86a3ff"), -3);
        drawHead(px[0], py[0], game.direction(), dead);
    }

    private static double between(double from, double to, double progress) {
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

    private void drawHead(double x, double y, Direction direction, boolean dead) {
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

    private void drawParticles(Effects effects) {
        gc.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        gc.setTextAlign(TextAlignment.CENTER);
        for (Effects.Particle p : effects.particles()) {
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
}
