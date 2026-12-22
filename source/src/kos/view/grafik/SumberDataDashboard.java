package kos.view.grafik;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import kos.model.Aktivitas;

/**
 * Sumber angka untuk halaman Dashboard. Nama, parameter, dan tipe kembalian
 * SAMA PERSIS dengan method DashboardController di
 * dokumen/PERMINTAAN_BACKEND.md bagian 3.4, supaya beralih dari data contoh
 * ke data asli tidak mengubah halaman.
 *
 * Implementasi:
 * <ul>
 *   <li>{@link SumberDataContoh}: angka contoh (SEMENTARA).</li>
 *   <li>{@link SumberDataController}: memanggil DashboardController (data asli).</li>
 * </ul>
 * Semua method dipanggil dari thread latar (SwingWorker), bukan dari EDT.
 */
public interface SumberDataDashboard {

    // ---- Sudah ada di kontrak (bagian 3.4) ----

    /** Kunci selalu lengkap: kosong, terisi, perbaikan. */
    Map<String, Integer> jumlahKamarPerStatus() throws SQLException;

    int jumlahPenghuniAktif() throws SQLException;

    /** Status belum_lunas + cicil (semua periode). */
    int jumlahTagihanBelumLunas() throws SQLException;

    BigDecimal totalTunggakan() throws SQLException;

    BigDecimal pendapatanBulanIni() throws SQLException;

    /** Status baru + diproses. */
    int jumlahKeluhanTerbuka() throws SQLException;

    // ---- Permintaan tambahan (bagian 3.4, "Tambahan untuk grafik") ----

    /** {@code jumlahBulan} bulan terakhir sampai bulan berjalan, urut dari yang terlama; bulan tanpa pembayaran = 0. */
    Map<YearMonth, BigDecimal> pendapatanPerBulan(int jumlahBulan) throws SQLException;

    /** Kunci selalu lengkap: baru, diproses, selesai. */
    Map<String, Integer> jumlahKeluhanPerStatus() throws SQLException;

    /** Kunci selalu lengkap: lunas, cicil, belum_lunas. */
    Map<String, Integer> jumlahTagihanPerStatus(YearMonth periode) throws SQLException;

    /** Tagihan lunas / semua tagihan periode itu x 100 (0 jika tidak ada tagihan). */
    double persenTagihanLunas(YearMonth periode) throws SQLException;

    /** Pembayaran + keluhan terbaru, urut tanggal terbaru dulu, maksimal {@code batas} baris. */
    List<Aktivitas> aktivitasTerbaru(int batas) throws SQLException;

    /** true jika angka yang diberikan hanya contoh (ditampilkan sebagai tanda di halaman). */
    default boolean isDataContoh() {
        return false;
    }
}
