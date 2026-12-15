package ta.tugasakhir;

class Food extends Point {
    final boolean special;
    final int points;

    Food(int x, int y, boolean special) {
        super(x, y);
        this.special = special;
        this.points = special ? 100 : 10;
    }
}
