package kos.dao;
 
import java.sql.SQLException;
 
import kos.model.TipeKamar;
 
/** DAO untuk tabel tipe_kamar. */
public interface TipeKamarDao extends Dao<TipeKamar, Integer> {
 
    /** true jika nama tipe sudah dipakai tipe lain (kecualiId diabaikan, 0 = tidak ada). */
    boolean isNamaDipakai(String namaTipe, int kecualiId) throws SQLException;
}
 