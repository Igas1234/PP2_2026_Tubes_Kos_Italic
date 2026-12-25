package kos.controller;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import kos.dao.DetailTagihanDao;
import kos.dao.TagihanDao;
import kos.dao.impl.DetailTagihanDaoImpl;
import kos.dao.impl.TagihanDaoImpl;
import kos.model.Biaya;
import kos.model.BiayaSewa;
import kos.model.BiayaTambahan;
import kos.model.Dendaable;
import kos.model.DetailTagihan;
import kos.model.Sewa;
import kos.model.Tagihan;

/**
 * Aturan bisnis penerbitan dan pencarian tagihan. Tidak ada SQL di sini.
 *
 * Aturan yang dijaga:
 * <ul>
 *   <li>Hanya sewa aktif yang boleh ditagih (combo sewa memakai SewaController.sewaAktif()).</li>
 *   <li>Periode dinormalkan ke tanggal 1; satu sewa hanya satu tagihan per periode.</li>
 *   <li>Baris sewa = harga_sewa di tabel sewa (bukan harga tipe kamar saat ini).</li>
 *   <li>Header dan detail disimpan dalam satu transaksi; total = SUM detail.</li>
 *   <li>Tanggal terbit = hari ini; jatuh tempo default tanggal 10 bulan periode dan tidak boleh sebelum tanggal terbit.</li>
 * </ul>
 */
public class TagihanController {

    private static final int TANGGAL_JATUH_TEMPO_DEFAULT = 10;

    private final TagihanDao tagihanDao;
    private final DetailTagihanDao detailTagihanDao;

    public TagihanController() {
        this(new TagihanDaoImpl(), new DetailTagihanDaoImpl());
    }

    public TagihanController(TagihanDao tagihanDao, DetailTagihanDao detailTagihanDao) {
        this.tagihanDao = tagihanDao;
        this.detailTagihanDao = detailTagihanDao;
    }

    /**
     * @param tahun  tahun periode (0 = semua tahun, hanya jika bulan juga 0)
     * @param bulan  1-12, atau 0 = semua bulan pada tahun itu
     * @param status belum_lunas/cicil/lunas, atau null/"Semua"
     */
    public List<Tagihan> cari(int tahun, int bulan, String status) throws ValidasiException, SQLException {
        if (bulan < 0 || bulan > 12) {
            throw new ValidasiException("Bulan harus 1 sampai 12 (atau Semua).");
        }
        if (tahun == 0 && bulan != 0) {
            throw new ValidasiException("Tahun wajib diisi jika bulan dipilih.");
        }
        if (tahun != 0 && (tahun < 2000 || tahun > 2100)) {
            throw new ValidasiException("Tahun harus 2000 sampai 2100.");
        }
        String filter = (status == null || status.isBlank() || "Semua".equalsIgnoreCase(status)) ? null : status;
        if (filter != null && !Tagihan.STATUS_BELUM_LUNAS.equals(filter)
                && !Tagihan.STATUS_CICIL.equals(filter) && !Tagihan.STATUS_LUNAS.equals(filter)) {
            throw new ValidasiException("Status tagihan tidak dikenal: " + status);
        }
        return tagihanDao.cari(tahun, bulan, filter);
    }

    /** Dipakai combo tagihan di halaman Pembayaran. */
    public List<Tagihan> tagihanBelumLunas() throws SQLException {
        return tagihanDao.findBelumLunas();
    }

    public List<DetailTagihan> detailTagihan(int idTagihan) throws SQLException {
        return detailTagihanDao.findByTagihan(idTagihan);
    }

