package kos.view.grafik;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import kos.controller.DashboardController;
import kos.model.Aktivitas;

/**
 * Sumber data Dashboard: semua method hanya meneruskan ke
 * {@link DashboardController}. Tidak ada SQL di sini.
 */
public class SumberDataController implements SumberDataDashboard {

    private final DashboardController controller = new DashboardController();

    @Override
    public Map<String, Integer> jumlahKamarPerStatus() throws SQLException {
        return controller.jumlahKamarPerStatus();
    }

    @Override
    public int jumlahPenghuniAktif() throws SQLException {
        return controller.jumlahPenghuniAktif();
    }

    @Override
    public int jumlahTagihanBelumLunas() throws SQLException {
        return controller.jumlahTagihanBelumLunas();
    }

    @Override
    public BigDecimal totalTunggakan() throws SQLException {
        return controller.totalTunggakan();
    }

    @Override
    public BigDecimal pendapatanBulanIni() throws SQLException {
        return controller.pendapatanBulanIni();
    }

    @Override
    public int jumlahKeluhanTerbuka() throws SQLException {
        return controller.jumlahKeluhanTerbuka();
    }

    @Override
    public Map<YearMonth, BigDecimal> pendapatanPerBulan(int jumlahBulan) throws SQLException {
        return controller.pendapatanPerBulan(jumlahBulan);
    }

    @Override
    public Map<String, Integer> jumlahKeluhanPerStatus() throws SQLException {
        return controller.jumlahKeluhanPerStatus();
    }

    @Override
    public Map<String, Integer> jumlahTagihanPerStatus(YearMonth periode) throws SQLException {
        return controller.jumlahTagihanPerStatus(periode);
    }

    @Override
    public double persenTagihanLunas(YearMonth periode) throws SQLException {
        return controller.persenTagihanLunas(periode);
    }

    @Override
    public List<Aktivitas> aktivitasTerbaru(int batas) throws SQLException {
        return controller.aktivitasTerbaru(batas);
    }
}
