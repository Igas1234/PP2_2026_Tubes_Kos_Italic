package kos.controller;

import java.sql.SQLException;
import java.util.List;

import kos.dao.KamarDao;
import kos.dao.impl.KamarDaoImpl;
import kos.model.Kamar;

/**
 * Aturan bisnis data kamar. Tidak ada SQL di sini: akses data lewat {@link KamarDao}.
 *
 * Aturan yang dijaga:
 * <ul>
 *   <li>Nomor kamar tidak boleh dobel.</li>
 *   <li>Kamar baru selalu berstatus 'kosong'.</li>
 *   <li>Status 'terisi' hanya diatur oleh proses Sewa, bukan diubah manual.</li>
 *   <li>Kamar yang masih punya sewa aktif tidak boleh diubah statusnya.</li>
 * </ul>
 */
public class KamarController {

    private final KamarDao kamarDao;

    public KamarController() {
        this(new KamarDaoImpl());
    }

    public KamarController(KamarDao kamarDao) {
        this.kamarDao = kamarDao;
    }

    public List<Kamar> semuaKamar() throws SQLException {
        return kamarDao.findAll();
    }

    /**
     * @param kataKunci potongan nomor kamar, boleh kosong
     * @param status    "kosong"/"terisi"/"perbaikan", atau null/"Semua" untuk semua status
     */
    public List<Kamar> cari(String kataKunci, String status) throws ValidasiException, SQLException {
        String filter = (status == null || status.isBlank() || "Semua".equalsIgnoreCase(status)) ? null : status;
        if (filter != null && !Kamar.isStatusValid(filter)) {
            throw new ValidasiException("Status kamar tidak dikenal: " + status);
        }
        return kamarDao.cariByNomorAtauStatus(kataKunci, filter);
    }

    public Kamar tambah(Kamar kamar) throws ValidasiException, SQLException {
        periksaWajib(kamar);
        if (kamarDao.isNomorDipakai(kamar.getNomorKamar(), 0)) {
            throw new ValidasiException("Nomor kamar " + kamar.getNomorKamar() + " sudah dipakai.");
        }
        kamar.setStatus(Kamar.STATUS_KOSONG);
        return kamarDao.insert(kamar);
    }

    public void ubah(Kamar kamar) throws ValidasiException, SQLException {
        periksaWajib(kamar);
        Kamar lama = kamarDao.findById(kamar.getIdKamar())
                .orElseThrow(() -> new ValidasiException("Kamar tidak ditemukan (mungkin sudah dihapus)."));

        if (kamarDao.isNomorDipakai(kamar.getNomorKamar(), kamar.getIdKamar())) {
            throw new ValidasiException("Nomor kamar " + kamar.getNomorKamar() + " sudah dipakai kamar lain.");
        }
        boolean statusBerubah = !lama.getStatus().equals(kamar.getStatus());
        if (statusBerubah) {
            if (Kamar.STATUS_TERISI.equals(kamar.getStatus())) {
                throw new ValidasiException("Status 'terisi' hanya bisa diatur lewat proses Sewa.");
            }
            if (kamarDao.punyaSewaAktif(kamar.getIdKamar())) {
                throw new ValidasiException("Kamar masih punya sewa aktif; selesaikan sewanya dulu.");
            }
            if (kamarDao.punyaPerbaikanBerjalan(kamar.getIdKamar())) {
                 throw new ValidasiException("Kamar masih dalam perbaikan; selesaikan perbaikannya dulu.");
            }
        }
        kamarDao.update(kamar);
    }

    private void periksaWajib(Kamar kamar) throws ValidasiException {
        if (kamar == null) {
            throw new ValidasiException("Data kamar kosong.");
        }
        if (kamar.getNomorKamar() == null) {
            throw new ValidasiException("Nomor kamar wajib diisi.");
        }
        if (kamar.getIdTipe() <= 0) {
            throw new ValidasiException("Tipe kamar wajib dipilih.");
        }
    }
}
