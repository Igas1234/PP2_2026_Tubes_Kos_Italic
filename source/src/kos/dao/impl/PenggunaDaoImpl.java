package kos.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import kos.dao.PenggunaDao;
import kos.model.Pengguna;
import kos.util.Koneksi;

/** Implementasi JDBC untuk tabel pengguna. Semua query memakai PreparedStatement. */
public class PenggunaDaoImpl implements PenggunaDao {

    private static final String KOLOM =
            "id_pengguna, username, password_hash, nama_lengkap, role, aktif, created_at";

    private static final String SQL_LOGIN =
            "SELECT " + KOLOM + " FROM pengguna WHERE username = ? AND password_hash = ?";
    private static final String SQL_FIND_ALL =
            "SELECT " + KOLOM + " FROM pengguna ORDER BY username";
    private static final String SQL_FIND_BY_ID =
            "SELECT " + KOLOM + " FROM pengguna WHERE id_pengguna = ?";
    private static final String SQL_INSERT =
            "INSERT INTO pengguna (username, password_hash, nama_lengkap, role, aktif) VALUES (?, ?, ?, ?, ?)";
    private static final String SQL_UPDATE =
            "UPDATE pengguna SET username = ?, password_hash = ?, nama_lengkap = ?, role = ?, aktif = ? "
            + "WHERE id_pengguna = ?";

    @Override
    public Optional<Pengguna> findByUsernameAndPassword(String username, String passwordHash) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_LOGIN)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Pengguna> findAll() throws SQLException {
        List<Pengguna> hasil = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                hasil.add(mapRow(rs));
            }
        }
        return hasil;
    }

    @Override
    public Optional<Pengguna> findById(Integer id) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Pengguna insert(Pengguna p) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getUsername());
            ps.setString(2, p.getPasswordHash());
            ps.setString(3, p.getNamaLengkap());
            ps.setString(4, p.getRole());
            ps.setBoolean(5, p.isAktif());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setIdPengguna(keys.getInt(1));
                }
            }
        }
        return p;
    }

    @Override
    public boolean update(Pengguna p) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, p.getUsername());
            ps.setString(2, p.getPasswordHash());
            ps.setString(3, p.getNamaLengkap());
            ps.setString(4, p.getRole());
            ps.setBoolean(5, p.isAktif());
            ps.setInt(6, p.getIdPengguna());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean isUsernameDipakai(String username, int kecualiIdPengguna) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT 1 FROM pengguna WHERE username = ? AND id_pengguna <> ?")) {
            ps.setString(1, username);
            ps.setInt(2, kecualiIdPengguna);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public int jumlahAdminAktif() throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM pengguna WHERE role = 'admin' AND aktif = 1");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Mengubah satu baris ResultSet menjadi objek Pengguna. */
    private Pengguna mapRow(ResultSet rs) throws SQLException {
        Pengguna p = new Pengguna();
        p.setIdPengguna(rs.getInt("id_pengguna"));
        p.setUsername(rs.getString("username"));
        p.setPasswordHash(rs.getString("password_hash"));
        p.setNamaLengkap(rs.getString("nama_lengkap"));
        p.setRole(rs.getString("role"));
        p.setAktif(rs.getBoolean("aktif"));
        Timestamp dibuat = rs.getTimestamp("created_at");
        p.setCreatedAt(dibuat == null ? null : dibuat.toLocalDateTime());
        return p;
    }
}
