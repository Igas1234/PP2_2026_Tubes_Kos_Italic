package kos.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import kos.dao.KamarDao;
import kos.model.Kamar;
import kos.util.Koneksi;

/** Implementasi JDBC untuk tabel kamar. Semua query memakai PreparedStatement. */
public class KamarDaoImpl implements KamarDao {

    /** JOIN ke tipe_kamar supaya nama tipe ikut terbaca. */
    private static final String SELECT_DASAR =
            "SELECT k.id_kamar, k.nomor_kamar, k.id_tipe, t.nama_tipe, k.lantai, k.status "
            + "FROM kamar k JOIN tipe_kamar t ON t.id_tipe = k.id_tipe ";

    private static final String SQL_FIND_ALL = SELECT_DASAR + "ORDER BY k.nomor_kamar";
    private static final String SQL_FIND_BY_ID = SELECT_DASAR + "WHERE k.id_kamar = ?";
    private static final String SQL_CARI = SELECT_DASAR
            + "WHERE (? IS NULL OR k.nomor_kamar LIKE ?) AND (? IS NULL OR k.status = ?) "
            + "ORDER BY k.nomor_kamar";
    private static final String SQL_INSERT =
            "INSERT INTO kamar (nomor_kamar, id_tipe, lantai, status) VALUES (?, ?, ?, ?)";
    private static final String SQL_UPDATE =
            "UPDATE kamar SET nomor_kamar = ?, id_tipe = ?, lantai = ?, status = ? WHERE id_kamar = ?";
    private static final String SQL_NOMOR_DIPAKAI =
            "SELECT COUNT(*) FROM kamar WHERE nomor_kamar = ? AND id_kamar <> ?";
    private static final String SQL_SEWA_AKTIF =
            "SELECT COUNT(*) FROM sewa WHERE id_kamar = ? AND status = 'aktif'";
    private static final String SQL_PERBAIKAN_BERJALAN =
            "SELECT COUNT(*) FROM perbaikan pb "
            + "JOIN keluhan kl ON kl.id_keluhan = pb.id_keluhan "
            + "JOIN sewa s ON s.id_sewa = kl.id_sewa "
            + "WHERE s.id_kamar = ? AND pb.tanggal_selesai IS NULL";
    @Override
    public List<Kamar> findAll() throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            return mapSemua(rs);
        }
    }

    @Override
    public Optional<Kamar> findById(Integer id) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Kamar> cariByNomorAtauStatus(String kataKunci, String status) throws SQLException {
        String pola = (kataKunci == null || kataKunci.isBlank()) ? null : "%" + kataKunci.trim() + "%";
        String filterStatus = (status == null || status.isBlank()) ? null : status;
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_CARI)) {
            ps.setString(1, pola);
            ps.setString(2, pola);
            ps.setString(3, filterStatus);
            ps.setString(4, filterStatus);
            try (ResultSet rs = ps.executeQuery()) {
                return mapSemua(rs);
            }
        }
    }

    @Override
    public Kamar insert(Kamar k) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, k.getNomorKamar());
            ps.setInt(2, k.getIdTipe());
            ps.setInt(3, k.getLantai());
            ps.setString(4, k.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    k.setIdKamar(keys.getInt(1));
                }
            }
        }
        return k;
    }

    @Override
    public boolean update(Kamar k) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, k.getNomorKamar());
            ps.setInt(2, k.getIdTipe());
            ps.setInt(3, k.getLantai());
            ps.setString(4, k.getStatus());
            ps.setInt(5, k.getIdKamar());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean isNomorDipakai(String nomorKamar, int kecualiIdKamar) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_NOMOR_DIPAKAI)) {
            ps.setString(1, nomorKamar);
            ps.setInt(2, kecualiIdKamar);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    @Override
    public boolean punyaSewaAktif(int idKamar) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_SEWA_AKTIF)) {
            ps.setInt(1, idKamar);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    @Override
    public boolean punyaPerbaikanBerjalan(int idKamar) throws SQLException {
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_PERBAIKAN_BERJALAN)) {
            ps.setInt(1, idKamar);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private List<Kamar> mapSemua(ResultSet rs) throws SQLException {
        List<Kamar> hasil = new ArrayList<>();
        while (rs.next()) {
            hasil.add(mapRow(rs));
        }
        return hasil;
    }

    private Kamar mapRow(ResultSet rs) throws SQLException {
        Kamar k = new Kamar();
        k.setIdKamar(rs.getInt("id_kamar"));
        k.setNomorKamar(rs.getString("nomor_kamar"));
        k.setIdTipe(rs.getInt("id_tipe"));
        k.setNamaTipe(rs.getString("nama_tipe"));
        k.setLantai(rs.getInt("lantai"));
        k.setStatus(rs.getString("status"));
        return k;
    }
}
