package kos.dao.impl;
 
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
 
import kos.dao.TipeKamarDao;
import kos.model.TipeKamar;
import kos.util.Koneksi;
 
/** Implementasi JDBC untuk tabel tipe_kamar. Semua query memakai PreparedStatement. */
public class TipeKamarDaoImpl implements TipeKamarDao {
 
    private static final String SELECT_DASAR =
            "SELECT id_tipe, nama_tipe, harga_bulanan, fasilitas FROM tipe_kamar ";
 
    private static final String SQL_FIND_ALL = SELECT_DASAR + "ORDER BY nama_tipe";
    private static final String SQL_FIND_BY_ID = SELECT_DASAR + "WHERE id_tipe = ?";
    private static final String SQL_INSERT =
            "INSERT INTO tipe_kamar (nama_tipe, harga_bulanan, fasilitas) VALUES (?, ?, ?)";
    /** Hanya tabel tipe_kamar yang diubah; harga_sewa di tabel sewa tidak ikut berubah. */
    private static final String SQL_UPDATE =
            "UPDATE tipe_kamar SET nama_tipe = ?, harga_bulanan = ?, fasilitas = ? WHERE id_tipe = ?";
    private static final String SQL_NAMA_DIPAKAI =
            "SELECT COUNT(*) FROM tipe_kamar WHERE nama_tipe = ? AND id_tipe <> ?";
 
    @Override
    public List<TipeKamar> findAll() throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            List<TipeKamar> hasil = new ArrayList<>();
            while (rs.next()) {
                hasil.add(mapRow(rs));
            }
            return hasil;
        }
    }
 
    @Override
    public Optional<TipeKamar> findById(Integer id) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }
 
    @Override
    public TipeKamar insert(TipeKamar t) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getNamaTipe());
            ps.setBigDecimal(2, t.getHargaBulanan());
            ps.setString(3, t.getFasilitas());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    t.setIdTipe(keys.getInt(1));
                }
            }
        }
        return t;
    }
 
    @Override
    public boolean update(TipeKamar t) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, t.getNamaTipe());
            ps.setBigDecimal(2, t.getHargaBulanan());
            ps.setString(3, t.getFasilitas());
            ps.setInt(4, t.getIdTipe());
            return ps.executeUpdate() > 0;
        }
    }
 
    @Override
    public boolean isNamaDipakai(String namaTipe, int kecualiId) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_NAMA_DIPAKAI)) {
            ps.setString(1, namaTipe);
            ps.setInt(2, kecualiId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
 
    private TipeKamar mapRow(ResultSet rs) throws SQLException {
        TipeKamar t = new TipeKamar();
        t.setIdTipe(rs.getInt("id_tipe"));
        t.setNamaTipe(rs.getString("nama_tipe"));
        t.setHargaBulanan(rs.getBigDecimal("harga_bulanan"));
        t.setFasilitas(rs.getString("fasilitas"));
        return t;
    }
}