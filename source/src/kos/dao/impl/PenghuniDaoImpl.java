
package kos.dao.impl;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import kos.dao.PenghuniDao;
import kos.model.Penghuni;
import kos.util.Koneksi;

/** Implementasi JDBC untuk tabel penghuni. */
public class PenghuniDaoImpl implements PenghuniDao {

    private static final String SELECT_DASAR =
            "SELECT id_penghuni, nik, nama, no_hp, email, "
            + "alamat_asal, tanggal_daftar FROM penghuni ";

    private static final String SQL_FIND_ALL =
            SELECT_DASAR + "ORDER BY nama";

    private static final String SQL_FIND_BY_ID =
            SELECT_DASAR + "WHERE id_penghuni = ?";

    private static final String SQL_CARI =
            SELECT_DASAR
            + "WHERE (? IS NULL OR nama LIKE ? "
            + "OR nik LIKE ? OR no_hp LIKE ? OR email LIKE ?) "
            + "ORDER BY nama";

    private static final String SQL_TANPA_SEWA_AKTIF =
            SELECT_DASAR
            + "WHERE NOT EXISTS ("
            + "SELECT 1 FROM sewa s "
            + "WHERE s.id_penghuni = penghuni.id_penghuni "
            + "AND s.status = 'aktif') "
            + "ORDER BY nama";

    private static final String SQL_INSERT =
            "INSERT INTO penghuni "
            + "(nik, nama, no_hp, email, alamat_asal, tanggal_daftar) "
            + "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE penghuni SET nik = ?, nama = ?, no_hp = ?, "
            + "email = ?, alamat_asal = ?, tanggal_daftar = ? "
            + "WHERE id_penghuni = ?";

    private static final String SQL_NIK_DIPAKAI =
            "SELECT COUNT(*) FROM penghuni "
            + "WHERE nik = ? AND id_penghuni <> ?";

    private static final String SQL_EMAIL_DIPAKAI =
            "SELECT COUNT(*) FROM penghuni "
            + "WHERE email = ? AND id_penghuni <> ?";

    @Override
    public List<Penghuni> findAll() throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {

            return mapSemua(rs);
        }
    }

    @Override
    public Optional<Penghuni> findById(Integer id) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(mapRow(rs))
                        : Optional.empty();
            }
        }
    }

    @Override
    public List<Penghuni> cari(String kataKunci) throws SQLException {
        String pola = (kataKunci == null || kataKunci.isBlank())
                ? null
                : "%" + kataKunci.trim() + "%";

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_CARI)) {

            ps.setString(1, pola);
            ps.setString(2, pola);
            ps.setString(3, pola);
            ps.setString(4, pola);
            ps.setString(5, pola);

            try (ResultSet rs = ps.executeQuery()) {
                return mapSemua(rs);
            }
        }
    }

    @Override
    public List<Penghuni> findTanpaSewaAktif() throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(SQL_TANPA_SEWA_AKTIF);
             ResultSet rs = ps.executeQuery()) {

            return mapSemua(rs);
        }
    }

    @Override
    public Penghuni insert(Penghuni p) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            isiParameter(ps, p);

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setIdPenghuni(keys.getInt(1));
                }
            }
        }

        return p;
    }

    @Override
    public boolean update(Penghuni p) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {

            isiParameter(ps, p);
            ps.setInt(7, p.getIdPenghuni());

            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean isNikDipakai(
            String nik, int kecualiId) throws SQLException {

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(SQL_NIK_DIPAKAI)) {

            ps.setString(1, nik);
            ps.setInt(2, kecualiId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    @Override
    public boolean isEmailDipakai(
            String email, int kecualiId) throws SQLException {

        if (email == null || email.isBlank()) {
            return false;
        }

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps =
                     conn.prepareStatement(SQL_EMAIL_DIPAKAI)) {

            ps.setString(1, email);
            ps.setInt(2, kecualiId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** Mengisi parameter INSERT dan UPDATE. */
    private void isiParameter(
            PreparedStatement ps, Penghuni p) throws SQLException {

        ps.setString(1, p.getNik());
        ps.setString(2, p.getNama());
        ps.setString(3, p.getNoHp());

        if (p.getEmail() == null || p.getEmail().isBlank()) {
            ps.setNull(4, java.sql.Types.VARCHAR);
        } else {
            ps.setString(4, p.getEmail());
        }

        ps.setString(5, p.getAlamatAsal());
        ps.setDate(6, Date.valueOf(p.getTanggalDaftar()));
    }

    private List<Penghuni> mapSemua(ResultSet rs)
            throws SQLException {

        List<Penghuni> hasil = new ArrayList<>();

        while (rs.next()) {
            hasil.add(mapRow(rs));
        }

        return hasil;
    }

    private Penghuni mapRow(ResultSet rs)
            throws SQLException {

        Penghuni p = new Penghuni();

        p.setIdPenghuni(rs.getInt("id_penghuni"));
        p.setNik(rs.getString("nik"));
        p.setNama(rs.getString("nama"));
        p.setNoHp(rs.getString("no_hp"));
        p.setEmail(rs.getString("email"));
        p.setAlamatAsal(rs.getString("alamat_asal"));

        Date tanggal = rs.getDate("tanggal_daftar");

        if (tanggal != null) {
            p.setTanggalDaftar(tanggal.toLocalDate());
        }

        return p;
    }
}
