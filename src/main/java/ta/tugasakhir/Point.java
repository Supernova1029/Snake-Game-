package ta.tugasakhir;

/* Satu kotak di papan permainan */
class Point {
    final int x, y;

    Point(int x, int y) {
        this.x = x;
        this.y = y;
    }

    boolean at(int x, int y) {
        return this.x == x && this.y == y;
    }
}
