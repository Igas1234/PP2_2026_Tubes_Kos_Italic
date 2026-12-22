package kos.view.grafik;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import kos.model.Aktivitas;
// AKTIFKAN: import kos.controller.DashboardController;

/**
 * Sumber data ASLI untuk Dashboard: semua method hanya meneruskan ke
 * {@code kos.controller.DashboardController} (milik Danny). Tidak ada SQL di sini.
 *
 * STATUS: DashboardController BELUM ADA, jadi baris pemanggilnya masih
 * dikomentari (kalau tidak, build gagal). Cara mengaktifkan setelah
 * DashboardController selesai:
 * <ol>
 *   <li>Di file ini: hapus semua tanda {@code // AKTIFKAN: } (import, field, dan
 *       baris {@code return}), lalu hapus semua baris {@code throw belumSiap();}.</li>
 *   <li>Di {@code kos.view.DashboardPanel}: ganti {@code new SumberDataContoh()}
 *       menjadi {@code new SumberDataController()} (satu baris).</li>
 *   <li>Hapus {@link SumberDataContoh}.</li>
 * </ol>
 */
public class SumberDataController implements SumberDataDashboard {

    // AKTIFKAN: private final DashboardController controller = new DashboardController();

    private static UnsupportedOperationException belumSiap() {
        return new UnsupportedOperationException(
                "DashboardController belum dibuat. Pakai SumberDataContoh dulu (lihat SumberDataController).");
    }

    @Override
    public Map<String, Integer> jumlahKamarPerStatus() throws SQLException {
        // AKTIFKAN: return controller.jumlahKamarPerStatus();
        throw belumSiap();
    }

    @Override
    public int jumlahPenghuniAktif() throws SQLException {
        // AKTIFKAN: return controller.jumlahPenghuniAktif();
        throw belumSiap();
    }

    @Override
    public int jumlahTagihanBelumLunas() throws SQLException {
        // AKTIFKAN: return controller.jumlahTagihanBelumLunas();
        throw belumSiap();
    }

    @Override
    public BigDecimal totalTunggakan() throws SQLException {
        // AKTIFKAN: return controller.totalTunggakan();
        throw belumSiap();
    }

    @Override
    public BigDecimal pendapatanBulanIni() throws SQLException {
        // AKTIFKAN: return controller.pendapatanBulanIni();
        throw belumSiap();
    }

    @Override
    public int jumlahKeluhanTerbuka() throws SQLException {
        // AKTIFKAN: return controller.jumlahKeluhanTerbuka();
        throw belumSiap();
    }

    @Override
    public Map<YearMonth, BigDecimal> pendapatanPerBulan(int jumlahBulan) throws SQLException {
        // AKTIFKAN: return controller.pendapatanPerBulan(jumlahBulan);
        throw belumSiap();
    }

    @Override
    public Map<String, Integer> jumlahKeluhanPerStatus() throws SQLException {
        // AKTIFKAN: return controller.jumlahKeluhanPerStatus();
        throw belumSiap();
    }

    @Override
    public Map<String, Integer> jumlahTagihanPerStatus(YearMonth periode) throws SQLException {
        // AKTIFKAN: return controller.jumlahTagihanPerStatus(periode);
        throw belumSiap();
    }

    @Override
    public double persenTagihanLunas(YearMonth periode) throws SQLException {
        // AKTIFKAN: return controller.persenTagihanLunas(periode);
        throw belumSiap();
    }

    @Override
    public List<Aktivitas> aktivitasTerbaru(int batas) throws SQLException {
        // AKTIFKAN: return controller.aktivitasTerbaru(batas);
        throw belumSiap();
    }
}
