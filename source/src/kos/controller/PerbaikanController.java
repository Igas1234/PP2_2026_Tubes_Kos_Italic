package kos.controller;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import kos.dao.KeluhanDao;
import kos.dao.PerbaikanDao;
import kos.dao.impl.KeluhanDaoImpl;
import kos.dao.impl.PerbaikanDaoImpl;
import kos.model.Keluhan;
import kos.model.Perbaikan;

public class PerbaikanController {

    private final PerbaikanDao perbaikanDao;
    private final KeluhanDao keluhanDao;

    public PerbaikanController() {
        this(new PerbaikanDaoImpl(), new KeluhanDaoImpl());
    }

    public PerbaikanController(PerbaikanDao perbaikanDao, KeluhanDao keluhanDao) {
        this.perbaikanDao = perbaikanDao;
        this.keluhanDao = keluhanDao;
    }

    public List<Perbaikan> perbaikanUntukKeluhan(int idKeluhan) throws SQLException {
        return perbaikanDao.findByKeluhan(idKeluhan);
    }

    public Perbaikan mulai(int idKeluhan, LocalDate tanggalMulai, String tindakan, int idPengguna)
            throws ValidasiException, SQLException {
        Keluhan keluhan = keluhanDao.findById(idKeluhan)
                .orElseThrow(() -> new ValidasiException("Keluhan tidak ditemukan."));
        if (Keluhan.STATUS_SELESAI.equals(keluhan.getStatus())) {
            throw new ValidasiException("Keluhan sudah selesai.");
        }
        if (perbaikanDao.adaPerbaikanBerjalan(idKeluhan)) {
            throw new ValidasiException("Keluhan ini masih punya perbaikan berjalan.");
        }
        periksaTanggal(tanggalMulai, keluhan.getTanggalLapor(), "Tanggal mulai", "tanggal lapor");

        Perbaikan p = new Perbaikan();
        p.setIdKeluhan(idKeluhan);
        p.setIdPengguna(idPengguna);
        p.setTanggalMulai(tanggalMulai);
        p.setTindakan(rapikan(tindakan));
        try {
            return perbaikanDao.mulai(p);
        } catch (IllegalStateException e) {
            // Data berubah oleh petugas lain sesaat sebelum transaksi.
            throw new ValidasiException(e.getMessage());
        }
    }

    public void selesaikan(int idPerbaikan, LocalDate tanggalSelesai, String tindakan, BigDecimal biaya)
            throws ValidasiException, SQLException {
        Perbaikan p = perbaikanDao.findById(idPerbaikan)
                .orElseThrow(() -> new ValidasiException("Perbaikan tidak ditemukan."));
        if (p.isSelesai()) {
            throw new ValidasiException("Perbaikan sudah diselesaikan.");
        }
        periksaTanggal(tanggalSelesai, p.getTanggalMulai(), "Tanggal selesai", "tanggal mulai");
        if (biaya == null || biaya.signum() < 0) {
            throw new ValidasiException("Biaya wajib diisi dan tidak boleh negatif.");
        }
        p.setTanggalSelesai(tanggalSelesai);
        p.setBiaya(biaya);
        // Tindakan kosong = pertahankan catatan saat perbaikan dimulai.
        if (rapikan(tindakan) != null) {
            p.setTindakan(rapikan(tindakan));
        }
        try {
            perbaikanDao.selesaikan(p);
        } catch (IllegalStateException e) {
            throw new ValidasiException(e.getMessage());
        }
    }

    private static void periksaTanggal(LocalDate tanggal, LocalDate batasAwal, String nama, String namaBatas)
            throws ValidasiException {
        if (tanggal == null) {
            throw new ValidasiException(nama + " wajib diisi.");
        }
        if (tanggal.isBefore(batasAwal)) {
            throw new ValidasiException(nama + " tidak boleh sebelum " + namaBatas + ".");
        }
        if (tanggal.isAfter(LocalDate.now())) {
            throw new ValidasiException(nama + " tidak boleh di masa depan.");
        }
    }

    private static String rapikan(String teks) {
        return (teks == null || teks.isBlank()) ? null : teks.trim();
    }
}
