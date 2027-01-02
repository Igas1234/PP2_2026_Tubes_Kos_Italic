package kos.view.komponen;

/** Isi combo box: objek aslinya + teks yang tampil (misalnya nama + NIK). */
public record Pilihan<T>(T nilai, String label) {

    @Override
    public String toString() {
        return label; // JComboBox menampilkan toString()
    }
}
