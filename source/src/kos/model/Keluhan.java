package kos.model;

import java.time.LocalDate;

/** Entitas tabel {@code keluhan}: laporan masalah dari penghuni (terikat ke sewa). */
public class Keluhan {

    public static final String STATUS_BARU = "baru";
    public static final String STATUS_DIPROSES = "diproses";
    public static final String STATUS_SELESAI = "selesai";

    private int idKeluhan;
    private int idSewa;
    private LocalDate tanggalLapor;
    private String deskripsi;
    private String prioritas = "sedang";
    private String status = STATUS_BARU;

    private String namaPenghuni;
    private String nomorKamar;

    public Keluhan() {
    }

    public int getIdKeluhan() {
        return idKeluhan;
    }

    public void setIdKeluhan(int idKeluhan) {
        if (idKeluhan < 0) {
            throw new IllegalArgumentException("ID keluhan tidak boleh negatif.");
        }
        this.idKeluhan = idKeluhan;
    }

    public int getIdSewa() {
        return idSewa;
    }

    public void setIdSewa(int idSewa) {
        if (idSewa <= 0) {
            throw new IllegalArgumentException("Sewa (pelapor) wajib dipilih.");
        }
        this.idSewa = idSewa;
    }

    public LocalDate getTanggalLapor() {
        return tanggalLapor;
    }

    public void setTanggalLapor(LocalDate tanggalLapor) {
        if (tanggalLapor == null) {
            throw new IllegalArgumentException("Tanggal lapor wajib diisi.");
        }
        this.tanggalLapor = tanggalLapor;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        if (deskripsi == null || deskripsi.isBlank()) {
            throw new IllegalArgumentException("Deskripsi keluhan wajib diisi.");
        }
        this.deskripsi = deskripsi.trim();
    }

    public String getPrioritas() {
        return prioritas;
    }

    public void setPrioritas(String prioritas) {
        if (!"rendah".equals(prioritas) && !"sedang".equals(prioritas) && !"tinggi".equals(prioritas)) {
            throw new IllegalArgumentException("Prioritas harus rendah, sedang, atau tinggi.");
        }
        this.prioritas = prioritas;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        if (!STATUS_BARU.equals(status) && !STATUS_DIPROSES.equals(status)
                && !STATUS_SELESAI.equals(status)) {
            throw new IllegalArgumentException("Status keluhan harus baru, diproses, atau selesai.");
        }
        this.status = status;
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
}
