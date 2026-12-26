package kos.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entitas tabel {@code sewa}: kontrak penghuni menempati kamar.
 * {@code hargaSewa} adalah salinan harga tipe kamar saat sewa dibuat.
 */
public class Sewa {

    public static final String STATUS_AKTIF = "aktif";
    public static final String STATUS_SELESAI = "selesai";

    private int idSewa;
    private int idPenghuni;
    private int idKamar;
    private int idPengguna;
    private LocalDate tanggalMulai;
    private LocalDate tanggalSelesai;
    private BigDecimal hargaSewa = BigDecimal.ZERO;
    private String status = STATUS_AKTIF;
    private String namaPenghuni;
    private String nomorKamar;

    public Sewa() {
    }

    public int getIdSewa() {
        return idSewa;
    }

    public void setIdSewa(int idSewa) {
        if (idSewa < 0) {
            throw new IllegalArgumentException("ID sewa tidak boleh negatif.");
        }
        this.idSewa = idSewa;
    }

    public int getIdPenghuni() {
        return idPenghuni;
    }

    public void setIdPenghuni(int idPenghuni) {
        if (idPenghuni <= 0) {
            throw new IllegalArgumentException("Penghuni wajib dipilih.");
        }
        this.idPenghuni = idPenghuni;
    }

    public int getIdKamar() {
        return idKamar;
    }

    public void setIdKamar(int idKamar) {
        if (idKamar <= 0) {
            throw new IllegalArgumentException("Kamar wajib dipilih.");
        }
        this.idKamar = idKamar;
    }

    public int getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(int idPengguna) {
        if (idPengguna <= 0) {
            throw new IllegalArgumentException("Petugas (pengguna) wajib diisi.");
        }
        this.idPengguna = idPengguna;
    }

    public LocalDate getTanggalMulai() {
        return tanggalMulai;
    }

    public void setTanggalMulai(LocalDate tanggalMulai) {
        if (tanggalMulai == null) {
            throw new IllegalArgumentException("Tanggal mulai wajib diisi.");
        }
        this.tanggalMulai = tanggalMulai;
    }

    public LocalDate getTanggalSelesai() {
        return tanggalSelesai;
    }

    /** Boleh null (sewa masih berjalan), tapi tidak boleh sebelum tanggal mulai. */
    public void setTanggalSelesai(LocalDate tanggalSelesai) {
        if (tanggalSelesai != null && tanggalMulai != null && tanggalSelesai.isBefore(tanggalMulai)) {
            throw new IllegalArgumentException("Tanggal selesai tidak boleh sebelum tanggal mulai.");
        }
        this.tanggalSelesai = tanggalSelesai;
    }

    public BigDecimal getHargaSewa() {
        return hargaSewa;
    }

    public void setHargaSewa(BigDecimal hargaSewa) {
        if (hargaSewa == null || hargaSewa.signum() < 0) {
            throw new IllegalArgumentException("Harga sewa tidak boleh kosong atau negatif.");
        }
        this.hargaSewa = hargaSewa;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (!STATUS_AKTIF.equals(status) && !STATUS_SELESAI.equals(status)) {
            throw new IllegalArgumentException("Status sewa harus 'aktif' atau 'selesai'.");
        }
        this.status = status;
    }

    public boolean isAktif() {
        return STATUS_AKTIF.equals(status);
    }

    public String getNamaPenghuni() {
        return namaPenghuni;
    }

    public void setNamaPenghuni(String namaPenghuni) {
        this.namaPenghuni = namaPenghuni;
    }

    public String getNomorKamar() {
        return nomorKamar;
    }

    public void setNomorKamar(String nomorKamar) {
        this.nomorKamar = nomorKamar;
    }

    @Override
    public String toString() {
        return nomorKamar + " - " + namaPenghuni;
    }
}