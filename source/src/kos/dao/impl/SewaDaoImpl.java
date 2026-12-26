package kos.dao.impl;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import kos.dao.SewaDao;
import kos.model.Sewa;
import kos.util.Koneksi;

public class SewaDaoImpl implements SewaDao {

    private static final String SELECT =
        "SELECT s.*, p.nama AS nama_penghuni, k.nomor_kamar FROM sewa s "
      + "JOIN penghuni p ON p.id_penghuni = s.id_penghuni "
      + "JOIN kamar k ON k.id_kamar = s.id_kamar ";

    @Override
    public List<Sewa> findAll() throws SQLException {
        return query(SELECT + "ORDER BY s.tanggal_mulai DESC");
    }

    @Override
    public Optional<Sewa> findById(Integer id) throws SQLException {
        return query(SELECT + "WHERE s.id_sewa = ?", id).stream().findFirst();
    }

    /** Hanya menyimpan baris sewa. Untuk penghuni masuk, pakai checkIn(). */
    @Override
    public Sewa insert(Sewa s) throws SQLException {
        String sql = "INSERT INTO sewa (id_penghuni, id_kamar, id_pengguna, tanggal_mulai, tanggal_selesai, "
                   + "harga_sewa, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            isi(ps, nilai(s));
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) s.setIdSewa(rs.getInt(1));
            }
            return s;
        }
    }

    @Override
    public boolean update(Sewa s) throws SQLException {
        String sql = "UPDATE sewa SET id_penghuni = ?, id_kamar = ?, id_pengguna = ?, tanggal_mulai = ?, "
                   + "tanggal_selesai = ?, harga_sewa = ?, status = ? WHERE id_sewa = ?";
        Object[] v = java.util.Arrays.copyOf(nilai(s), 8);
        v[7] = s.getIdSewa();
        try (Connection c = Koneksi.getConnection(); PreparedStatement ps = prepare(c, sql, v)) {
            return ps.executeUpdate() > 0;
        }
    }

    private static Object[] nilai(Sewa s) {
        return new Object[] {
            s.getIdPenghuni(), s.getIdKamar(), s.getIdPengguna(), Date.valueOf(s.getTanggalMulai()),
            s.getTanggalSelesai() == null ? null : Date.valueOf(s.getTanggalSelesai()),
            s.getHargaSewa(), s.getStatus()
        };
    }

    private static void isi(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
    }

    @Override
    public List<Sewa> findAktif() throws SQLException {
        return query(SELECT + "WHERE s.status = 'aktif' ORDER BY k.nomor_kamar");
    }

    @Override
    public List<Sewa> cari(String kataKunci, String status) throws SQLException {
        String like = "%" + (kataKunci == null ? "" : kataKunci.trim()) + "%";
        String sql = SELECT + "WHERE (p.nama LIKE ? OR k.nomor_kamar LIKE ?) ";
        if (status == null || status.isBlank()) {
            return query(sql + "ORDER BY s.tanggal_mulai DESC", like, like);
        }
        return query(sql + "AND s.status = ? ORDER BY s.tanggal_mulai DESC", like, like, status);
    }

    @Override
    public boolean penghuniPunyaSewaAktif(int idPenghuni) throws SQLException {
        try (Connection c = Koneksi.getConnection()) {
            return punyaAktif(c, idPenghuni);
        }
    }

    @Override
    public void checkIn(int idPenghuni, int idKamar, LocalDate mulai, int idPengguna) throws SQLException {
        transaksi(c -> {
            // kunci penghuni agar tidak bisa check-in ganda secara bersamaan
            require(ada(c, "SELECT 1 FROM penghuni WHERE id_penghuni = ? FOR UPDATE", idPenghuni),
                    "Penghuni tidak ditemukan");

            BigDecimal harga;
            try (PreparedStatement ps = prepare(c,
                    "SELECT k.status, t.harga_bulanan FROM kamar k JOIN tipe_kamar t ON t.id_tipe = k.id_tipe "
                  + "WHERE k.id_kamar = ? FOR UPDATE", idKamar);
                 ResultSet rs = ps.executeQuery()) {
                require(rs.next(), "Kamar tidak ditemukan");
                require("kosong".equalsIgnoreCase(rs.getString("status")), "Kamar tidak kosong");
                harga = rs.getBigDecimal("harga_bulanan");
            }

            require(!punyaAktif(c, idPenghuni), "Penghuni masih punya sewa aktif");

            update(c, "INSERT INTO sewa (id_penghuni, id_kamar, id_pengguna, tanggal_mulai, harga_sewa, status) "
                    + "VALUES (?, ?, ?, ?, ?, 'aktif')",
                    idPenghuni, idKamar, idPengguna, Date.valueOf(mulai), harga);
            update(c, "UPDATE kamar SET status = 'terisi' WHERE id_kamar = ?", idKamar);
        });
    }

    @Override
    public void checkOut(int idSewa, LocalDate selesai) throws SQLException {
        transaksi(c -> {
            int idKamar;
            try (PreparedStatement ps = prepare(c,
                    "SELECT id_kamar, tanggal_mulai, status FROM sewa WHERE id_sewa = ? FOR UPDATE", idSewa);
                 ResultSet rs = ps.executeQuery()) {
                require(rs.next(), "Sewa tidak ditemukan");
                require("aktif".equalsIgnoreCase(rs.getString("status")), "Sewa sudah tidak aktif");
                require(!selesai.isBefore(rs.getDate("tanggal_mulai").toLocalDate()),
                        "Tanggal selesai tidak boleh sebelum tanggal mulai");
                idKamar = rs.getInt("id_kamar");
            }

            require(ada(c, "SELECT 1 FROM kamar WHERE id_kamar = ? FOR UPDATE", idKamar), "Kamar tidak ditemukan");

            // perbaikan berjalan = tanggal_selesai masih kosong
            boolean diperbaiki = ada(c,
                    "SELECT 1 FROM perbaikan pb JOIN keluhan kl ON kl.id_keluhan = pb.id_keluhan "
                  + "JOIN sewa s ON s.id_sewa = kl.id_sewa "
                  + "WHERE s.id_kamar = ? AND pb.tanggal_selesai IS NULL LIMIT 1", idKamar);

            update(c, "UPDATE sewa SET status = 'selesai', tanggal_selesai = ? WHERE id_sewa = ?",
                    Date.valueOf(selesai), idSewa);
            update(c, "UPDATE kamar SET status = ? WHERE id_kamar = ?",
                    diperbaiki ? "perbaikan" : "kosong", idKamar);
        });
    }

    // ---------- helper ----------
    private interface Kerja { void jalankan(Connection c) throws SQLException; }

    private void transaksi(Kerja kerja) throws SQLException {
        try (Connection c = Koneksi.getConnection()) {
            c.setAutoCommit(false);
            try {
                kerja.jalankan(c);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static PreparedStatement prepare(Connection c, String sql, Object... args) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
        return ps;
    }

    private static boolean ada(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = prepare(c, sql, args); ResultSet rs = ps.executeQuery()) {
            return rs.next();
        }
    }

    private static void update(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = prepare(c, sql, args)) {
            ps.executeUpdate();
        }
    }

    private static boolean punyaAktif(Connection c, int idPenghuni) throws SQLException {
        return ada(c, "SELECT 1 FROM sewa WHERE id_penghuni = ? AND status = 'aktif' LIMIT 1", idPenghuni);
    }

    private static void require(boolean syarat, String pesan) {
        if (!syarat) throw new IllegalStateException(pesan);
    }

    private List<Sewa> query(String sql, Object... args) throws SQLException {
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = prepare(c, sql, args);
             ResultSet rs = ps.executeQuery()) {
            List<Sewa> hasil = new ArrayList<>();
            while (rs.next()) {
                Sewa s = new Sewa();
                s.setIdSewa(rs.getInt("id_sewa"));
                s.setIdPenghuni(rs.getInt("id_penghuni"));
                s.setIdKamar(rs.getInt("id_kamar"));
                s.setIdPengguna(rs.getInt("id_pengguna"));
                s.setTanggalMulai(rs.getDate("tanggal_mulai").toLocalDate());
                Date selesai = rs.getDate("tanggal_selesai");
                s.setTanggalSelesai(selesai == null ? null : selesai.toLocalDate());
                s.setHargaSewa(rs.getBigDecimal("harga_sewa"));
                s.setStatus(rs.getString("status"));
                s.setNamaPenghuni(rs.getString("nama_penghuni"));
                s.setNomorKamar(rs.getString("nomor_kamar"));
                hasil.add(s);
            }
            return hasil;
        }
    }
}