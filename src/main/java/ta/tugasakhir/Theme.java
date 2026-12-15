package ta.tugasakhir;

import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.IOException;
import java.io.InputStream;

/* Warna dan huruf yang dipakai di seluruh permainan. Warna yang sama ada juga di style.css. */
final class Theme {

    static final Color PAPER = Color.web("#f2ead8");
    static final Color PAPER_LIGHT = Color.web("#fbf6ea");
    static final Color INK = Color.web("#231c15");
    static final Color TOMATO = Color.web("#d9472b");
    static final Color GOLD = Color.web("#f0b429");
    static final Color LEAF = Color.web("#5e9a3c");
    static final Color FIELD = Color.web("#a8c66f");
    static final Color FIELD_DARK = Color.web("#a0be67");
    static final Color SNAKE = Color.web("#2f63b5");
    static final Color SNAKE_STRIPE = Color.web("#8fb3e8");
    static final Color STONE = Color.web("#8d877b");
    static final Color STONE_LIGHT = Color.web("#b8b1a3");
    static final Color STONE_SIDE = Color.web("#a09a8d");
    static final Color DEAD_STRIPE = Color.web("#c2bba9");

    static final String DISPLAY = "Archivo Black";
    static final String MONO = "Space Mono";

    private Theme() {}

    static void loadFonts() {
        for (String file : new String[]{"ArchivoBlack-Regular.ttf", "SpaceMono-Regular.ttf", "SpaceMono-Bold.ttf"}) {
            try (InputStream in = Theme.class.getResourceAsStream("/fonts/" + file)) {
                if (in != null) Font.loadFont(in, 12);
            } catch (IOException ignored) {
                // Tanpa huruf ini permainan tetap jalan, hanya tampilannya berbeda
            }
        }
    }

    static Font display(double size) {
        return Font.font(DISPLAY, size);
    }

    static Font monoBold(double size) {
        return Font.font(MONO, FontWeight.BOLD, size);
    }

    static Color shadow(double opacity) {
        return Color.color(INK.getRed(), INK.getGreen(), INK.getBlue(), opacity);
    }
}
