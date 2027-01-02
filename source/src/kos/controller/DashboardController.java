package kos.controller;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import kos.dao.DashboardDao;
import kos.dao.impl.DashboardDaoImpl;
import kos.model.Aktivitas;

public class DashboardController {

    private final DashboardDao dao;

    public DashboardController() {
        this(new DashboardDaoImpl());
    }

    public DashboardController(DashboardDao dao) {
        this.dao = dao;
    }

    public Map<String, Integer> jumlahKamarPerStatus() throws SQLException {
        return lengkapi(dao.jumlahKamarPerStatus(), "kosong", "terisi", "perbaikan");
    }

    public int jumlahPenghuniAktif() throws SQLException {
        return dao.jumlahSewaAktif();
    }

    public int jumlahTagihanBelumLunas() throws SQLException {
        return dao.jumlahTagihanBelumLunas();
    }

    public BigDecimal totalTunggakan() throws SQLException {
        return dao.totalTunggakan();
    }

    public BigDecimal pendapatanBulanIni() throws SQLException {
        return pendapatanPerBulan(1).get(YearMonth.now());
    }

    public int jumlahKeluhanTerbuka() throws SQLException {
        Map<String, Integer> per = jumlahKeluhanPerStatus();
        return per.get("baru") + per.get("diproses");
    }

    public Map<YearMonth, BigDecimal> pendapatanPerBulan(int jumlahBulan) throws SQLException {
        Map<YearMonth, BigDecimal> hasil = new LinkedHashMap<>();
        if (jumlahBulan < 1) {
            return hasil;
        }
        YearMonth sekarang = YearMonth.now();
        YearMonth awal = sekarang.minusMonths(jumlahBulan - 1L);
        Map<YearMonth, BigDecimal> data = dao.pendapatan(awal.atDay(1), sekarang.plusMonths(1).atDay(1));
        for (YearMonth bulan = awal; !bulan.isAfter(sekarang); bulan = bulan.plusMonths(1)) {
            hasil.put(bulan, data.getOrDefault(bulan, BigDecimal.ZERO));
        }
        return hasil;
    }

    public Map<String, Integer> jumlahKeluhanPerStatus() throws SQLException {
        return lengkapi(dao.jumlahKeluhanPerStatus(), "baru", "diproses", "selesai");
    }

    public Map<String, Integer> jumlahTagihanPerStatus(YearMonth periode) throws SQLException {
        return lengkapi(dao.jumlahTagihanPerStatus(periode.atDay(1)), "lunas", "cicil", "belum_lunas");
    }

    public double persenTagihanLunas(YearMonth periode) throws SQLException {
        Map<String, Integer> per = jumlahTagihanPerStatus(periode);
        int semua = per.values().stream().mapToInt(Integer::intValue).sum();
        return semua == 0 ? 0 : per.get("lunas") * 100.0 / semua;
    }

    public List<Aktivitas> aktivitasTerbaru(int batas) throws SQLException {
        return dao.aktivitasTerbaru(Math.max(batas, 0));
    }

    /** Mengisi 0 untuk status yang tidak ada, dengan urutan kunci tetap. */
    private static Map<String, Integer> lengkapi(Map<String, Integer> data, String... kunci) {
        Map<String, Integer> hasil = new LinkedHashMap<>();
        for (String k : kunci) {
            hasil.put(k, data.getOrDefault(k, 0));
        }
        return hasil;
    }
}
