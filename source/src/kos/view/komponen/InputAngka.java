package kos.view.komponen;

import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/** Input bilangan bulat (lantai, tahun) berbasis JSpinner, tanpa pemisah ribuan. */
public class InputAngka extends JSpinner {

    private static final long serialVersionUID = 1L;

    private final int min;
    private final int maks;
    private final NumberEditor editor;

    public InputAngka(int awal, int min, int maks) {
        super(new SpinnerNumberModel(awal, min, maks, 1));
        this.min = min;
        this.maks = maks;
        editor = new NumberEditor(this, "0");
        editor.getTextField().setColumns(5);
        // Sama seperti InputTanggal: ketikan salah tidak diam-diam diganti nilai lama saat fokus pindah.
        editor.getTextField().setFocusLostBehavior(JFormattedTextField.COMMIT);
        setEditor(editor);
    }

    /** @throws IllegalArgumentException jika teksnya bukan angka atau di luar batas */
    public int ambil(String namaField) {
        String teks = editor.getTextField().getText().trim();
        if (teks.matches("\\d{1,9}")) {
            int nilai = Integer.parseInt(teks);
            if (nilai >= min && nilai <= maks) {
                return nilai;
            }
        }
        throw new IllegalArgumentException(namaField + " harus berupa angka "
                + (maks == Integer.MAX_VALUE ? "minimal " + min : min + " sampai " + maks) + ".");
    }
}
