package kos.dao;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import kos.model.DetailTagihan;
import kos.model.Sewa;
import kos.model.Tagihan;

/** DAO untuk tabel tagihan (header) beserta rinciannya. */
public interface TagihanDao extends Dao<Tagihan, Integer> {

    /**
     * Pencarian tagihan.
     *
     * @param tahun  tahun periode (0 = semua tahun)
     * @param bulan  1-12 (0 = semua bulan pada tahun itu)
     * @param status belum_lunas/cicil/lunas (null = semua status)
     */
    List<Tagihan> cari(int tahun, int bulan, String status) throws SQLException;

    /** Tagihan berstatus belum_lunas atau cicil, urut jatuh tempo. */
    List<Tagihan> findBelumLunas() throws SQLException;

    /** Nomor kamar dari sewa (untuk keterangan baris "Sewa kamar ..."). */
    Optional<String> findNomorKamar(int idSewa) throws SQLException;

    /** true jika sewa sudah punya tagihan pada periode itu. */
    boolean adaTagihan(int idSewa, LocalDate periode) throws SQLException;

    /**
     * Data sewa yang diperlukan untuk menerbitkan tagihan (harga_sewa, tanggal mulai, status).
     * Dipakai sampai SewaDao milik modul Sewa tersedia.
     */
    Optional<Sewa> findSewa(int idSewa) throws SQLException;

    /** ID sewa aktif yang BELUM punya tagihan pada periode itu (untuk terbitkan semua). */
    List<Integer> findIdSewaAktifTanpaTagihan(LocalDate periode) throws SQLException;

    /**
     * Menyimpan header + semua detail dalam SATU transaksi:
     * buat nomor TGH-YYYYMM-0001, insert header (total 0), insert detail,
     * lalu total = SUM(detail). Jika satu langkah gagal, semuanya di-rollback.
     *
     * @return tagihan dengan id, nomor, dan total yang sudah terisi
     */
    Tagihan insertDenganDetail(Tagihan tagihan, List<DetailTagihan> daftarDetail) throws SQLException;

    /**
     * Menambah SATU baris denda untuk setiap tagihan yang sudah lewat jatuh tempo
     * (jatuh_tempo < tanggalAcuan), belum lunas, dan belum punya baris denda.
     * Total dan status tiap tagihan dihitung ulang. Semua dalam satu transaksi.
     *
     * @return jumlah tagihan yang dikenai denda
     */
    int tambahDendaJatuhTempo(LocalDate tanggalAcuan, BigDecimal nominalDenda) throws SQLException;
}