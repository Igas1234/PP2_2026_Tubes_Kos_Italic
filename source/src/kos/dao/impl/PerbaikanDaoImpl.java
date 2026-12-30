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

import kos.dao.PerbaikanDao;
import kos.model.Perbaikan;
import kos.util.Koneksi;

public class PerbaikanDaoImpl implements PerbaikanDao {

    private static final String SELECT =
            "SELECT pb.*, u.nama_lengkap AS nama_petugas FROM perbaikan pb "
            + "JOIN pengguna u ON u.id_pengguna = pb.id_pengguna ";

    /** Perbaikan yang belum selesai pada sebuah kamar. */
    private static final String SQL_BERJALAN_DI_KAMAR =
            "SELECT 1 FROM perbaikan pb "
            + "JOIN keluhan kl ON kl.id_keluhan = pb.id_keluhan "
            + "JOIN sewa s ON s.id_sewa = kl.id_sewa "
            + "WHERE s.id_kamar = ? AND pb.tanggal_selesai IS NULL LIMIT 1";

    @Override
    public List<Perbaikan> findAll() throws SQLException {
        return query(SELECT + "ORDER BY pb.tanggal_mulai DESC, pb.id_perbaikan DESC");
    }

    @Override
    public Optional<Perbaikan> findById(Integer id) throws SQLException {
        return query(SELECT + "WHERE pb.id_perbaikan = ?", id).stream().findFirst();
    }

    @Override
    public List<Perbaikan> findByKeluhan(int idKeluhan) throws SQLException {
        return query(SELECT + "WHERE pb.id_keluhan = ? ORDER BY pb.tanggal_mulai, pb.id_perbaikan", idKeluhan);
    }

    @Override
    public boolean adaPerbaikanBerjalan(int idKeluhan) throws SQLException {
        try (Connection c = Koneksi.getConnection()) {
            return ada(c, "SELECT 1 FROM perbaikan WHERE id_keluhan = ? AND tanggal_selesai IS NULL", idKeluhan);
        }
    }

    /** Hanya menyimpan baris perbaikan. Untuk memulai perbaikan, pakai mulai(). */
    @Override
    public Perbaikan insert(Perbaikan p) throws SQLException {
        try (Connection c = Koneksi.getConnection()) {
            simpan(c, p);
        }
        return p;
    }

    @Override
    public boolean update(Perbaikan p) throws SQLException {
        String sql = "UPDATE perbaikan SET tanggal_selesai = ?, tindakan = ?, biaya = ? WHERE id_perbaikan = ?";
        try (Connection c = Koneksi.getConnection()) {
            return ubah(c, sql,
                    p.getTanggalSelesai() == null ? null : Date.valueOf(p.getTanggalSelesai()),
                    p.getTindakan(), p.getBiaya(), p.getIdPerbaikan()) > 0;
        }
    }

    @Override
    public Perbaikan mulai(Perbaikan p) throws SQLException {
        transaksi(c -> {
            // Kunci kamar dulu, baru keluhan (urutan sama di mulai dan selesaikan).
            int idKamar = kunciKamar(c, p.getIdKeluhan());
            String status = ambilTeks(c,
                    "SELECT status FROM keluhan WHERE id_keluhan = ? FOR UPDATE", p.getIdKeluhan());
            require(status != null && !"selesai".equals(status), "Keluhan sudah selesai.");
            require(!ada(c, "SELECT 1 FROM perbaikan WHERE id_keluhan = ? AND tanggal_selesai IS NULL",
                    p.getIdKeluhan()), "Keluhan ini masih punya perbaikan berjalan.");

            simpan(c, p);
            ubah(c, "UPDATE keluhan SET status = 'diproses' WHERE id_keluhan = ?", p.getIdKeluhan());
            ubah(c, "UPDATE kamar SET status = 'perbaikan' WHERE id_kamar = ?", idKamar);
        });
        return p;
    }

