package kos.model;

/**
 * Entitas tabel {@code kamar}. Field {@code namaTipe} bukan kolom tabel kamar,
 * tetapi diisi DAO dari JOIN ke tipe_kamar supaya mudah ditampilkan di tabel.
 */
public class Kamar {

    public static final String STATUS_KOSONG = "kosong";
    public static final String STATUS_TERISI = "terisi";
    public static final String STATUS_PERBAIKAN = "perbaikan";

    private int idKamar;
    private String nomorKamar;
    private int idTipe;
    private String namaTipe;
    private int lantai = 1;
    private String status = STATUS_KOSONG;

    public Kamar() {
    }

    public static boolean isStatusValid(String status) {
        return STATUS_KOSONG.equals(status)
                || STATUS_TERISI.equals(status)
                || STATUS_PERBAIKAN.equals(status);
    }

    public int getIdKamar() {
        return idKamar;
    }

    public void setIdKamar(int idKamar) {
        if (idKamar < 0) {
            throw new IllegalArgumentException("ID kamar tidak boleh negatif.");
        }
        this.idKamar = idKamar;
    }

    public String getNomorKamar() {
        return nomorKamar;
    }

    public void setNomorKamar(String nomorKamar) {
        if (nomorKamar == null || nomorKamar.isBlank()) {
            throw new IllegalArgumentException("Nomor kamar wajib diisi.");
        }
        if (nomorKamar.trim().length() > 10) {
            throw new IllegalArgumentException("Nomor kamar maksimal 10 karakter.");
        }
        this.nomorKamar = nomorKamar.trim();
    }

    public int getIdTipe() {
        return idTipe;
    }

    public void setIdTipe(int idTipe) {
        if (idTipe <= 0) {
            throw new IllegalArgumentException("Tipe kamar wajib dipilih.");
        }
        this.idTipe = idTipe;
    }

    public String getNamaTipe() {
        return namaTipe;
    }

    public void setNamaTipe(String namaTipe) {
        this.namaTipe = namaTipe;
    }

    public int getLantai() {
        return lantai;
    }

    public void setLantai(int lantai) {
        if (lantai < 1) {
            throw new IllegalArgumentException("Lantai minimal 1.");
        }
        this.lantai = lantai;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (!isStatusValid(status)) {
            throw new IllegalArgumentException("Status kamar harus kosong, terisi, atau perbaikan.");
        }
        this.status = status;
    }

    @Override
    public String toString() {
        return "Kamar " + nomorKamar;
    }
}
