package kos.dao;
 
import java.sql.SQLException;
import java.util.List;
 
import kos.model.DetailTagihan;
 
/** DAO untuk tabel detail_tagihan (rincian sebuah tagihan). */
public interface DetailTagihanDao extends Dao<DetailTagihan, Integer> {
 
    /** Semua baris rincian milik satu tagihan, urut id_detail. */
    List<DetailTagihan> findByTagihan(int idTagihan) throws SQLException;
}
 