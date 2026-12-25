package kos.dao.impl;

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

import kos.dao.TagihanDao;
import kos.model.DetailTagihan;
import kos.model.Sewa;
import kos.model.Tagihan;
import kos.util.Koneksi;

/**
 * Implementasi JDBC untuk tabel tagihan. Semua query memakai PreparedStatement.
 * Operasi yang mengubah lebih dari satu tabel memakai transaksi
 * (setAutoCommit(false) -> commit(), atau rollback() jika gagal).
 */
public class TagihanDaoImpl implements TagihanDao {

    /** JOIN supaya nama penghuni, nomor kamar, dan total dibayar ikut terbaca. */
    private static final String SELECT_DASAR =
            "SELECT t.id_tagihan, t.no_tagihan, t.id_sewa, t.periode, t.tanggal_terbit, "
            + "t.jatuh_tempo, t.total, t.status, p.nama AS nama_penghuni, k.nomor_kamar, "
            + "COALESCE((SELECT SUM(b.jumlah_bayar) FROM pembayaran b "
            + "          WHERE b.id_tagihan = t.id_tagihan), 0) AS total_dibayar "
            + "FROM tagihan t "
            + "JOIN sewa s     ON s.id_sewa     = t.id_sewa "
            + "JOIN penghuni p ON p.id_penghuni = s.id_penghuni "
            + "JOIN kamar k    ON k.id_kamar    = s.id_kamar ";

    private static final String SQL_FIND_ALL = SELECT_DASAR + "ORDER BY t.periode DESC, t.no_tagihan";
    private static final String SQL_FIND_BY_ID = SELECT_DASAR + "WHERE t.id_tagihan = ?";
    private static final String SQL_CARI = SELECT_DASAR
            + "WHERE (? = 0 OR YEAR(t.periode) = ?) AND (? = 0 OR MONTH(t.periode) = ?) "
            + "AND (? IS NULL OR t.status = ?) "
            + "ORDER BY t.periode DESC, t.no_tagihan";
    private static final String SQL_BELUM_LUNAS = SELECT_DASAR
            + "WHERE t.status <> 'lunas' ORDER BY t.jatuh_tempo, t.no_tagihan";
    private static final String SQL_ADA_TAGIHAN =
            "SELECT COUNT(*) FROM tagihan WHERE id_sewa = ? AND periode = ?";
    private static final String SQL_FIND_SEWA =
            "SELECT id_sewa, tanggal_mulai, harga_sewa, status FROM sewa WHERE id_sewa = ?";
    private static final String SQL_NOMOR_KAMAR =
            "SELECT k.nomor_kamar FROM sewa s JOIN kamar k ON k.id_kamar = s.id_kamar WHERE s.id_sewa = ?";
    private static final String SQL_SEWA_TANPA_TAGIHAN =
            "SELECT s.id_sewa FROM sewa s WHERE s.status = 'aktif' "
            + "AND NOT EXISTS (SELECT 1 FROM tagihan t WHERE t.id_sewa = s.id_sewa AND t.periode = ?) "
            + "ORDER BY s.id_sewa";
    /** Nomor terakhir pada bulan itu; FOR UPDATE supaya dua petugas tidak mendapat nomor sama. */
    private static final String SQL_NOMOR_TERAKHIR =
            "SELECT no_tagihan FROM tagihan WHERE no_tagihan LIKE ? "
            + "ORDER BY no_tagihan DESC LIMIT 1 FOR UPDATE";
    private static final String SQL_INSERT =
            "INSERT INTO tagihan (no_tagihan, id_sewa, periode, tanggal_terbit, jatuh_tempo, total, status) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_INSERT_DETAIL =
            "INSERT INTO detail_tagihan (id_tagihan, jenis, keterangan, jumlah) VALUES (?, ?, ?, ?)";
    private static final String SQL_HITUNG_ULANG_TOTAL =
            "UPDATE tagihan SET total = (SELECT COALESCE(SUM(jumlah), 0) FROM detail_tagihan "
            + "WHERE id_tagihan = ?) WHERE id_tagihan = ?";
    private static final String SQL_BACA_TOTAL = "SELECT total FROM tagihan WHERE id_tagihan = ?";
    private static final String SQL_UPDATE =
            "UPDATE tagihan SET jatuh_tempo = ?, total = ?, status = ? WHERE id_tagihan = ?";

