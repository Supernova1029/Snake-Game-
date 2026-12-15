package ta.tugasakhir;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

/* Aturan permainan. Tidak ada kode JavaFX di sini, jadi bisa diuji sendiri. */
class Game {

    static final int WIDTH = 20;
    static final int HEIGHT = 15;

    static final double INITIAL_STEP = 0.150; // detik per langkah
    static final double FASTEST_STEP = 0.080;
    static final int FOODS_PER_LEVEL = 5;

    static final int INITIAL_ROCKS = 5;
    static final int MAX_ROCKS = 15;
    static final double ROCK_INTERVAL = 10; // detik
    static final double ROCK_WARNING = 1.5; // batu berkedip dulu sebelum jadi padat

    enum State { READY, PLAYING, PAUSED, GAME_OVER }

    /* Dipanggil saat ada kejadian yang perlu ditampilkan */
    interface Listener {
        default void foodEaten(Food food) {}
        default void gameOver() {}
    }

    private final LinkedList<Point> snake = new LinkedList<>();
    private final List<Food> foods = new ArrayList<>();
    private final List<Point> rocks = new ArrayList<>();
    private final Deque<Direction> turns = new ArrayDeque<>(); // tombol yang ditekan cepat tetap diingat
    private final Random random;
    private Listener listener = new Listener() {};

    private State state = State.READY;
    private Direction direction = Direction.RIGHT;
    private Point previousHead, previousTail; // untuk gerakan halus di antara dua langkah
    private Point warningRock;
    private int score, foodsEaten;
    private double stepTime, rockTime, warningTime;

    Game(Random random) {
        this.random = random;
        reset();
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    /* ---------------- Kontrol ---------------- */

    /* Papan baru yang menunggu pemain menekan tombol */
    void ready() {
        reset();
        state = State.READY;
    }

    void start() {
        reset();
        state = State.PLAYING;
    }

    void togglePause() {
        if (state == State.PLAYING) state = State.PAUSED;
        else if (state == State.PAUSED) state = State.PLAYING;
    }

    void turn(Direction next) {
        if (state != State.PLAYING) return;

        Direction last = turns.isEmpty() ? direction : turns.peekLast();
        if (next != last && !next.isOpposite(last) && turns.size() < 2) turns.addLast(next);
    }

    /* ---------------- Aturan permainan ---------------- */

    private void reset() {
        snake.clear();
        foods.clear();
        rocks.clear();
        turns.clear();

        for (int i = 0; i < 3; i++) snake.add(new Point(5 - i, 7));
        previousHead = snake.getFirst();
        previousTail = snake.getLast();
        direction = Direction.RIGHT;
        warningRock = null;
        score = foodsEaten = 0;
        stepTime = rockTime = warningTime = 0;

        for (int i = 0; i < INITIAL_ROCKS; i++) {
            Point cell = randomFreeCell(4);
            if (cell != null) rocks.add(cell);
        }
        spawnFood(false);
        spawnFood(true);
    }

    void update(double seconds) {
        if (state != State.PLAYING) return;

        updateRocks(seconds);
        stepTime += seconds;
        while (state == State.PLAYING && stepTime >= stepDuration()) {
            stepTime -= stepDuration();
            moveSnake();
        }
    }

    int level() {
        return foodsEaten / FOODS_PER_LEVEL + 1;
    }

    double stepDuration() {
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
            spawnFood(eaten.special);
            listener.foodEaten(eaten);
        }
    }

    private boolean hitsSomething(Point p) {
        if (p.x < 0 || p.x >= WIDTH || p.y < 0 || p.y >= HEIGHT) return true;
        // Ekor tidak dihitung, karena ikut maju pada langkah yang sama
        Point tail = snake.getLast();
        for (Point part : snake) {
            if (part != tail && part.at(p.x, p.y)) return true;
        }
        return contains(rocks, p.x, p.y);
    }

    private void endGame() {
        state = State.GAME_OVER;
        stepTime = 0;
        previousHead = snake.getFirst();
        previousTail = snake.getLast();
        listener.gameOver();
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
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (Math.abs(head.x - x) + Math.abs(head.y - y) < distanceFromHead) continue;
                if (contains(snake, x, y) || contains(rocks, x, y) || contains(foods, x, y)) continue;
                if (warningRock != null && warningRock.at(x, y)) continue;
                free.add(new Point(x, y));
            }
        }
        return free.isEmpty() ? null : free.get(random.nextInt(free.size()));
    }

    private static boolean contains(List<? extends Point> points, int x, int y) {
        for (Point point : points) {
            if (point.at(x, y)) return true;
        }
        return false;
    }

    /* ---------------- Untuk tampilan ---------------- */

    /* Kotak yang aman dimasuki kepala pada langkah berikutnya */
    boolean isFree(int x, int y) {
        if (warningRock != null && warningRock.at(x, y)) return false;
        return !hitsSomething(new Point(x, y));
    }

    boolean hasPendingTurn() {
        return !turns.isEmpty();
    }

    State state() { return state; }
    Direction direction() { return direction; }
    int score() { return score; }
    int length() { return snake.size(); }

    Point head() { return snake.getFirst(); }
    Point tail() { return snake.getLast(); }
    Point previousHead() { return previousHead; }
    Point previousTail() { return previousTail; }
    Point warningRock() { return warningRock; }

    /* Kepala ke ekor. Daftar ini milik Game: jangan diubah dari luar, kecuali di tes. */
    List<Point> snake() { return snake; }
    List<Food> foods() { return foods; }
    List<Point> rocks() { return rocks; }

    /* Seberapa jauh ular sudah bergerak menuju langkah berikutnya, dari 0 sampai 1 */
    double stepProgress() {
        return state == State.GAME_OVER ? 1 : Math.min(1, stepTime / stepDuration());
    }
}
