
package kos.dao;

import java.sql.SQLException;
import java.util.List;

import kos.model.Penghuni;

/** DAO untuk tabel penghuni. */
public interface PenghuniDao extends Dao<Penghuni, Integer> {

    /** Mencari penghuni berdasarkan nama, NIK, nomor HP, atau email. */
    List<Penghuni> cari(String kataKunci) throws SQLException;

    /** Mengambil penghuni yang tidak memiliki sewa aktif. */
    List<Penghuni> findTanpaSewaAktif() throws SQLException;

    /** Memeriksa apakah NIK sudah digunakan penghuni lain. */
    boolean isNikDipakai(String nik, int kecualiId) throws SQLException;

    /** Memeriksa apakah email sudah digunakan penghuni lain. */
    boolean isEmailDipakai(String email, int kecualiId) throws SQLException;
}
