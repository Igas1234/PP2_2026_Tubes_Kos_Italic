package kos.controller;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

import kos.dao.PenggunaDao;
import kos.dao.impl.PenggunaDaoImpl;
import kos.model.Pengguna;
import kos.util.HashUtil;

public class PenggunaController {

    private static final int PANJANG_PASSWORD_MIN = 6;

    private final PenggunaDao dao;

    public PenggunaController() {
        this(new PenggunaDaoImpl());
    }

    public PenggunaController(PenggunaDao dao) {
        this.dao = dao;
    }

    public List<Pengguna> semuaPengguna() throws SQLException {
        return dao.findAll();
    }

    public Pengguna tambah(Pengguna pengguna, char[] password) throws ValidasiException, SQLException {
        try {
            periksaData(pengguna, 0);
            pengguna.setPasswordHash(hash(password));
            return dao.insert(pengguna);
        } finally {
            kosongkan(password);
        }
    }

    /** Mengubah username, nama, dan role. Password dan status aktif tetap. */
    public void ubah(Pengguna pengguna) throws ValidasiException, SQLException {
        if (pengguna == null) {
            throw new ValidasiException("Data pengguna tidak boleh kosong.");
        }
        Pengguna lama = cariWajib(pengguna.getIdPengguna());
        periksaData(pengguna, lama.getIdPengguna());
        if (!pengguna.isAdmin()) {
            jagaAdminTerakhir(lama);
        }
        // update() ikut menulis password_hash dan aktif, jadi salin nilai lama.
        pengguna.setPasswordHash(lama.getPasswordHash());
        pengguna.setAktif(lama.isAktif());
        simpan(pengguna);
    }

    public void resetPassword(int idPengguna, char[] passwordBaru) throws ValidasiException, SQLException {
        try {
            Pengguna pengguna = cariWajib(idPengguna);
            pengguna.setPasswordHash(hash(passwordBaru));
            simpan(pengguna);
        } finally {
            kosongkan(passwordBaru);
        }
    }

    public void setAktif(int idPengguna, boolean aktif, Pengguna pelaku)
            throws ValidasiException, SQLException {
        if (pelaku == null || !pelaku.isAdmin()) {
            throw new ValidasiException("Hanya admin yang boleh mengubah status pengguna.");
        }
        Pengguna target = cariWajib(idPengguna);
        if (!aktif) {
            if (pelaku.getIdPengguna() == idPengguna) {
                throw new ValidasiException("Tidak bisa menonaktifkan akun sendiri.");
            }
            jagaAdminTerakhir(target);
        }
        target.setAktif(aktif);
        simpan(target);
    }

    private void periksaData(Pengguna p, int kecualiId) throws ValidasiException, SQLException {
        if (p == null || p.getUsername() == null || p.getNamaLengkap() == null || p.getRole() == null) {
            throw new ValidasiException("Username, nama lengkap, dan role wajib diisi.");
        }
        if (dao.isUsernameDipakai(p.getUsername(), kecualiId)) {
            throw new ValidasiException("Username " + p.getUsername() + " sudah dipakai.");
        }
    }

    private void jagaAdminTerakhir(Pengguna p) throws ValidasiException, SQLException {
        if (p.isAdmin() && p.isAktif() && dao.jumlahAdminAktif() <= 1) {
            throw new ValidasiException("Admin aktif terakhir tidak boleh dinonaktifkan atau diturunkan.");
        }
    }

    private Pengguna cariWajib(int idPengguna) throws ValidasiException, SQLException {
        return dao.findById(idPengguna)
                .orElseThrow(() -> new ValidasiException("Pengguna tidak ditemukan."));
    }

    private void simpan(Pengguna p) throws ValidasiException, SQLException {
        if (!dao.update(p)) {
            throw new ValidasiException("Data pengguna gagal diperbarui.");
        }
    }

    private static String hash(char[] password) throws ValidasiException {
        if (password == null || password.length < PANJANG_PASSWORD_MIN) {
            throw new ValidasiException("Password minimal " + PANJANG_PASSWORD_MIN + " karakter.");
        }
        return HashUtil.sha256(new String(password));
    }

    private static void kosongkan(char[] password) {
        if (password != null) {
            Arrays.fill(password, '\0');
        }
    }
}
