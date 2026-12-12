package kos.dao;

import java.sql.SQLException;
import java.util.Optional;

import kos.model.Pengguna;

public interface PenggunaDao extends Dao<Pengguna, Integer> {

    /**
     * Mencari pengguna berdasarkan username DAN hash password.
     * Password yang dikirim ke sini SUDAH berupa hash SHA-256, bukan teks asli.
     */
    Optional<Pengguna> findByUsernameAndPassword(String username, String passwordHash) throws SQLException;
}
