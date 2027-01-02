package kos.view.komponen;

import java.awt.Component;

import javax.swing.JOptionPane;

/** Dialog konfirmasi sebelum aksi yang tidak bisa dibatalkan. */
public final class DialogKonfirmasi {

    private DialogKonfirmasi() {
    }

    /**
     * @param teksYa teks tombol setuju, sebaiknya nama aksinya (misalnya "Check-out")
     * @return true hanya jika tombol setuju ditekan (Batal, Esc, dan tombol X = false)
     */
    public static boolean tanya(Component induk, String judul, String pesan, String teksYa) {
        Object[] pilihan = {teksYa, "Batal"};
        // Pilihan awal = Batal, supaya Enter yang tidak sengaja tidak langsung menjalankan aksi.
        int jawab = JOptionPane.showOptionDialog(induk, pesan, judul, JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, pilihan, pilihan[1]);
        return jawab == 0;
    }
}
