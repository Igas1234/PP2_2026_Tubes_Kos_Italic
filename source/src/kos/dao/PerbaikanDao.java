package kos.dao;

import java.sql.SQLException;
import java.util.List;

import kos.model.Perbaikan;

/** DAO untuk tabel perbaikan. */
public interface PerbaikanDao extends Dao<Perbaikan, Integer> {

    List<Perbaikan> findByKeluhan(int idKeluhan) throws SQLException;

    boolean adaPerbaikanBerjalan(int idKeluhan) throws SQLException;

    /** Transaksi: INSERT perbaikan, keluhan -> diproses, kamar -> perbaikan. */
    Perbaikan mulai(Perbaikan perbaikan) throws SQLException;

    /** Transaksi: tutup perbaikan, keluhan -> selesai, status kamar dihitung ulang. */
    void selesaikan(Perbaikan perbaikan) throws SQLException;
}
