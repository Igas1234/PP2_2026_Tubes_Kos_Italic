package kos.dao;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import kos.model.Pembayaran;

/** DAO untuk tabel pembayaran. Pembayaran tidak bisa diubah atau dihapus. */
public interface PembayaranDao extends Dao<Pembayaran, Integer> {

    /** Pembayaran dengan tanggal_bayar di antara dari dan sampai (inklusif); null = tanpa batas. */
    List<Pembayaran> cari(LocalDate dari, LocalDate sampai) throws SQLException;

    /** Riwayat pembayaran (cicilan) satu tagihan. */
    List<Pembayaran> findByTagihan(int idTagihan) throws SQLException;

    /** SUM(jumlah_bayar) satu tagihan (0 jika belum ada). */
    BigDecimal totalDibayar(int idTagihan) throws SQLException;

    /**
     * Dalam SATU transaksi: kunci baris tagihan (FOR UPDATE), periksa ulang sisa,
     * buat nomor BYR-YYYYMMDD-0001, insert pembayaran, lalu perbarui status tagihan
     * dengan Tagihan.tentukanStatus.
     *
     * @throws IllegalStateException jika tagihan tidak ada, sudah lunas, atau jumlah melebihi sisa
     */
    Pembayaran insertDanPerbaruiStatus(Pembayaran pembayaran) throws SQLException;
}