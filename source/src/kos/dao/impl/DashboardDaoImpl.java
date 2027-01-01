package kos.dao.impl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import kos.dao.DashboardDao;
import kos.model.Aktivitas;
import kos.util.Koneksi;

public class DashboardDaoImpl implements DashboardDao {

    private static final String SQL_TUNGGAKAN =
            "SELECT COALESCE(SUM(t.total - COALESCE(b.dibayar, 0)), 0) FROM tagihan t "
            + "LEFT JOIN (SELECT id_tagihan, SUM(jumlah_bayar) AS dibayar FROM pembayaran "
            + "GROUP BY id_tagihan) b ON b.id_tagihan = t.id_tagihan "
            + "WHERE t.status <> 'lunas'";

    private static final String SQL_AKTIVITAS =
            "SELECT * FROM ("
            + " SELECT 'pembayaran' AS jenis, b.tanggal_bayar AS tanggal, b.keterangan AS keterangan,"
            + " b.jumlah_bayar AS jumlah, p.nama, k.nomor_kamar"
            + " FROM pembayaran b"
            + " JOIN tagihan t ON t.id_tagihan = b.id_tagihan"
            + " JOIN sewa s ON s.id_sewa = t.id_sewa"
            + " JOIN penghuni p ON p.id_penghuni = s.id_penghuni"
            + " JOIN kamar k ON k.id_kamar = s.id_kamar"
            + " UNION ALL"
            + " SELECT 'keluhan', kl.tanggal_lapor, kl.deskripsi, NULL, p.nama, k.nomor_kamar"
            + " FROM keluhan kl"
            + " JOIN sewa s ON s.id_sewa = kl.id_sewa"
            + " JOIN penghuni p ON p.id_penghuni = s.id_penghuni"
            + " JOIN kamar k ON k.id_kamar = s.id_kamar"
            + ") x ORDER BY tanggal DESC LIMIT ?";

    @Override
    public Map<String, Integer> jumlahKamarPerStatus() throws SQLException {
        return hitung("SELECT status, COUNT(*) FROM kamar GROUP BY status");
    }

    @Override
    public int jumlahSewaAktif() throws SQLException {
        return angka("SELECT COUNT(*) FROM sewa WHERE status = 'aktif'").intValue();
    }

    @Override
    public int jumlahTagihanBelumLunas() throws SQLException {
        return angka("SELECT COUNT(*) FROM tagihan WHERE status <> 'lunas'").intValue();
    }

    @Override
    public BigDecimal totalTunggakan() throws SQLException {
        return angka(SQL_TUNGGAKAN);
    }

    @Override
    public Map<YearMonth, BigDecimal> pendapatan(LocalDate dari, LocalDate sebelum) throws SQLException {
        String sql = "SELECT YEAR(tanggal_bayar), MONTH(tanggal_bayar), SUM(jumlah_bayar) FROM pembayaran "
                + "WHERE tanggal_bayar >= ? AND tanggal_bayar < ? "
                + "GROUP BY YEAR(tanggal_bayar), MONTH(tanggal_bayar)";
        Map<YearMonth, BigDecimal> hasil = new LinkedHashMap<>();
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(dari));
            ps.setDate(2, Date.valueOf(sebelum));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.put(YearMonth.of(rs.getInt(1), rs.getInt(2)), rs.getBigDecimal(3));
                }
            }
        }
        return hasil;
    }

    @Override
    public Map<String, Integer> jumlahKeluhanPerStatus() throws SQLException {
        return hitung("SELECT status, COUNT(*) FROM keluhan GROUP BY status");
    }

    @Override
    public Map<String, Integer> jumlahTagihanPerStatus(LocalDate periode) throws SQLException {
        return hitung("SELECT status, COUNT(*) FROM tagihan WHERE periode = ? GROUP BY status",
                Date.valueOf(periode));
    }

    @Override
    public List<Aktivitas> aktivitasTerbaru(int batas) throws SQLException {
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = c.prepareStatement(SQL_AKTIVITAS)) {
            ps.setInt(1, batas);
            try (ResultSet rs = ps.executeQuery()) {
                List<Aktivitas> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(new Aktivitas(rs.getDate("tanggal").toLocalDate(), rs.getString("jenis"),
                            rs.getString("keterangan"), rs.getBigDecimal("jumlah"),
                            rs.getString("nama"), rs.getString("nomor_kamar")));
                }
                return hasil;
            }
        }
    }

    private BigDecimal angka(String sql) throws SQLException {
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getBigDecimal(1);
        }
    }

    private Map<String, Integer> hitung(String sql, Object... args) throws SQLException {
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                Map<String, Integer> hasil = new LinkedHashMap<>();
                while (rs.next()) {
                    hasil.put(rs.getString(1), rs.getInt(2));
                }
                return hasil;
            }
        }
    }
}
