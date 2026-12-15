package ta.tugasakhir;

import javafx.scene.Parent;
import javafx.scene.input.KeyCode;

/* Satu layar di jendela: menu utama atau layar permainan */
interface Screen {
    Parent root();

    void tick(double seconds);

    void handleKey(KeyCode code);
}
