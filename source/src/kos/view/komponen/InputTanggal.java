package kos.view.komponen;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Calendar;
import java.util.Date;

import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;

/** Input tanggal dd/MM/yyyy berbasis JSpinner + SpinnerDateModel, hasilnya LocalDate. */
public class InputTanggal extends JSpinner {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final DateEditor editor;

    public InputTanggal(LocalDate awal) {
        super(new SpinnerDateModel(keDate(awal), null, null, Calendar.DAY_OF_MONTH));
        editor = new DateEditor(this, "dd/MM/yyyy");
        editor.getTextField().setColumns(8); // lebar tetap, tidak menyusut mengikuti isi
        editor.getFormat().setLenient(false); // 31/02/2026 ditolak, bukan digeser menjadi 03/03/2026
        // Bawaan JSpinner mengembalikan teks salah ke tanggal lama saat fokus pindah, sehingga
        // tanggal lama bisa tersimpan tanpa disadari. COMMIT membiarkan teks salah tetap terlihat.
        editor.getTextField().setFocusLostBehavior(JFormattedTextField.COMMIT);
        setEditor(editor);
    }

    public void setTanggal(LocalDate tanggal) {
        setValue(keDate(tanggal));
    }

    /** Menampilkan tanggal untuk tabel/label dengan format yang sama; null menjadi "-". */
    public static String format(LocalDate tanggal) {
        return tanggal == null ? "-" : FORMAT.format(tanggal);
    }

    /**
     * Tanggal yang sedang tertulis di input.
     *
     * @param namaField dipakai di pesan kesalahan, misalnya "Tanggal mulai"
     * @throws IllegalArgumentException jika teksnya bukan tanggal yang benar
     */
    public LocalDate ambil(String namaField) {
        LocalDate tanggal;
        try {
            tanggal = LocalDate.parse(editor.getTextField().getText().trim(), FORMAT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    namaField + " tidak valid. Gunakan format tanggal/bulan/tahun, misalnya 05/12/2026.");
        }
        if (tanggal.getYear() < 1000) {
            throw new IllegalArgumentException(namaField + ": tahun harus 4 digit, misalnya 2026.");
        }
        return tanggal;
    }

    private static Date keDate(LocalDate tanggal) {
        return Date.from(tanggal.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
