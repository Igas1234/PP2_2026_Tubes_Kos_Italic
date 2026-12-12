package kos.controller;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;

import kos.dao.PenggunaDao;
import kos.dao.impl.PenggunaDaoImpl;
import kos.model.Pengguna;
import kos.util.HashUtil;

/**
 * Aturan bisnis login. Tidak ada SQL di sini: akses data lewat {@link PenggunaDao}.
 */
public class AuthController {

    private final PenggunaDao penggunaDao;

    public AuthController() {
        this(new PenggunaDaoImpl());
    }

    /** Konstruktor ini memudahkan mengganti DAO (misalnya untuk pengujian). */
    public AuthController(PenggunaDao penggunaDao) {
        this.penggunaDao = penggunaDao;
    }

    /**
     * Memeriksa username dan password.
     *
     * @return pengguna yang berhasil login
     * @throws ValidasiException jika input kosong, salah, atau akun nonaktif
     * @throws SQLException      jika database tidak bisa diakses
     */
    public Pengguna login(String username, char[] password) throws ValidasiException, SQLException {
        try {
            if (username == null || username.isBlank()) {
                throw new ValidasiException("Username wajib diisi.");
            }
            if (password == null || password.length == 0) {
                throw new ValidasiException("Password wajib diisi.");
            }

            // Password tidak pernah dikirim/disimpan apa adanya: yang dicocokkan hash-nya.
            String hash = HashUtil.sha256(new String(password));
            Optional<Pengguna> hasil = penggunaDao.findByUsernameAndPassword(username.trim(), hash);

            if (hasil.isEmpty()) {
                // Pesan sengaja dibuat umum supaya tidak membocorkan username mana yang ada.
                throw new ValidasiException("Username atau password salah.");
            }
            Pengguna pengguna = hasil.get();
            if (!pengguna.isAktif()) {
                throw new ValidasiException("Akun ini sudah dinonaktifkan. Hubungi admin.");
            }
            return pengguna;
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0'); // hapus password dari memori
            }
        }
    }
}
