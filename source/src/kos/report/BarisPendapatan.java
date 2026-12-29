package kos.report;

import java.math.BigDecimal;

/** Satu baris laporan pendapatan: uang yang diterima per tipe kamar. Hanya untuk dibaca. */
public class BarisPendapatan {

    private final String namaTipe;
    private final int jumlahTransaksi;
    private final BigDecimal pendapatan;

    public BarisPendapatan(String namaTipe, int jumlahTransaksi, BigDecimal pendapatan) {
        this.namaTipe = namaTipe;
        this.jumlahTransaksi = jumlahTransaksi;
        this.pendapatan = pendapatan;
    }

    public String getNamaTipe() {
        return namaTipe;
    }

    public int getJumlahTransaksi() {
        return jumlahTransaksi;
    }

    public BigDecimal getPendapatan() {
        return pendapatan;
    }

    @Override
    public String toString() {
        return namaTipe + ": " + jumlahTransaksi + " transaksi, Rp" + pendapatan;
    }
}