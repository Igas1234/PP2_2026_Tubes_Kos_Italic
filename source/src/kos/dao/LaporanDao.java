package kos.dao;
 
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
 
import kos.report.BarisPendapatan;
import kos.report.BarisTunggakan;
 
/**
 * Query laporan (hanya membaca). Tidak memakai Dao&lt;T,ID&gt; karena laporan
 * bukan satu tabel dan tidak punya insert/update.
 */
public interface LaporanDao {
 
    /** Tagihan yang belum lunas pada periode (tanggal 1 bulan), diurutkan sisa terbesar. */
    List<BarisTunggakan> laporanTunggakan(LocalDate periode) throws SQLException;
 
    /** Uang yang diterima per tipe kamar berdasarkan tanggal_bayar di antara dari dan sampai (inklusif). */
    List<BarisPendapatan> laporanPendapatan(LocalDate dari, LocalDate sampai) throws SQLException;
}