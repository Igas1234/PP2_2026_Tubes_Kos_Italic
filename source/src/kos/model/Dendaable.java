package kos.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * INTERFACE: "kontrak" untuk sesuatu yang bisa dikenai denda keterlambatan.
 * Kelas yang meng-implement interface ini wajib menyediakan
 * {@link #hitungDenda(LocalDate)}. Saat ini dipakai oleh {@link BiayaSewa}.
 */
public interface Dendaable {

    /** Denda tetap per tagihan yang terlambat (sesuai data uji: Rp50.000). */
    BigDecimal DENDA_TETAP = new BigDecimal("50000.00");

    /**
     * Menghitung denda bila dibayar/diperiksa pada {@code tanggalAcuan}.
     *
     * @return 0 jika belum lewat jatuh tempo
     */
    BigDecimal hitungDenda(LocalDate tanggalAcuan);

    /** Method default: true jika ada denda pada tanggal acuan. */
    default boolean kenaDenda(LocalDate tanggalAcuan) {
        return hitungDenda(tanggalAcuan).signum() > 0;
    }
}
