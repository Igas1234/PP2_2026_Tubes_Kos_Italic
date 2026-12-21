package kos.controller;
 
import java.sql.SQLException;
import java.util.List;
 
import kos.dao.TipeKamarDao;
import kos.dao.impl.TipeKamarDaoImpl;
import kos.model.TipeKamar;
 
/**
 * Aturan bisnis master tipe kamar (menu khusus admin). Tidak ada SQL di sini.
 *
 * Aturan yang dijaga:
 * <ul>
 *   <li>Nama wajib, maksimal 50 karakter, tidak boleh dobel.</li>
 *   <li>Harga bulanan harus lebih dari 0.</li>
 *   <li>Mengubah harga tipe TIDAK mengubah harga sewa yang sudah ada,
 *       karena sewa.harga_sewa adalah salinan harga saat check-in.</li>
 * </ul>
 */
public class TipeKamarController {
 
    private final TipeKamarDao tipeKamarDao;
 
    public TipeKamarController() {
        this(new TipeKamarDaoImpl());
    }
 
    public TipeKamarController(TipeKamarDao tipeKamarDao) {
        this.tipeKamarDao = tipeKamarDao;
    }
 
    /** Semua tipe, urut nama. Dipakai combo tipe di form Data Kamar. */
    public List<TipeKamar> semuaTipe() throws SQLException {
        return tipeKamarDao.findAll();
    }
 
    public TipeKamar tambah(TipeKamar tipe) throws ValidasiException, SQLException {
        periksaWajib(tipe);
        if (tipeKamarDao.isNamaDipakai(tipe.getNamaTipe(), 0)) {
            throw new ValidasiException("Nama tipe " + tipe.getNamaTipe() + " sudah dipakai.");
        }
        return tipeKamarDao.insert(tipe);
    }
 
    public void ubah(TipeKamar tipe) throws ValidasiException, SQLException {
        periksaWajib(tipe);
        tipeKamarDao.findById(tipe.getIdTipe())
                .orElseThrow(() -> new ValidasiException("Tipe kamar tidak ditemukan (mungkin sudah dihapus)."));
        if (tipeKamarDao.isNamaDipakai(tipe.getNamaTipe(), tipe.getIdTipe())) {
            throw new ValidasiException("Nama tipe " + tipe.getNamaTipe() + " sudah dipakai tipe lain.");
        }
        if (!tipeKamarDao.update(tipe)) {
            throw new ValidasiException("Tidak ada perubahan yang tersimpan. Muat ulang data lalu coba lagi.");
        }
    }
 
    private void periksaWajib(TipeKamar tipe) throws ValidasiException {
        if (tipe == null) {
            throw new ValidasiException("Data tipe kamar kosong.");
        }
        // Panjang dan kekosongan nama sudah dicek di setter TipeKamar; ini pengaman kedua.
        if (tipe.getNamaTipe() == null || tipe.getNamaTipe().isBlank()) {
            throw new ValidasiException("Nama tipe wajib diisi.");
        }
        if (tipe.getNamaTipe().length() > 50) {
            throw new ValidasiException("Nama tipe maksimal 50 karakter.");
        }
        // Model membolehkan 0, tetapi aturan bisnis meminta harga > 0.
        if (tipe.getHargaBulanan() == null || tipe.getHargaBulanan().signum() <= 0) {
            throw new ValidasiException("Harga bulanan harus lebih dari 0.");
        }
    }
}
 