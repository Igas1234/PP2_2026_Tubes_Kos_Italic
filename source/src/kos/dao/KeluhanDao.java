package kos.dao;

import java.sql.SQLException;
import java.util.List;

import kos.model.Keluhan;

/** DAO untuk tabel keluhan. */
public interface KeluhanDao extends Dao<Keluhan, Integer> {

    /** null = semua status; urut tanggal lapor terbaru. */
    List<Keluhan> cariByStatus(String status) throws SQLException;
}
