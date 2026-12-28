package kos.controller;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import kos.dao.LaporanDao;
import kos.dao.impl.LaporanDaoImpl;
import kos.report.BarisPendapatan;
import kos.report.BarisTunggakan;

/** Validasi parameter laporan tunggakan dan pendapatan. Tidak ada SQL di sini. */
public class LaporanController {

    private final LaporanDao laporanDao;

    public LaporanController() {
        this(new LaporanDaoImpl());
    }

    public LaporanController(LaporanDao laporanDao) {
        this.laporanDao = laporanDao;
    }

    /** Tunggakan pada bulan tertentu (tagihan berstatus belum_lunas atau cicil). */
    public List<BarisTunggakan> laporanTunggakan(int tahun, int bulan) throws ValidasiException, SQLException {
        if (bulan < 1 || bulan > 12) {
            throw new ValidasiException("Bulan harus 1 sampai 12.");
        }
        if (tahun < 2000 || tahun > 2100) {
            throw new ValidasiException("Tahun harus 2000 sampai 2100.");
        }
        return laporanDao.laporanTunggakan(LocalDate.of(tahun, bulan, 1));
    }

    /** Pendapatan per tipe kamar dari uang yang diterima pada rentang tanggal (inklusif). */
    public List<BarisPendapatan> laporanPendapatan(LocalDate dari, LocalDate sampai)
            throws ValidasiException, SQLException {
        if (dari == null || sampai == null) {
            throw new ValidasiException("Tanggal dari dan sampai wajib diisi.");
        }
        if (dari.isAfter(sampai)) {
            throw new ValidasiException("Tanggal dari tidak boleh setelah tanggal sampai.");
        }
        return laporanDao.laporanPendapatan(dari, sampai);
    }

    /** Jumlah seluruh sisa pada laporan tunggakan (untuk baris total di layar/Dashboard). */
    public static BigDecimal totalSisa(List<BarisTunggakan> baris) {
        BigDecimal total = BigDecimal.ZERO;
        for (BarisTunggakan b : baris) {
            total = total.add(b.getSisa());
        }
        return total;
    }

    /** Jumlah seluruh pendapatan pada laporan pendapatan. */
    public static BigDecimal totalPendapatan(List<BarisPendapatan> baris) {
        BigDecimal total = BigDecimal.ZERO;
        for (BarisPendapatan b : baris) {
            total = total.add(b.getPendapatan());
        }
        return total;
    }
}