package kos.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Entitas tabel {@code perbaikan}: tindakan perbaikan atas sebuah keluhan. */
public class Perbaikan {

    private int idPerbaikan;
    private int idKeluhan;
    private int idPengguna;
    private LocalDate tanggalMulai;
    private LocalDate tanggalSelesai;
    private String tindakan;
    private BigDecimal biaya = BigDecimal.ZERO;

    private String namaPetugas;

    public Perbaikan() {
    }

    /** Perbaikan dianggap selesai jika tanggal selesai sudah diisi. */
    public boolean isSelesai() {
        return tanggalSelesai != null;
    }

    public int getIdPerbaikan() {
        return idPerbaikan;
    }

    public void setIdPerbaikan(int idPerbaikan) {
        if (idPerbaikan < 0) {
            throw new IllegalArgumentException("ID perbaikan tidak boleh negatif.");
        }
        this.idPerbaikan = idPerbaikan;
    }

    public int getIdKeluhan() {
        return idKeluhan;
    }

    public void setIdKeluhan(int idKeluhan) {
        if (idKeluhan <= 0) {
            throw new IllegalArgumentException("Keluhan wajib dipilih.");
        }
        this.idKeluhan = idKeluhan;
    }

    public int getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(int idPengguna) {
        if (idPengguna <= 0) {
            throw new IllegalArgumentException("Petugas wajib diisi.");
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

    public void setTanggalSelesai(LocalDate tanggalSelesai) {
        if (tanggalSelesai != null && tanggalMulai != null && tanggalSelesai.isBefore(tanggalMulai)) {
            throw new IllegalArgumentException("Tanggal selesai tidak boleh sebelum tanggal mulai.");
        }
        this.tanggalSelesai = tanggalSelesai;
    }

    public String getTindakan() {
        return tindakan;
    }

    public void setTindakan(String tindakan) {
        this.tindakan = tindakan;
    }

    public BigDecimal getBiaya() {
        return biaya;
    }

    public void setBiaya(BigDecimal biaya) {
        if (biaya == null || biaya.signum() < 0) {
            throw new IllegalArgumentException("Biaya tidak boleh kosong atau negatif.");
        }
        this.biaya = biaya;
    }

    public String getNamaPetugas() {
        return namaPetugas;
    }

    public void setNamaPetugas(String namaPetugas) {
        this.namaPetugas = namaPetugas;
    }
}
