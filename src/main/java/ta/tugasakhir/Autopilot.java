package ta.tugasakhir;

import java.util.ArrayDeque;
import java.util.Deque;

/* Pemain otomatis untuk demo di menu utama. Tidak sempurna, dan memang tidak perlu. */
final class Autopilot {

    private Autopilot() {}

    static void steer(Game game) {
        if (game.state() != Game.State.PLAYING || game.hasPendingTurn()) return;

        Point head = game.head();
        Direction best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Direction d : Direction.values()) {
            if (d.isOpposite(game.direction())) continue;
            int x = head.x + d.dx, y = head.y + d.dy;
            if (!game.isFree(x, y)) continue;

            // Jangan masuk ke ruang sempit yang lebih kecil dari badan sendiri
            int room = room(game, x, y, game.length() * 2);
            double score = room < game.length() + 2 ? room - 1000 : -distanceToFood(game, x, y);
            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }
        if (best != null) game.turn(best);
    }

    /* Banyaknya kotak kosong yang bisa dicapai dari (x, y), paling banyak limit */
    private static int room(Game game, int x, int y, int limit) {
        boolean[][] seen = new boolean[Game.WIDTH][Game.HEIGHT];
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{x, y});
        seen[x][y] = true;
        int count = 0;
        while (!queue.isEmpty() && count < limit) {
            int[] cell = queue.poll();
            count++;
            for (Direction d : Direction.values()) {
                int nx = cell[0] + d.dx, ny = cell[1] + d.dy;
                if (nx < 0 || nx >= Game.WIDTH || ny < 0 || ny >= Game.HEIGHT || seen[nx][ny]) continue;
                seen[nx][ny] = true;
                if (game.isFree(nx, ny)) queue.add(new int[]{nx, ny});
            }
        }
        return count;
    }

    private static int distanceToFood(Game game, int x, int y) {
        int best = 0;
        boolean found = false;
        for (Food food : game.foods()) {
            int distance = Math.abs(food.x - x) + Math.abs(food.y - y);
            if (!found || distance < best) {
                best = distance;
                found = true;
            }
        }
        return best;
    }
}
