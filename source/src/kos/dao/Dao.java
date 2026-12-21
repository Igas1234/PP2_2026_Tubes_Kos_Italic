package kos.dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Interface DAO generik untuk operasi dasar sebuah tabel.
 *
 * @param <T>  tipe entitas (misalnya Kamar)
 * @param <ID> tipe primary key (misalnya Integer)
 *
 * Semua implementasi WAJIB memakai PreparedStatement (aman dari SQL injection).
 * Method melempar SQLException; controller yang memutuskan cara menanganinya.
 */
public interface Dao<T, ID> {

    List<T> findAll() throws SQLException;

    Optional<T> findById(ID id) throws SQLException;

    /** Menyimpan data baru dan mengisi ID hasil AUTO_INCREMENT ke objek. */
    T insert(T entitas) throws SQLException;

    /** @return true jika ada baris yang berubah */
    boolean update(T entitas) throws SQLException;
}