    /** Kandidat denda; FOR UPDATE mengunci barisnya supaya klik dua kali tidak membuat denda dobel. */
    private static final String SQL_KANDIDAT_DENDA =
            "SELECT t.id_tagihan, t.jatuh_tempo FROM tagihan t "
            + "WHERE t.jatuh_tempo < ? AND t.status <> 'lunas' "
            + "AND NOT EXISTS (SELECT 1 FROM detail_tagihan d WHERE d.id_tagihan = t.id_tagihan "
            + "                AND d.jenis = 'denda') "
            + "ORDER BY t.id_tagihan FOR UPDATE";
    private static final String SQL_SUDAH_ADA_DENDA =
            "SELECT COUNT(*) FROM detail_tagihan WHERE id_tagihan = ? AND jenis = 'denda'";
    private static final String SQL_TOTAL_DIBAYAR =
            "SELECT COALESCE(SUM(jumlah_bayar), 0) FROM pembayaran WHERE id_tagihan = ?";
    private static final String SQL_UPDATE_STATUS = "UPDATE tagihan SET status = ? WHERE id_tagihan = ?";

    private static final DateTimeFormatter FORMAT_BULAN = DateTimeFormatter.ofPattern("yyyyMM");

    @Override
    public List<Tagihan> findAll() throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            return mapSemua(rs);
        }
    }

    @Override
    public Optional<Tagihan> findById(Integer id) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Tagihan> cari(int tahun, int bulan, String status) throws SQLException {
        String filterStatus = (status == null || status.isBlank()) ? null : status;
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_CARI)) {
            ps.setInt(1, tahun);
            ps.setInt(2, tahun);
            ps.setInt(3, bulan);
            ps.setInt(4, bulan);
            ps.setString(5, filterStatus);
            ps.setString(6, filterStatus);
            try (ResultSet rs = ps.executeQuery()) {
                return mapSemua(rs);
            }
        }
    }

    @Override
    public Optional<String> findNomorKamar(int idSewa) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_NOMOR_KAMAR)) {
            ps.setInt(1, idSewa);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Tagihan> findBelumLunas() throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_BELUM_LUNAS);
             ResultSet rs = ps.executeQuery()) {
            return mapSemua(rs);
        }
    }

    @Override
    public boolean adaTagihan(int idSewa, LocalDate periode) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_ADA_TAGIHAN)) {
            ps.setInt(1, idSewa);
            ps.setDate(2, Date.valueOf(periode));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    @Override
    public Optional<Sewa> findSewa(int idSewa) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_SEWA)) {
            ps.setInt(1, idSewa);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Sewa s = new Sewa();
                s.setIdSewa(rs.getInt("id_sewa"));
                s.setTanggalMulai(rs.getDate("tanggal_mulai").toLocalDate());
                s.setHargaSewa(rs.getBigDecimal("harga_sewa"));
                s.setStatus(rs.getString("status"));
                return Optional.of(s);
            }
        }
    }

    @Override
    public List<Integer> findIdSewaAktifTanpaTagihan(LocalDate periode) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_SEWA_TANPA_TAGIHAN)) {
            ps.setDate(1, Date.valueOf(periode));
            try (ResultSet rs = ps.executeQuery()) {
                List<Integer> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(rs.getInt(1));
                }
                return hasil;
            }
        }
    }

    @Override
    public Tagihan insertDenganDetail(Tagihan t, List<DetailTagihan> daftarDetail) throws SQLException {
        try (Connection conn = Koneksi.getConnection()) {
            conn.setAutoCommit(false);
            try {
                t.setNoTagihan(buatNomor(conn, t.getPeriode()));
                insertHeader(conn, t);
                for (DetailTagihan d : daftarDetail) {
                    d.setIdTagihan(t.getIdTagihan());
                    insertDetail(conn, d);
                }
                t.setTotal(hitungUlangTotal(conn, t.getIdTagihan()));
                conn.commit();
                return t;
            } catch (SQLException | RuntimeException e) {
                rollback(conn, e);
                throw e;
            }
        }
    }

    /** Dari Dao generik: hanya header (tanpa detail). Untuk tagihan baru pakai insertDenganDetail. */
    @Override
    public Tagihan insert(Tagihan t) throws SQLException {
        return insertDenganDetail(t, List.of());
    }

    @Override
    public boolean update(Tagihan t) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {
            ps.setDate(1, Date.valueOf(t.getJatuhTempo()));
            ps.setBigDecimal(2, t.getTotal());
            ps.setString(3, t.getStatus());
            ps.setInt(4, t.getIdTagihan());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public int tambahDendaJatuhTempo(LocalDate tanggalAcuan, java.math.BigDecimal nominalDenda)
            throws SQLException {
        try (Connection conn = Koneksi.getConnection()) {
            conn.setAutoCommit(false);
            try {
                List<Integer> kandidat = new ArrayList<>();
                List<LocalDate> tempo = new ArrayList<>();
                try (PreparedStatement ps = conn.prepareStatement(SQL_KANDIDAT_DENDA)) {
                    ps.setDate(1, Date.valueOf(tanggalAcuan));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            kandidat.add(rs.getInt("id_tagihan"));
                            tempo.add(rs.getDate("jatuh_tempo").toLocalDate());
                        }
                    }
                }
                int jumlah = 0;
                for (int i = 0; i < kandidat.size(); i++) {
                    int idTagihan = kandidat.get(i);
                    // Periksa ulang setelah baris terkunci (pengaman klik dua kali).
                    if (sudahAdaDenda(conn, idTagihan)) {
                        continue;
                    }
                    DetailTagihan denda = new DetailTagihan("denda",
                            "Denda keterlambatan (jatuh tempo " + tempo.get(i) + ")", nominalDenda);
                    denda.setIdTagihan(idTagihan);
                    insertDetail(conn, denda);
                    perbaruiTotalDanStatus(conn, idTagihan);
                    jumlah++;
                }
                conn.commit();
                return jumlah;
            } catch (SQLException | RuntimeException e) {
                rollback(conn, e);
                throw e;
            }
        }
    }

    // ---------------------------------------------------------------
    // Helper yang memakai Connection milik transaksi pemanggil.
    // ---------------------------------------------------------------

    /** TGH-YYYYMM-0001; nomor urut mulai lagi dari 0001 setiap bulan. */
    private String buatNomor(Connection conn, LocalDate periode) throws SQLException {
        String awalan = "TGH-" + periode.format(FORMAT_BULAN) + "-";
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

    private void insertHeader(Connection conn, Tagihan t) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getNoTagihan());
            ps.setInt(2, t.getIdSewa());
            ps.setDate(3, Date.valueOf(t.getPeriode()));
            ps.setDate(4, Date.valueOf(t.getTanggalTerbit()));
            ps.setDate(5, Date.valueOf(t.getJatuhTempo()));
            ps.setBigDecimal(6, java.math.BigDecimal.ZERO);
            ps.setString(7, Tagihan.STATUS_BELUM_LUNAS);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("ID tagihan baru tidak tersedia.");
                }
                t.setIdTagihan(keys.getInt(1));
            }
        }
    }

    /** Dipakai juga oleh proses denda (Y-04). */
    private void insertDetail(Connection conn, DetailTagihan d) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_DETAIL)) {
            ps.setInt(1, d.getIdTagihan());
            ps.setString(2, d.getJenis());
            ps.setString(3, d.getKeterangan());
            ps.setBigDecimal(4, d.getJumlah());
            ps.executeUpdate();
        }
    }

    /** total = SUM(detail_tagihan.jumlah); mengembalikan total baru. */
    private java.math.BigDecimal hitungUlangTotal(Connection conn, int idTagihan) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_HITUNG_ULANG_TOTAL)) {
            ps.setInt(1, idTagihan);
            ps.setInt(2, idTagihan);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement(SQL_BACA_TOTAL)) {
            ps.setInt(1, idTagihan);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    private boolean sudahAdaDenda(Connection conn, int idTagihan) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_SUDAH_ADA_DENDA)) {
            ps.setInt(1, idTagihan);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** Hitung ulang total, lalu status dari Tagihan.tentukanStatus(totalDibayar). */
    private void perbaruiTotalDanStatus(Connection conn, int idTagihan) throws SQLException {
        Tagihan t = new Tagihan();
        t.setTotal(hitungUlangTotal(conn, idTagihan));
        java.math.BigDecimal dibayar;
        try (PreparedStatement ps = conn.prepareStatement(SQL_TOTAL_DIBAYAR)) {
            ps.setInt(1, idTagihan);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                dibayar = rs.getBigDecimal(1);
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_STATUS)) {
            ps.setString(1, t.tentukanStatus(dibayar));
            ps.setInt(2, idTagihan);
            ps.executeUpdate();
        }
    }

    private static void rollback(Connection conn, Exception penyebab) {
        try {
            conn.rollback();
        } catch (SQLException gagalRollback) {
            penyebab.addSuppressed(gagalRollback);
        }
    }

    private List<Tagihan> mapSemua(ResultSet rs) throws SQLException {
        List<Tagihan> hasil = new ArrayList<>();
        while (rs.next()) {
            hasil.add(mapRow(rs));
        }
        return hasil;
    }

    private Tagihan mapRow(ResultSet rs) throws SQLException {
        Tagihan t = new Tagihan();
        t.setIdTagihan(rs.getInt("id_tagihan"));
        t.setNoTagihan(rs.getString("no_tagihan"));
        t.setIdSewa(rs.getInt("id_sewa"));
        t.setPeriode(rs.getDate("periode").toLocalDate());
        t.setTanggalTerbit(rs.getDate("tanggal_terbit").toLocalDate());
        t.setJatuhTempo(rs.getDate("jatuh_tempo").toLocalDate());
        t.setTotal(rs.getBigDecimal("total"));
        t.setStatus(rs.getString("status"));
        t.setNamaPenghuni(rs.getString("nama_penghuni"));
        t.setNomorKamar(rs.getString("nomor_kamar"));
        t.setTotalDibayar(rs.getBigDecimal("total_dibayar"));
        return t;
    }
}