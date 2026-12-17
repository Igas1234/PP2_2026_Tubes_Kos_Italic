package kos.model;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Biaya tambahan di luar sewa: listrik, air, laundry, atau lainnya.
 * Jumlahnya = banyaknya pemakaian x tarif per satuan, misalnya
 * laundry 5 kg x Rp15.000, atau listrik 1 x Rp85.000 (token).
 * Meng-override {@link #hitungJumlah()} dengan rumus yang berbeda dari
 * {@link BiayaSewa} (POLIMORFISME).
 */
public class BiayaTambahan extends Biaya {

    private static final Set<String> JENIS_TAMBAHAN = Set.of("listrik", "air", "laundry", "lainnya");

    private final String jenis;
    private final BigDecimal banyak;
    private final BigDecimal tarifSatuan;

    public BiayaTambahan(String jenis, String keterangan, BigDecimal banyak, BigDecimal tarifSatuan) {
        super(keterangan);
        if (!JENIS_TAMBAHAN.contains(jenis)) {
            throw new IllegalArgumentException("Jenis biaya tambahan harus listrik, air, laundry, atau lainnya.");
        }
        if (banyak == null || banyak.signum() < 0) {
            throw new IllegalArgumentException("Banyak pemakaian tidak boleh kosong atau negatif.");
        }
        if (tarifSatuan == null || tarifSatuan.signum() < 0) {
            throw new IllegalArgumentException("Tarif tidak boleh kosong atau negatif.");
        }
        this.jenis = jenis;
        this.banyak = banyak;
        this.tarifSatuan = tarifSatuan;
    }

    /** Biaya tambahan dengan nominal tetap (banyak = 1). */
    public BiayaTambahan(String jenis, String keterangan, BigDecimal nominal) {
        this(jenis, keterangan, BigDecimal.ONE, nominal);
    }

    @Override
    public BigDecimal hitungJumlah() {
        return banyak.multiply(tarifSatuan).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    @Override
    public String getJenis() {
        return jenis;
    }

    public BigDecimal getBanyak() {
        return banyak;
    }

    public BigDecimal getTarifSatuan() {
        return tarifSatuan;
    }
}
