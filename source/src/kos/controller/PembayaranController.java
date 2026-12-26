package kos.controller;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import kos.dao.PembayaranDao;
import kos.dao.TagihanDao;
import kos.dao.impl.PembayaranDaoImpl;
import kos.dao.impl.TagihanDaoImpl;
import kos.model.Pembayaran;
import kos.model.Tagihan;

/**
 * Aturan bisnis pembayaran tagihan (boleh dicicil). Tidak ada SQL di sini.
 *
 * Aturan yang dijaga:
 * <ul>
 *   <li>Tagihan harus ada dan belum lunas.</li>
 *   <li>Jumlah bayar lebih dari 0 dan tidak melebihi sisa tagihan.</li>
 *   <li>Tanggal bayar tidak di masa depan dan tidak sebelum tanggal terbit tagihan.</li>
 *   <li>Insert pembayaran dan perubahan status tagihan terjadi dalam satu transaksi (di DAO).</li>
 *   <li>Pembayaran yang sudah tersimpan tidak bisa diubah atau dihapus.</li>
 * </ul>
 */
public class PembayaranController {

    private final PembayaranDao pembayaranDao;
    private final TagihanDao tagihanDao;

    public PembayaranController() {
        this(new PembayaranDaoImpl(), new TagihanDaoImpl());
    }

    public PembayaranController(PembayaranDao pembayaranDao, TagihanDao tagihanDao) {
        this.pembayaranDao = pembayaranDao;
        this.tagihanDao = tagihanDao;
    }

    /** Daftar pembayaran pada rentang tanggal (inklusif). dari/sampai null = tanpa batas. */
    public List<Pembayaran> cari(LocalDate dari, LocalDate sampai) throws ValidasiException, SQLException {
        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            throw new ValidasiException("Tanggal dari tidak boleh setelah tanggal sampai.");
        }
        return pembayaranDao.cari(dari, sampai);
    }

    /** Riwayat cicilan satu tagihan. */
    public List<Pembayaran> riwayatTagihan(int idTagihan) throws SQLException {
        return pembayaranDao.findByTagihan(idTagihan);
    }

    /** Sisa yang masih harus dibayar = total tagihan - total yang sudah dibayar. */
    public BigDecimal sisaTagihan(int idTagihan) throws ValidasiException, SQLException {
        Tagihan tagihan = ambilTagihan(idTagihan);
        return tagihan.getTotal().subtract(pembayaranDao.totalDibayar(idTagihan));
    }

    /**
     * Mencatat pembayaran. Nomor BYR dibuat otomatis oleh DAO.
     *
     * @return pembayaran yang sudah tersimpan (berisi id dan nomor)
     */
    public Pembayaran bayar(Pembayaran pembayaran) throws ValidasiException, SQLException {
        if (pembayaran == null) {
            throw new ValidasiException("Data pembayaran kosong.");
        }
        Tagihan tagihan = ambilTagihan(pembayaran.getIdTagihan());
        if (Tagihan.STATUS_LUNAS.equals(tagihan.getStatus())) {
            throw new ValidasiException("Tagihan " + tagihan.getNoTagihan() + " sudah lunas.");
        }

        BigDecimal jumlah = pembayaran.getJumlahBayar();
        if (jumlah == null || jumlah.signum() <= 0) {
            throw new ValidasiException("Jumlah bayar harus lebih dari 0.");
        }
        BigDecimal sisa = tagihan.getTotal().subtract(pembayaranDao.totalDibayar(tagihan.getIdTagihan()));
        if (jumlah.compareTo(sisa) > 0) {
            throw new ValidasiException("Jumlah bayar melebihi sisa tagihan (sisa Rp" + sisa.toPlainString() + ").");
        }

        LocalDate tanggal = pembayaran.getTanggalBayar();
        if (tanggal == null) {
            throw new ValidasiException("Tanggal bayar wajib diisi.");
        }
        if (tanggal.isAfter(LocalDate.now())) {
            throw new ValidasiException("Tanggal bayar tidak boleh di masa depan.");
        }
        if (tagihan.getTanggalTerbit() != null && tanggal.isBefore(tagihan.getTanggalTerbit())) {
            throw new ValidasiException("Tanggal bayar tidak boleh sebelum tanggal terbit tagihan ("
                    + tagihan.getTanggalTerbit() + ").");
        }
        if (pembayaran.getKeterangan() != null && pembayaran.getKeterangan().length() > 255) {
            throw new ValidasiException("Keterangan maksimal 255 karakter.");
        }
        if (pembayaran.getIdPengguna() <= 0) {
            throw new ValidasiException("Petugas penerima wajib diisi.");
        }

        try {
            return pembayaranDao.insertDanPerbaruiStatus(pembayaran);
        } catch (IllegalStateException e) {
            // Pemeriksaan ulang di dalam transaksi gagal (misalnya ada pembayaran lain yang masuk duluan).
            throw new ValidasiException(e.getMessage());
        }
    }

    private Tagihan ambilTagihan(int idTagihan) throws ValidasiException, SQLException {
        Optional<Tagihan> tagihan = tagihanDao.findById(idTagihan);
        if (tagihan.isEmpty()) {
            throw new ValidasiException("Tagihan tidak ditemukan.");
        }
        return tagihan.get();
    }
}