package kos.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Satu baris "Aktivitas Terbaru" di Dashboard: gabungan pembayaran dan
 * keluhan (bukan tabel sendiri; diisi DAO dari UNION dua query).
 * Kontraknya ada di dokumen/PERMINTAAN_BACKEND.md bagian 3.4.
 */
public class Aktivitas {

    public static final String JENIS_PEMBAYARAN = "pembayaran";
    public static final String JENIS_KELUHAN = "keluhan";

    private LocalDate tanggal;
    private String jenis;
    /** Pembayaran: pembayaran.keterangan; keluhan: keluhan.deskripsi. */
    private String keterangan;
    /** Pembayaran: jumlah_bayar; keluhan: null. */
    private BigDecimal jumlah;
    private String namaPenghuni;
    private String nomorKamar;

    public Aktivitas() {
    }

    public Aktivitas(LocalDate tanggal, String jenis, String keterangan, BigDecimal jumlah,
            String namaPenghuni, String nomorKamar) {
        this.tanggal = tanggal;
        this.jenis = jenis;
        this.keterangan = keterangan;
        this.jumlah = jumlah;
        this.namaPenghuni = namaPenghuni;
        this.nomorKamar = nomorKamar;
    }

    public boolean isPembayaran() {
        return JENIS_PEMBAYARAN.equals(jenis);
    }

    public LocalDate getTanggal() {
        return tanggal;
    }

    public void setTanggal(LocalDate tanggal) {
        this.tanggal = tanggal;
    }

    public String getJenis() {
        return jenis;
    }

    public void setJenis(String jenis) {
        this.jenis = jenis;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan;
    }

    public BigDecimal getJumlah() {
        return jumlah;
    }

    public void setJumlah(BigDecimal jumlah) {
        this.jumlah = jumlah;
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
