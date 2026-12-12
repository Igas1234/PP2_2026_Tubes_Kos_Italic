package kos.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Biaya sewa kamar bulanan. Mewarisi {@link Biaya} (PEWARISAN), meng-override
 * {@link #hitungJumlah()} (POLIMORFISME), dan meng-implement {@link Dendaable}
 * (INTERFACE) karena sewa yang terlambat dibayar dikenai denda.
 */
public class BiayaSewa extends Biaya implements Dendaable {

    private final BigDecimal hargaSewa;
    private final LocalDate jatuhTempo;

    public BiayaSewa(String keterangan, BigDecimal hargaSewa, LocalDate jatuhTempo) {
        super(keterangan);
        if (hargaSewa == null || hargaSewa.signum() < 0) {
            throw new IllegalArgumentException("Harga sewa tidak boleh kosong atau negatif.");
        }
        if (jatuhTempo == null) {
            throw new IllegalArgumentException("Jatuh tempo wajib diisi.");
        }
        this.hargaSewa = hargaSewa;
        this.jatuhTempo = jatuhTempo;
    }

    @Override
    public BigDecimal hitungJumlah() {
        return hargaSewa;
    }

    @Override
    public String getJenis() {
        return "sewa";
    }

    @Override
    public BigDecimal hitungDenda(LocalDate tanggalAcuan) {
        if (tanggalAcuan != null && tanggalAcuan.isAfter(jatuhTempo)) {
            return DENDA_TETAP;
        }
        return BigDecimal.ZERO;
    }

    public BigDecimal getHargaSewa() {
        return hargaSewa;
    }

    public LocalDate getJatuhTempo() {
        return jatuhTempo;
    }
}
