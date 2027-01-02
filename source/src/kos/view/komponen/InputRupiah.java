package kos.view.komponen;

import java.math.BigDecimal;

import javax.swing.JTextField;

/** Input nominal rupiah: menerima 1500000, 1.500.000, Rp1.500.000, atau 1500000,50. */
public class InputRupiah extends JTextField {

    private static final long serialVersionUID = 1L;
    /** Batas kolom DECIMAL(12,2) di database. */
    private static final BigDecimal MAKS = new BigDecimal("9999999999.99");

    public InputRupiah(int kolom) {
        super(kolom);
    }

    public void setNilai(BigDecimal nilai) {
        setText(nilai.stripTrailingZeros().toPlainString().replace('.', ','));
    }

    /**
     * Titik hanya diterima sebagai pemisah ribuan yang benar, supaya "1.5" tidak terbaca 15.
     *
     * @return nilai yang diketik, atau null jika kosong (aturan wajib isi dan batas bawah dicek model/controller)
     * @throws IllegalArgumentException jika bukan angka atau terlalu besar
     */
    public BigDecimal ambil(String namaField) {
        String t = getText().trim().replaceFirst("(?i)^rp\\.?\\s*", "");
        if (t.isEmpty()) {
            return null;
        }
        if (!t.matches("-?(\\d+|\\d{1,3}(\\.\\d{3})+)(,\\d{1,2})?")) {
            throw new IllegalArgumentException(namaField + " harus berupa angka, misalnya 1500000 atau 1.500.000.");
        }
        BigDecimal nilai = new BigDecimal(t.replace(".", "").replace(',', '.'));
        if (nilai.compareTo(MAKS) > 0) {
            throw new IllegalArgumentException(namaField + " terlalu besar.");
        }
        return nilai;
    }
}
