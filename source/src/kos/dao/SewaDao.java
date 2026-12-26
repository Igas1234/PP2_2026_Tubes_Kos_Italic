package kos.dao;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import kos.model.Sewa;

/** DAO untuk tabel sewa. */
public interface SewaDao extends Dao<Sewa, Integer> {
    List<Sewa> cari(String kataKunci, String status) throws SQLException;
    List<Sewa> findAktif() throws SQLException;
    boolean penghuniPunyaSewaAktif(int idPenghuni) throws SQLException;
    void checkIn(int idPenghuni, int idKamar, LocalDate tanggalMulai, int idPengguna) throws SQLException;
    void checkOut(int idSewa, LocalDate tanggalSelesai) throws SQLException;
}