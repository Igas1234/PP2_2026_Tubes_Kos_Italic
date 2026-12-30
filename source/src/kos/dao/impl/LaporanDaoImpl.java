package kos.dao.impl;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import kos.dao.LaporanDao;
import kos.report.BarisPendapatan;
import kos.report.BarisTunggakan;
import kos.util.Koneksi;

/** Implementasi JDBC laporan. Query diambil dari PENJELASAN_DB.md bagian 5. */
public class LaporanDaoImpl implements LaporanDao {

    /** LEFT JOIN pembayaran supaya tagihan yang belum dibayar sama sekali tetap muncul. */
    private static final String SQL_TUNGGAKAN =
            "SELECT t.no_tagihan, p.nama, k.nomor_kamar, t.jatuh_tempo, t.total, "
            + "COALESCE(SUM(b.jumlah_bayar), 0) AS dibayar, "
            + "t.total - COALESCE(SUM(b.jumlah_bayar), 0) AS sisa, t.status "
            + "FROM tagihan t "
            + "JOIN sewa s ON s.id_sewa = t.id_sewa "
            + "JOIN penghuni p ON p.id_penghuni = s.id_penghuni "
            + "JOIN kamar k ON k.id_kamar = s.id_kamar "
            + "LEFT JOIN pembayaran b ON b.id_tagihan = t.id_tagihan "
            + "WHERE t.periode = ? AND t.status <> 'lunas' "
            + "GROUP BY t.id_tagihan, t.no_tagihan, p.nama, k.nomor_kamar, t.jatuh_tempo, t.total, t.status "
            + "ORDER BY sisa DESC";

    /** LEFT JOIN dari tipe_kamar supaya tipe tanpa pendapatan tetap tampil dengan nilai 0. */
    private static final String SQL_PENDAPATAN =
            "SELECT tk.nama_tipe, COUNT(x.id_pembayaran) AS jumlah_transaksi, "
            + "COALESCE(SUM(x.jumlah_bayar), 0) AS pendapatan "
            + "FROM tipe_kamar tk "
            + "LEFT JOIN ("
            + "  SELECT k.id_tipe, b.id_pembayaran, b.jumlah_bayar "
            + "  FROM pembayaran b "
            + "  JOIN tagihan t ON t.id_tagihan = b.id_tagihan "
            + "  JOIN sewa s ON s.id_sewa = t.id_sewa "
            + "  JOIN kamar k ON k.id_kamar = s.id_kamar "
            + "  WHERE b.tanggal_bayar BETWEEN ? AND ?"
            + ") x ON x.id_tipe = tk.id_tipe "
            + "GROUP BY tk.id_tipe, tk.nama_tipe "
            + "ORDER BY pendapatan DESC, tk.nama_tipe";

    @Override
    public List<BarisTunggakan> laporanTunggakan(LocalDate periode) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_TUNGGAKAN)) {
            ps.setDate(1, Date.valueOf(periode));
            try (ResultSet rs = ps.executeQuery()) {
                List<BarisTunggakan> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(new BarisTunggakan(
                            rs.getString("no_tagihan"),
                            rs.getString("nama"),
                            rs.getString("nomor_kamar"),
                            rs.getDate("jatuh_tempo").toLocalDate(),
                            rs.getBigDecimal("total"),
                            rs.getBigDecimal("dibayar"),
                            rs.getBigDecimal("sisa"),
                            rs.getString("status")));
                }
                return hasil;
            }
        }
    }

    @Override
    public List<BarisPendapatan> laporanPendapatan(LocalDate dari, LocalDate sampai) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_PENDAPATAN)) {
            ps.setDate(1, Date.valueOf(dari));
            ps.setDate(2, Date.valueOf(sampai));
            try (ResultSet rs = ps.executeQuery()) {
                List<BarisPendapatan> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(new BarisPendapatan(
                            rs.getString("nama_tipe"),
                            rs.getInt("jumlah_transaksi"),
                            rs.getBigDecimal("pendapatan")));
                }
                return hasil;
            }
        }
    }
}