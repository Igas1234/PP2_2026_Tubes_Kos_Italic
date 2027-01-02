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

import kos.dao.KeluhanDao;
import kos.model.Keluhan;
import kos.util.Koneksi;

public class KeluhanDaoImpl implements KeluhanDao {

    private static final String SELECT =
            "SELECT kl.*, p.nama AS nama_penghuni, k.nomor_kamar FROM keluhan kl "
            + "JOIN sewa s ON s.id_sewa = kl.id_sewa "
            + "JOIN penghuni p ON p.id_penghuni = s.id_penghuni "
            + "JOIN kamar k ON k.id_kamar = s.id_kamar ";

    private static final String URUT = "ORDER BY kl.tanggal_lapor DESC, kl.id_keluhan DESC";

    @Override
    public List<Keluhan> findAll() throws SQLException {
        return query(SELECT + URUT);
    }

    @Override
    public List<Keluhan> cariByStatus(String status) throws SQLException {
        if (status == null) {
            return findAll();
        }
        return query(SELECT + "WHERE kl.status = ? " + URUT, status);
    }

    @Override
    public Optional<Keluhan> findById(Integer id) throws SQLException {
        return query(SELECT + "WHERE kl.id_keluhan = ?", id).stream().findFirst();
    }

    @Override
    public Keluhan insert(Keluhan k) throws SQLException {
        String sql = "INSERT INTO keluhan (id_sewa, tanggal_lapor, deskripsi, prioritas, status) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, k.getIdSewa());
            ps.setDate(2, Date.valueOf(k.getTanggalLapor()));
            ps.setString(3, k.getDeskripsi());
            ps.setString(4, k.getPrioritas());
            ps.setString(5, k.getStatus());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    k.setIdKeluhan(rs.getInt(1));
                }
            }
        }
        return k;
    }

    /** Hanya deskripsi dan prioritas, dan hanya selama status masih 'baru'. */
    @Override
    public boolean update(Keluhan k) throws SQLException {
        String sql = "UPDATE keluhan SET deskripsi = ?, prioritas = ? WHERE id_keluhan = ? AND status = 'baru'";
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, k.getDeskripsi());
            ps.setString(2, k.getPrioritas());
            ps.setInt(3, k.getIdKeluhan());
            return ps.executeUpdate() > 0;
        }
    }

    private List<Keluhan> query(String sql, Object... args) throws SQLException {
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Keluhan> hasil = new ArrayList<>();
                while (rs.next()) {
                    Keluhan k = new Keluhan();
                    k.setIdKeluhan(rs.getInt("id_keluhan"));
                    k.setIdSewa(rs.getInt("id_sewa"));
                    k.setTanggalLapor(rs.getDate("tanggal_lapor").toLocalDate());
                    k.setDeskripsi(rs.getString("deskripsi"));
                    k.setPrioritas(rs.getString("prioritas"));
                    k.setStatus(rs.getString("status"));
                    k.setNamaPenghuni(rs.getString("nama_penghuni"));
                    k.setNomorKamar(rs.getString("nomor_kamar"));
                    hasil.add(k);
                }
                return hasil;
            }
        }
    }
}