    /**
     * Menerbitkan satu tagihan.
     *
     * @param jatuhTempo     boleh null (default tanggal 10 bulan periode); minimal hari ini
     * @param biayaTambahan  boleh null/kosong (listrik, air, laundry, lainnya)
     */
    public Tagihan terbitkan(int idSewa, LocalDate periode, LocalDate jatuhTempo,
            List<BiayaTambahan> biayaTambahan) throws ValidasiException, SQLException {
        if (periode == null) {
            throw new ValidasiException("Periode tagihan wajib diisi.");
        }
        LocalDate periodeNormal = periode.withDayOfMonth(1);

        Sewa sewa = tagihanDao.findSewa(idSewa)
                .orElseThrow(() -> new ValidasiException("Sewa tidak ditemukan."));
        if (!sewa.isAktif()) {
            throw new ValidasiException("Sewa sudah selesai; hanya sewa aktif yang bisa ditagih.");
        }
        if (periodeNormal.isBefore(sewa.getTanggalMulai().withDayOfMonth(1))) {
            throw new ValidasiException("Periode tagihan sebelum tanggal mulai sewa.");
        }
        if (tagihanDao.adaTagihan(idSewa, periodeNormal)) {
            throw new ValidasiException("Sewa ini sudah punya tagihan untuk periode tersebut.");
        }

        // Tanggal terbit = hari ini; jatuh tempo tidak boleh sebelum tanggal terbit.
        LocalDate tanggalTerbit = LocalDate.now();
        LocalDate tempo = jatuhTempoAtauDefault(periodeNormal, jatuhTempo);
        periksaJatuhTempo(tempo, tanggalTerbit);
        String nomorKamar = tagihanDao.findNomorKamar(idSewa).orElse("-");

        // Polimorfisme: BiayaSewa dan BiayaTambahan diperlakukan sebagai Biaya.
        List<Biaya> daftarBiaya = new ArrayList<>();
        daftarBiaya.add(new BiayaSewa("Sewa kamar " + nomorKamar, sewa.getHargaSewa(), tempo));
        if (biayaTambahan != null) {
            daftarBiaya.addAll(biayaTambahan);
        }
        List<DetailTagihan> daftarDetail = new ArrayList<>();
        for (Biaya b : daftarBiaya) {
            daftarDetail.add(b.toDetailTagihan());
        }

        Tagihan t = new Tagihan();
        t.setIdSewa(idSewa);
        t.setPeriode(periodeNormal);
        t.setTanggalTerbit(tanggalTerbit);
        t.setJatuhTempo(tempo);
        t.setTotal(Biaya.totalDari(daftarBiaya));
        try {
            return tagihanDao.insertDenganDetail(t, daftarDetail);
        } catch (SQLIntegrityConstraintViolationException e) {
            // Pengaman terakhir: UNIQUE (id_sewa, periode) di database.
            throw new ValidasiException("Sewa ini sudah punya tagihan untuk periode tersebut.");
        }
    }

    /**
     * Menerbitkan tagihan untuk SEMUA sewa aktif yang belum ditagih pada periode itu
     * (hanya baris sewa, tanpa biaya tambahan).
     *
     * @return jumlah tagihan yang berhasil diterbitkan
     */
    public int terbitkanSemua(LocalDate periode, LocalDate jatuhTempo) throws ValidasiException, SQLException {
        if (periode == null) {
            throw new ValidasiException("Periode tagihan wajib diisi.");
        }
        LocalDate periodeNormal = periode.withDayOfMonth(1);
        // Dicek sekali di awal supaya tidak semua sewa diam-diam dilewati karena jatuh tempo salah.
        periksaJatuhTempo(jatuhTempoAtauDefault(periodeNormal, jatuhTempo), LocalDate.now());
        int jumlah = 0;
        for (int idSewa : tagihanDao.findIdSewaAktifTanpaTagihan(periodeNormal)) {
            try {
                terbitkan(idSewa, periodeNormal, jatuhTempo, null);
                jumlah++;
            } catch (ValidasiException e) {
                // Sewa yang tidak memenuhi syarat (misalnya mulai setelah periode) dilewati.
            }
        }
        return jumlah;
    }

    /**
     * Y-04: menerapkan denda Rp50.000 (Dendaable.DENDA_TETAP) ke tagihan yang lewat
     * jatuh tempo pada tanggal acuan, belum lunas, dan belum punya baris denda.
     * Aman diklik dua kali: tagihan yang sudah didenda dilewati.
     *
     * @param tanggalAcuan null = hari ini
     * @return jumlah tagihan yang dikenai denda
     */
    public int terapkanDenda(LocalDate tanggalAcuan) throws SQLException {
        LocalDate acuan = (tanggalAcuan != null) ? tanggalAcuan : LocalDate.now();
        return tagihanDao.tambahDendaJatuhTempo(acuan, Dendaable.DENDA_TETAP);
    }

    private static LocalDate jatuhTempoAtauDefault(LocalDate periodeNormal, LocalDate jatuhTempo) {
        return (jatuhTempo != null) ? jatuhTempo : periodeNormal.withDayOfMonth(TANGGAL_JATUH_TEMPO_DEFAULT);
    }

    private static void periksaJatuhTempo(LocalDate tempo, LocalDate tanggalTerbit) throws ValidasiException {
        if (tempo.isBefore(tanggalTerbit)) {
            throw new ValidasiException("Jatuh tempo (" + tempo + ") tidak boleh sebelum tanggal terbit ("
                    + tanggalTerbit + ").");
        }
    }
}