package ta.tugasakhir;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/* Potongan tampilan kecil yang dipakai di beberapa layar */
final class Ui {

    private Ui() {}

    static Label label(String text, String... styles) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styles);
        return label;
    }

    static Button button(String text, Runnable action, String... styles) {
        Button button = new Button(text);
        button.getStyleClass().addAll(styles);
        button.setFocusTraversable(false); // supaya Spasi tidak ikut menekan tombol
        button.setOnAction(e -> action.run());
        return button;
    }

    static Region spacer() {
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        return space;
    }

    /* Baris "nama ........ nilai" */
    static HBox statRow(String name, Label value) {
        HBox row = new HBox(label(name, "stat-name"), spacer(), value);
        row.getStyleClass().add("stat-row");
        row.setAlignment(Pos.BASELINE_LEFT);
        return row;
    }

    /* Baris "[tombol] keterangan" */
    static HBox keyRow(String key, String action) {
        Label cap = label(key, "key");
        cap.setMinWidth(Region.USE_PREF_SIZE);
        HBox row = new HBox(10, cap, label(action, "key-action"));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /* Baris dengan gambar kecil dari papan, untuk penjelasan cara main */
    static HBox iconRow(Node icon, String text) {
        Label label = label(text, "rule-text");
        label.setWrapText(true);
        HBox row = new HBox(14, icon, label);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    static Canvas icon() {
        return new Canvas(BoardRenderer.CELL_SIZE + 4, BoardRenderer.CELL_SIZE + 4);
    }
}