    @Override
    public void selesaikan(Perbaikan p) throws SQLException {
        transaksi(c -> {
            int idKamar = kunciKamar(c, p.getIdKeluhan());
            int berubah = ubah(c,
                    "UPDATE perbaikan SET tanggal_selesai = ?, tindakan = ?, biaya = ? "
                    + "WHERE id_perbaikan = ? AND tanggal_selesai IS NULL",
                    Date.valueOf(p.getTanggalSelesai()), p.getTindakan(), p.getBiaya(), p.getIdPerbaikan());
            require(berubah == 1, "Perbaikan sudah diselesaikan.");
            ubah(c, "UPDATE keluhan SET status = 'selesai' WHERE id_keluhan = ?", p.getIdKeluhan());

            String statusKamar;
            if (ada(c, SQL_BERJALAN_DI_KAMAR, idKamar)) {
                statusKamar = "perbaikan";
            } else if (ada(c, "SELECT 1 FROM sewa WHERE id_kamar = ? AND status = 'aktif' LIMIT 1", idKamar)) {
                statusKamar = "terisi";
            } else {
                statusKamar = "kosong";
            }
            ubah(c, "UPDATE kamar SET status = ? WHERE id_kamar = ?", statusKamar, idKamar);
        });
    }

    // ---------- helper ----------
    private interface Kerja {
        void jalankan(Connection c) throws SQLException;
    }

    private void transaksi(Kerja kerja) throws SQLException {
        try (Connection c = Koneksi.getConnection()) {
            // Setelah menunggu kunci, baca data terbaru yang sudah di-commit transaksi lain.
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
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

    private static int kunciKamar(Connection c, int idKeluhan) throws SQLException {
        String idKamar = ambilTeks(c,
                "SELECT s.id_kamar FROM keluhan kl JOIN sewa s ON s.id_sewa = kl.id_sewa "
                + "WHERE kl.id_keluhan = ?", idKeluhan);
        require(idKamar != null, "Keluhan tidak ditemukan.");
        require(ada(c, "SELECT 1 FROM kamar WHERE id_kamar = ? FOR UPDATE", Integer.parseInt(idKamar)),
                "Kamar tidak ditemukan.");
        return Integer.parseInt(idKamar);
    }

    private static void simpan(Connection c, Perbaikan p) throws SQLException {
        String sql = "INSERT INTO perbaikan (id_keluhan, id_pengguna, tanggal_mulai, tindakan, biaya) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            isi(ps, p.getIdKeluhan(), p.getIdPengguna(), Date.valueOf(p.getTanggalMulai()),
                    p.getTindakan(), p.getBiaya());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    p.setIdPerbaikan(rs.getInt(1));
                }
            }
        }
    }

    private static void isi(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            ps.setObject(i + 1, args[i]);
        }
    }

    private static boolean ada(Connection c, String sql, Object... args) throws SQLException {
        return ambilTeks(c, sql, args) != null;
    }

    private static String ambilTeks(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            isi(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static int ubah(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            isi(ps, args);
            return ps.executeUpdate();
        }
    }

    private static void require(boolean syarat, String pesan) {
        if (!syarat) {
            throw new IllegalStateException(pesan);
        }
    }

    private List<Perbaikan> query(String sql, Object... args) throws SQLException {
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            isi(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                List<Perbaikan> hasil = new ArrayList<>();
                while (rs.next()) {
                    Perbaikan p = new Perbaikan();
                    p.setIdPerbaikan(rs.getInt("id_perbaikan"));
                    p.setIdKeluhan(rs.getInt("id_keluhan"));
                    p.setIdPengguna(rs.getInt("id_pengguna"));
                    p.setTanggalMulai(rs.getDate("tanggal_mulai").toLocalDate());
                    Date selesai = rs.getDate("tanggal_selesai");
                    p.setTanggalSelesai(selesai == null ? null : selesai.toLocalDate());
                    p.setTindakan(rs.getString("tindakan"));
                    p.setBiaya(rs.getBigDecimal("biaya"));
                    p.setNamaPetugas(rs.getString("nama_petugas"));
                    hasil.add(p);
                }
                return hasil;
            }
        }
    }
}
