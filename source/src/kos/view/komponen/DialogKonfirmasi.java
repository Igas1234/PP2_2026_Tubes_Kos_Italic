package kos.view.komponen;

import java.awt.Component;
import java.awt.GridLayout;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import kos.util.Tema;

/** Dialog konfirmasi dan pesan dengan gaya tombol aplikasi (bukan tombol bawaan Nimbus). */
public final class DialogKonfirmasi {

    private DialogKonfirmasi() {
    }

    /**
     * @param teksYa teks tombol setuju, sebaiknya nama aksinya (misalnya "Terbitkan")
     * @return true hanya jika tombol setuju ditekan (Batal, Esc, dan tombol X = false)
     */
    public static boolean tanya(Component induk, String judul, String pesan, String teksYa) {
        return tanya(induk, judul, pesan, Tombol.utama(teksYa));
    }

    /** Sama seperti {@link #tanya}, dengan tombol setuju berwarna merah untuk aksi berdampak besar. */
    public static boolean tanyaBahaya(Component induk, String judul, String pesan, String teksYa) {
        return tanya(induk, judul, pesan, Tombol.bahaya(teksYa));
    }

    private static boolean tanya(Component induk, String judul, String pesan, JButton btnYa) {
        // Pilihan awal = Batal, supaya Enter yang tidak sengaja tidak langsung menjalankan aksi.
        return tampilkan(induk, judul, pesan, JOptionPane.QUESTION_MESSAGE, btnYa, Tombol.sekunder("Batal")) == btnYa;
    }

    /** @param jenisPesan JOptionPane.INFORMATION_MESSAGE, WARNING_MESSAGE, atau ERROR_MESSAGE */
    public static void pesan(Component induk, String judul, String pesan, int jenisPesan) {
        tampilkan(induk, judul, pesan, jenisPesan, Tombol.utama("OK"));
    }

    /** Tombol terakhir menjadi pilihan awal. @return tombol yang ditekan, atau null/lainnya jika ditutup */
    private static Object tampilkan(Component induk, String judul, String pesan, int jenisPesan, JButton... tombol) {
        JOptionPane panel = new JOptionPane(isiPesan(pesan), jenisPesan, JOptionPane.DEFAULT_OPTION, null, tombol,
                tombol[tombol.length - 1]);
        for (JButton t : tombol) {
            t.addActionListener(e -> panel.setValue(t)); // JOptionPane menutup dialog saat nilainya terisi
        }
        JDialog dialog = panel.createDialog(induk, judul);
        dialog.setVisible(true);
        dialog.dispose();
        return panel.getValue();
    }

    /** Satu label per baris dengan ruang cadangan di kanan, agar huruf terakhir tidak terpotong. */
    private static JPanel isiPesan(String pesan) {
        JPanel isi = new JPanel(new GridLayout(0, 1, 0, 3));
        isi.setOpaque(false);
        for (String baris : String.valueOf(pesan).split("\n")) {
            JLabel lbl = new JLabel();
            lbl.putClientProperty("html.disable", Boolean.TRUE); // teks dari data tampil apa adanya
            lbl.setText(baris.isEmpty() ? " " : baris);
            lbl.setFont(Tema.FONT_BIASA);
            Tema.padding(lbl, 0, 0, 0, 8);
            isi.add(lbl);
        }
        return isi;
    }
}
