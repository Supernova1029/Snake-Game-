package ta.tugasakhir;

import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/* Serpihan kecil, tulisan skor dan getaran layar */
class Effects {

    static class Particle {
        double x, y, vx, vy, life, duration;
        Color color;
        String text;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final Random random;
    private double shake;

    Effects(Random random) {
        this.random = random;
    }

    void clear() {
        particles.clear();
        shake = 0;
    }

    void shake() {
        shake = 0.35;
    }

    void celebrate(Food food) {
        Color color = food.special ? Color.web("#ffc93c") : Color.web("#ff5a5f");
        for (int i = 0; i < (food.special ? 18 : 10); i++) {
            double angle = random.nextDouble() * Math.PI * 2, speed = 50 + random.nextDouble() * 110;
            addParticle(food, Math.cos(angle) * speed, Math.sin(angle) * speed, 0.5, color, null);
        }
        addParticle(food, 0, -45, 0.8, Color.WHITE, "+" + food.points);
    }

    private void addParticle(Point from, double vx, double vy, double duration, Color color, String text) {
        Particle p = new Particle();
        p.x = BoardRenderer.centerX(from);
        p.y = BoardRenderer.centerY(from);
        p.vx = vx;
        p.vy = vy;
        p.life = p.duration = duration;
        p.color = color;
        p.text = text;
        particles.add(p);
    }

    void update(double seconds) {
        shake = Math.max(0, shake - seconds);
        for (Iterator<Particle> it = particles.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.x += p.vx * seconds;
            p.y += p.vy * seconds;
            p.life -= seconds;
            if (p.life <= 0) it.remove();
        }
    }

    double shakeAmount() {
        return shake;
    }

    List<Particle> particles() {
        return particles;
    }
}
