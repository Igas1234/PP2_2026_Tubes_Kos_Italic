package kos.dao.impl;
 
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
 
import kos.dao.DetailTagihanDao;
import kos.model.DetailTagihan;
import kos.util.Koneksi;
 
/**
 * Implementasi JDBC untuk tabel detail_tagihan.
 * Catatan: penambahan detail untuk tagihan BARU dilakukan di
 * TagihanDaoImpl.insertDenganDetail() supaya header dan detail berada
 * dalam satu transaksi. insert() di sini hanya untuk satu baris lepas.
 */
public class DetailTagihanDaoImpl implements DetailTagihanDao {
 
    private static final String SELECT_DASAR =
            "SELECT id_detail, id_tagihan, jenis, keterangan, jumlah FROM detail_tagihan ";
 
    private static final String SQL_FIND_ALL = SELECT_DASAR + "ORDER BY id_tagihan, id_detail";
    private static final String SQL_FIND_BY_ID = SELECT_DASAR + "WHERE id_detail = ?";
    private static final String SQL_FIND_BY_TAGIHAN = SELECT_DASAR + "WHERE id_tagihan = ? ORDER BY id_detail";
    private static final String SQL_INSERT =
            "INSERT INTO detail_tagihan (id_tagihan, jenis, keterangan, jumlah) VALUES (?, ?, ?, ?)";
    private static final String SQL_UPDATE =
            "UPDATE detail_tagihan SET jenis = ?, keterangan = ?, jumlah = ? WHERE id_detail = ?";
 
    @Override
    public List<DetailTagihan> findAll() throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            return mapSemua(rs);
        }
    }
 
    @Override
    public Optional<DetailTagihan> findById(Integer id) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }
 
    @Override
    public List<DetailTagihan> findByTagihan(int idTagihan) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_TAGIHAN)) {
            ps.setInt(1, idTagihan);
            try (ResultSet rs = ps.executeQuery()) {
                return mapSemua(rs);
            }
        }
    }
 
    @Override
    public DetailTagihan insert(DetailTagihan d) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, d.getIdTagihan());
            ps.setString(2, d.getJenis());
            ps.setString(3, d.getKeterangan());
            ps.setBigDecimal(4, d.getJumlah());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    d.setIdDetail(keys.getInt(1));
                }
            }
        }
        return d;
    }
 
    @Override
    public boolean update(DetailTagihan d) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, d.getJenis());
            ps.setString(2, d.getKeterangan());
            ps.setBigDecimal(3, d.getJumlah());
            ps.setInt(4, d.getIdDetail());
            return ps.executeUpdate() > 0;
        }
    }
 
    private List<DetailTagihan> mapSemua(ResultSet rs) throws SQLException {
        List<DetailTagihan> hasil = new ArrayList<>();
        while (rs.next()) {
            hasil.add(mapRow(rs));
        }
        return hasil;
    }
 
    private DetailTagihan mapRow(ResultSet rs) throws SQLException {
        DetailTagihan d = new DetailTagihan();
        d.setIdDetail(rs.getInt("id_detail"));
        d.setIdTagihan(rs.getInt("id_tagihan"));
        d.setJenis(rs.getString("jenis"));
        d.setKeterangan(rs.getString("keterangan"));
        d.setJumlah(rs.getBigDecimal("jumlah"));
        return d;
    }
}
 