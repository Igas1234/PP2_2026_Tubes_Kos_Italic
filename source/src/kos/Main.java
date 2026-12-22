package kos;

import javax.swing.SwingUtilities;

import kos.util.Tema;
import kos.view.LoginForm;

/** Titik masuk aplikasi Manajemen Kos "Kosan Italic". */
public class Main {

    public static void main(String[] args) {
        Tema.pasangLookAndFeel();
        // Semua pembuatan/perubahan komponen Swing wajib di Event Dispatch Thread (EDT).
        SwingUtilities.invokeLater(() -> new LoginForm().setVisible(true));
    }
}
