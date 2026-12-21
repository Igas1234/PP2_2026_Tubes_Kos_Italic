package kos.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * ABSTRAKSI: konsep umum "sebuah biaya dalam tagihan". Kelas ini tidak bisa
 * di-new langsung; setiap jenis biaya (sewa, listrik, air, ...) menjadi
 * subclass yang menentukan sendiri cara menghitung jumlahnya.
 *
 * PEWARISAN: {@link BiayaSewa} dan {@link BiayaTambahan} mewarisi field
 * keterangan dan method {@link #toDetailTagihan()} dari kelas ini.
 *
 * POLIMORFISME: {@link #totalDari(List)} memanggil {@code hitungJumlah()}
 * pada setiap objek tanpa peduli kelas aslinya; Java memilih versi method
 * yang sesuai (dynamic binding).
 */
public abstract class Biaya {

    private String keterangan;

    protected Biaya(String keterangan) {
        setKeterangan(keterangan);
    }

    /** Setiap subclass WAJIB menentukan cara menghitung jumlah biayanya. */
    public abstract BigDecimal hitungJumlah();

    /** Nilai kolom detail_tagihan.jenis untuk biaya ini. */
    public abstract String getJenis();

    public String getKeterangan() {
        return keterangan;
    }

    public final void setKeterangan(String keterangan) {
        if (keterangan == null || keterangan.isBlank()) {
            throw new IllegalArgumentException("Keterangan biaya wajib diisi.");
        }
        if (keterangan.length() > 100) {
            throw new IllegalArgumentException("Keterangan biaya maksimal 100 karakter.");
        }
        this.keterangan = keterangan.trim();
    }

    /** Mengubah biaya menjadi satu baris detail tagihan (siap disimpan DAO). */
    public DetailTagihan toDetailTagihan() {
        return new DetailTagihan(getJenis(), keterangan, hitungJumlah());
    }

    /** Menjumlahkan banyak biaya sekaligus (contoh polimorfisme). */
    public static BigDecimal totalDari(List<? extends Biaya> daftarBiaya) {
        BigDecimal total = BigDecimal.ZERO;
        for (Biaya b : daftarBiaya) {
            total = total.add(b.hitungJumlah());
        }
        return total;
    }

    @Override
    public String toString() {
        return getJenis() + " - " + keterangan + " : " + hitungJumlah();
    }
}
