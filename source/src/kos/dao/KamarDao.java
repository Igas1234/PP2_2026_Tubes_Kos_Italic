package kos.dao;

import java.sql.SQLException;
import java.util.List;

import kos.model.Kamar;

public interface KamarDao extends Dao<Kamar, Integer> {

    /**
     * Pencarian kamar.
     *
     * @param kataKunci potongan nomor kamar (boleh null/kosong = semua)
     * @param status    kosong/terisi/perbaikan (boleh null = semua status)
     */
    List<Kamar> cariByNomorAtauStatus(String kataKunci, String status) throws SQLException;

    /** true jika nomor kamar sudah dipakai kamar lain (kecualiId diabaikan, 0 = tidak ada). */
    boolean isNomorDipakai(String nomorKamar, int kecualiIdKamar) throws SQLException;

    /** true jika kamar masih punya sewa berstatus 'aktif'. */
    boolean punyaSewaAktif(int idKamar) throws SQLException;
    
    /** true jika kamar masih punya perbaikan yang belum selesai (tanggal_selesai NULL). */
    boolean punyaPerbaikanBerjalan(int idKamar) throws SQLException;
}
