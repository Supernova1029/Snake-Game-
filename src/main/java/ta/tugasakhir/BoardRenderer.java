package ta.tugasakhir;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.TextAlignment;

import static ta.tugasakhir.Theme.*;

/* Menggambar papan, batu, makanan, ular dan efek ke kanvas.
   Gayanya seperti gambar cetak: warna rata, garis tinta, bayangan keras. */
class BoardRenderer {

    static final int CELL_SIZE = 28;
    static final double BOARD_WIDTH = Game.WIDTH * CELL_SIZE;
    static final double BOARD_HEIGHT = Game.HEIGHT * CELL_SIZE;

    private final GraphicsContext gc;
    private final double scale;
    private double clock; // untuk animasi: kedipan, detak makanan, lidah ular

    BoardRenderer(GraphicsContext gc) {
        this(gc, 1);
    }

    /* scale < 1 untuk papan kecil, misalnya demo di menu utama */
    BoardRenderer(GraphicsContext gc, double scale) {
        this.gc = gc;
        this.scale = scale;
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
        gc.scale(scale, scale);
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
                gc.setFill((x + y) % 2 == 0 ? FIELD : FIELD_DARK);
                gc.fillRect(x * CELL_SIZE, y * CELL_SIZE, CELL_SIZE, CELL_SIZE);
            }
        }
    }

    /* ---------------- Batu ---------------- */

    private void drawRocks(Game game) {
        for (Point rock : game.rocks()) drawRock(rock);
        Point warningRock = game.warningRock();
        if (warningRock != null) drawWarning(warningRock, 0.25 + 0.35 * (0.5 + 0.5 * Math.sin(clock * 14)));
    }

    void drawWarning(Point cell, double opacity) {
        double x = cell.x * CELL_SIZE + 3, y = cell.y * CELL_SIZE + 3, size = CELL_SIZE - 6;
        gc.setFill(Color.color(TOMATO.getRed(), TOMATO.getGreen(), TOMATO.getBlue(), opacity));
        gc.fillRect(x, y, size, size);
        gc.setStroke(INK);
        gc.setLineWidth(2);
        gc.setLineDashes(4, 3);
        gc.strokeRect(x, y, size, size);
        gc.setLineDashes((double[]) null);
        gc.setFill(INK);
        gc.setFont(display(15));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText("!", centerX(cell), centerY(cell) + 5.5);
    }

    private static final double[] ROCK_X = {3, 8, 18, 25, 26, 20, 7, 2};
    private static final double[] ROCK_Y = {13, 5, 3, 9, 19, 25, 25, 20};

    void drawRock(Point rock) {
        double x = rock.x * CELL_SIZE, y = rock.y * CELL_SIZE;
        fillShape(ROCK_X, ROCK_Y, x + 2, y + 2, shadow(0.28));
        fillShape(ROCK_X, ROCK_Y, x, y, STONE);
        fillShape(new double[]{3, 8, 18, 15, 9}, new double[]{13, 5, 3, 11, 15}, x, y, STONE_LIGHT);
        fillShape(new double[]{18, 25, 26, 17, 15}, new double[]{3, 9, 19, 17, 11}, x, y, STONE_SIDE);
        strokeShape(ROCK_X, ROCK_Y, x, y);
    }

    private void fillShape(double[] px, double[] py, double x, double y, Color color) {
        gc.setFill(color);
        gc.fillPolygon(offset(px, x), offset(py, y), px.length);
    }

    private void strokeShape(double[] px, double[] py, double x, double y) {
        gc.setStroke(INK);
        gc.setLineWidth(2);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        gc.strokePolygon(offset(px, x), offset(py, y), px.length);
    }

    private static double[] offset(double[] values, double by) {
        double[] result = new double[values.length];
        for (int i = 0; i < values.length; i++) result[i] = values[i] + by;
        return result;
    }

    /* ---------------- Makanan ---------------- */

    private void drawFoods(Game game) {
        for (Food food : game.foods()) {
            double beat = 1 + Math.sin(clock * 5 + food.x) * 0.06;
            if (food.special) drawStar(centerX(food), centerY(food), 13 * beat);
            else drawApple(centerX(food), centerY(food), 10 * beat);
        }
    }

    void drawApple(double x, double y, double r) {
        gc.setFill(shadow(0.28));
        gc.fillOval(x - r + 2, y - r * 0.9 + 3, r * 2, r * 1.9);

        gc.setFill(TOMATO);
        gc.fillOval(x - r, y - r * 0.9, r * 2, r * 1.9);
        gc.setStroke(INK);
        gc.setLineWidth(2);
        gc.strokeOval(x - r, y - r * 0.9, r * 2, r * 1.9);

        gc.setLineCap(StrokeLineCap.ROUND);
        gc.strokeLine(x, y - r * 0.8, x + 1.5, y - r * 1.35);
        gc.setFill(LEAF);
        gc.fillOval(x + 2, y - r * 1.45, 8, 4.5);
        gc.setLineWidth(1.5);
        gc.strokeOval(x + 2, y - r * 1.45, 8, 4.5);

        gc.setFill(PAPER_LIGHT);
        gc.fillOval(x - r * 0.6, y - r * 0.5, r * 0.45, r * 0.35);
    }

    void drawStar(double x, double y, double r) {
        double[] px = new double[10], py = new double[10];
        for (int i = 0; i < 10; i++) {
            double angle = Math.PI / 5 * i - Math.PI / 2, length = i % 2 == 0 ? r : r * 0.5;
            px[i] = x + Math.cos(angle) * length;
            py[i] = y + Math.sin(angle) * length;
        }
        gc.setFill(shadow(0.28));
        gc.fillPolygon(offset(px, 2), offset(py, 3), 10);
        gc.setFill(GOLD);
        gc.fillPolygon(px, py, 10);
        gc.setStroke(INK);
        gc.setLineWidth(2);
        gc.setLineJoin(StrokeLineJoin.ROUND);
        gc.strokePolygon(px, py, 10);
    }

    /* ---------------- Ular ---------------- */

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
        strokeBody(px, py, i, 23, shadow(0.28), 3, 3);
        strokeBody(px, py, i, 23, INK, 0, 0);
        strokeBody(px, py, i, 18, dead ? STONE : SNAKE, 0, 0);
        strokeBody(px, py, i, 4, dead ? DEAD_STRIPE : SNAKE_STRIPE, 0, -3);
        drawHead(px[0], py[0], game.direction(), dead);
    }

    private static double between(double from, double to, double progress) {
        return from + (to - from) * progress;
    }

    private void strokeBody(double[] px, double[] py, int count, double width, Color color, double offsetX, double offsetY) {
        gc.setStroke(color);
        gc.setLineWidth(width);
        gc.beginPath();
        gc.moveTo(px[0] + offsetX, py[0] + offsetY);
        for (int i = 1; i < count; i++) gc.lineTo(px[i] + offsetX, py[i] + offsetY);
        gc.stroke();
    }

    private void drawHead(double x, double y, Direction direction, boolean dead) {
        double dx = direction.dx, dy = direction.dy;

        if (!dead && clock % 1.6 < 0.3) { // lidah menjulur sebentar
            gc.setStroke(TOMATO);
            gc.setLineWidth(3);
            gc.strokeLine(x + dx * 12, y + dy * 12, x + dx * 20, y + dy * 20);
        }
        gc.setFill(INK);
        gc.fillOval(x - 14, y - 14, 28, 28);
        gc.setFill(dead ? STONE : SNAKE);
        gc.fillOval(x - 11.5, y - 11.5, 23, 23);

        for (int side = -1; side <= 1; side += 2) {
            double ex = x + dx * 4 - dy * side * 6, ey = y + dy * 4 + dx * side * 6;
            gc.setStroke(INK);
            if (dead) {
                gc.setLineWidth(2.2);
                gc.strokeLine(ex - 3, ey - 3, ex + 3, ey + 3);
                gc.strokeLine(ex - 3, ey + 3, ex + 3, ey - 3);
            } else {
                gc.setFill(PAPER_LIGHT);
                gc.fillOval(ex - 4.5, ey - 4.5, 9, 9);
                gc.setLineWidth(1.5);
                gc.strokeOval(ex - 4.5, ey - 4.5, 9, 9);
                gc.setFill(INK);
                gc.fillOval(ex + dx * 1.6 - 2.2, ey + dy * 1.6 - 2.2, 4.4, 4.4);
            }
        }
    }

    /* ---------------- Efek ---------------- */

    private void drawParticles(Effects effects) {
        gc.setFont(display(18));
        gc.setTextAlign(TextAlignment.CENTER);
        for (Effects.Particle p : effects.particles()) {
            double left = Math.max(0, p.life / p.duration);
            gc.setGlobalAlpha(left);
            if (p.text == null) {
                double size = 8 * left;
                gc.setFill(p.color);
                gc.fillRect(p.x - size / 2, p.y - size / 2, size, size);
            } else {
                gc.setFill(INK);
                gc.fillText(p.text, p.x + 2, p.y + 2);
                gc.setFill(p.color);
                gc.fillText(p.text, p.x, p.y);
            }
        }
        gc.setGlobalAlpha(1);
    }
}
