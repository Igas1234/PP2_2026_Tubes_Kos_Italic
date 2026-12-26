package kos.dao.impl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import kos.dao.PembayaranDao;
import kos.model.Pembayaran;
import kos.model.Tagihan;
import kos.util.Koneksi;

/** Implementasi JDBC untuk tabel pembayaran. Semua query memakai PreparedStatement. */
public class PembayaranDaoImpl implements PembayaranDao {

    /** JOIN supaya nomor tagihan dan nama petugas ikut terbaca. */
    private static final String SELECT_DASAR =
            "SELECT b.id_pembayaran, b.no_pembayaran, b.id_tagihan, b.id_pengguna, b.tanggal_bayar, "
            + "b.jumlah_bayar, b.metode, b.keterangan, t.no_tagihan, u.nama_lengkap AS nama_petugas "
            + "FROM pembayaran b "
            + "JOIN tagihan t  ON t.id_tagihan  = b.id_tagihan "
            + "JOIN pengguna u ON u.id_pengguna = b.id_pengguna ";

    private static final String SQL_FIND_ALL = SELECT_DASAR + "ORDER BY b.tanggal_bayar DESC, b.no_pembayaran DESC";
    private static final String SQL_FIND_BY_ID = SELECT_DASAR + "WHERE b.id_pembayaran = ?";
    private static final String SQL_CARI = SELECT_DASAR
            + "WHERE (? IS NULL OR b.tanggal_bayar >= ?) AND (? IS NULL OR b.tanggal_bayar <= ?) "
            + "ORDER BY b.tanggal_bayar, b.no_pembayaran";
    private static final String SQL_BY_TAGIHAN = SELECT_DASAR
            + "WHERE b.id_tagihan = ? ORDER BY b.tanggal_bayar, b.no_pembayaran";
    private static final String SQL_TOTAL_DIBAYAR =
            "SELECT COALESCE(SUM(jumlah_bayar), 0) FROM pembayaran WHERE id_tagihan = ?";
    private static final String SQL_KUNCI_TAGIHAN =
            "SELECT total, status FROM tagihan WHERE id_tagihan = ? FOR UPDATE";
    private static final String SQL_NOMOR_TERAKHIR =
            "SELECT no_pembayaran FROM pembayaran WHERE no_pembayaran LIKE ? "
            + "ORDER BY no_pembayaran DESC LIMIT 1 FOR UPDATE";
    private static final String SQL_INSERT =
            "INSERT INTO pembayaran (no_pembayaran, id_tagihan, id_pengguna, tanggal_bayar, "
            + "jumlah_bayar, metode, keterangan) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_UPDATE_STATUS = "UPDATE tagihan SET status = ? WHERE id_tagihan = ?";

    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    public List<Pembayaran> findAll() throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            return mapSemua(rs);
        }
    }

    @Override
    public Optional<Pembayaran> findById(Integer id) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Pembayaran> cari(LocalDate dari, LocalDate sampai) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_CARI)) {
            Date tglDari = (dari == null) ? null : Date.valueOf(dari);
            Date tglSampai = (sampai == null) ? null : Date.valueOf(sampai);
            ps.setDate(1, tglDari);
            ps.setDate(2, tglDari);
            ps.setDate(3, tglSampai);
            ps.setDate(4, tglSampai);
            try (ResultSet rs = ps.executeQuery()) {
                return mapSemua(rs);
            }
        }
    }

    @Override
    public List<Pembayaran> findByTagihan(int idTagihan) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_BY_TAGIHAN)) {
            ps.setInt(1, idTagihan);
            try (ResultSet rs = ps.executeQuery()) {
                return mapSemua(rs);
            }
        }
    }

    @Override
    public BigDecimal totalDibayar(int idTagihan) throws SQLException {
        try (Connection conn = Koneksi.getConnection()) {
            return totalDibayar(conn, idTagihan);
        }
    }

    @Override
    public Pembayaran insertDanPerbaruiStatus(Pembayaran p) throws SQLException {
        try (Connection conn = Koneksi.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // 1. Kunci baris tagihan: pembayaran lain untuk tagihan yang sama harus menunggu.
                Tagihan t = new Tagihan();
                try (PreparedStatement ps = conn.prepareStatement(SQL_KUNCI_TAGIHAN)) {
                    ps.setInt(1, p.getIdTagihan());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Tagihan tidak ditemukan.");
                        }
                        t.setTotal(rs.getBigDecimal("total"));
                        t.setStatus(rs.getString("status"));
                    }
                }
                if (Tagihan.STATUS_LUNAS.equals(t.getStatus())) {
                    throw new IllegalStateException("Tagihan sudah lunas.");
                }
                // 2. Periksa ulang sisa setelah terkunci.
                BigDecimal sisa = t.getTotal().subtract(totalDibayar(conn, p.getIdTagihan()));
                if (p.getJumlahBayar().compareTo(sisa) > 0) {
                    throw new IllegalStateException("Jumlah bayar melebihi sisa tagihan (" + sisa + ").");
                }
                // 3. Nomor + insert.
                p.setNoPembayaran(buatNomor(conn, p.getTanggalBayar()));
                try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, p.getNoPembayaran());
                    ps.setInt(2, p.getIdTagihan());
                    ps.setInt(3, p.getIdPengguna());
                    ps.setDate(4, Date.valueOf(p.getTanggalBayar()));
                    ps.setBigDecimal(5, p.getJumlahBayar());
                    ps.setString(6, p.getMetode());
                    ps.setString(7, p.getKeterangan());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("ID pembayaran baru tidak tersedia.");
                        }
                        p.setIdPembayaran(keys.getInt(1));
                    }
                }
                // 4. Status tagihan dari total pembayaran terbaru.
                try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_STATUS)) {
                    ps.setString(1, t.tentukanStatus(totalDibayar(conn, p.getIdTagihan())));
                    ps.setInt(2, p.getIdTagihan());
                    ps.executeUpdate();
                }
                conn.commit();
                return p;
            } catch (SQLException | RuntimeException e) {
                rollback(conn, e);
                throw e;
            }
        }
    }

    /** Dari Dao generik: pembayaran baru selalu lewat insertDanPerbaruiStatus. */
    @Override
    public Pembayaran insert(Pembayaran p) throws SQLException {
        return insertDanPerbaruiStatus(p);
    }

    /** Pembayaran tidak boleh diubah (aturan bisnis). */
    @Override
    public boolean update(Pembayaran p) {
        throw new UnsupportedOperationException("Pembayaran tidak bisa diubah.");
    }

    private BigDecimal totalDibayar(Connection conn, int idTagihan) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_TOTAL_DIBAYAR)) {
            ps.setInt(1, idTagihan);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    /** BYR-YYYYMMDD-0001; nomor urut mulai lagi dari 0001 setiap hari. */
    private String buatNomor(Connection conn, LocalDate tanggal) throws SQLException {
        String awalan = "BYR-" + tanggal.format(FORMAT_TANGGAL) + "-";
        int urut = 1;
        try (PreparedStatement ps = conn.prepareStatement(SQL_NOMOR_TERAKHIR)) {
            ps.setString(1, awalan + "%");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    urut = Integer.parseInt(rs.getString(1).substring(awalan.length())) + 1;
                }
            }
        }
        return awalan + String.format("%04d", urut);
    }

    private static void rollback(Connection conn, Exception penyebab) {
        try {
            conn.rollback();
        } catch (SQLException gagalRollback) {
            penyebab.addSuppressed(gagalRollback);
        }
    }

    private List<Pembayaran> mapSemua(ResultSet rs) throws SQLException {
        List<Pembayaran> hasil = new ArrayList<>();
        while (rs.next()) {
            hasil.add(mapRow(rs));
        }
        return hasil;
    }

    private Pembayaran mapRow(ResultSet rs) throws SQLException {
        Pembayaran p = new Pembayaran();
        p.setIdPembayaran(rs.getInt("id_pembayaran"));
        p.setNoPembayaran(rs.getString("no_pembayaran"));
        p.setIdTagihan(rs.getInt("id_tagihan"));
        p.setIdPengguna(rs.getInt("id_pengguna"));
        p.setTanggalBayar(rs.getDate("tanggal_bayar").toLocalDate());
        p.setJumlahBayar(rs.getBigDecimal("jumlah_bayar"));
        p.setMetode(rs.getString("metode"));
        p.setKeterangan(rs.getString("keterangan"));
        p.setNoTagihan(rs.getString("no_tagihan"));
        p.setNamaPetugas(rs.getString("nama_petugas"));
        return p;
    }
}