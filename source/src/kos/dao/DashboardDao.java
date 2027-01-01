package kos.dao;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import kos.model.Aktivitas;

/** Query baca-saja untuk Dashboard. */
public interface DashboardDao {

    Map<String, Integer> jumlahKamarPerStatus() throws SQLException;

    int jumlahSewaAktif() throws SQLException;

    int jumlahTagihanBelumLunas() throws SQLException;

    BigDecimal totalTunggakan() throws SQLException;

    /** Total pembayaran dengan dari <= tanggal_bayar < sebelum, dikelompokkan per bulan. */
    Map<YearMonth, BigDecimal> pendapatan(LocalDate dari, LocalDate sebelum) throws SQLException;

    Map<String, Integer> jumlahKeluhanPerStatus() throws SQLException;

    Map<String, Integer> jumlahTagihanPerStatus(LocalDate periode) throws SQLException;

    List<Aktivitas> aktivitasTerbaru(int batas) throws SQLException;
}
