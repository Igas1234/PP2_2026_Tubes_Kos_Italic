package kos.controller;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import kos.dao.KeluhanDao;
import kos.dao.SewaDao;
import kos.dao.impl.KeluhanDaoImpl;
import kos.dao.impl.SewaDaoImpl;
import kos.model.Keluhan;
import kos.model.Sewa;

public class KeluhanController {

    private final KeluhanDao keluhanDao;
    private final SewaDao sewaDao;

    public KeluhanController() {
        this(new KeluhanDaoImpl(), new SewaDaoImpl());
    }

    public KeluhanController(KeluhanDao keluhanDao, SewaDao sewaDao) {
        this.keluhanDao = keluhanDao;
        this.sewaDao = sewaDao;
    }

    /** @param status baru/diproses/selesai, atau null/"Semua" */
    public List<Keluhan> cari(String status) throws ValidasiException, SQLException {
        if (status == null || status.isBlank() || "Semua".equalsIgnoreCase(status)) {
            return keluhanDao.cariByStatus(null);
        }
        if (!Keluhan.STATUS_BARU.equals(status) && !Keluhan.STATUS_DIPROSES.equals(status)
                && !Keluhan.STATUS_SELESAI.equals(status)) {
            throw new ValidasiException("Status keluhan tidak dikenal: " + status);
        }
        return keluhanDao.cariByStatus(status);
    }

    public Keluhan tambah(Keluhan keluhan) throws ValidasiException, SQLException {
        if (keluhan == null) {
            throw new ValidasiException("Data keluhan tidak boleh kosong.");
        }
        Sewa sewa = sewaDao.findById(keluhan.getIdSewa())
                .orElseThrow(() -> new ValidasiException("Sewa (pelapor) wajib dipilih."));
        if (!sewa.isAktif()) {
            throw new ValidasiException("Sewa sudah selesai; keluhan hanya untuk sewa aktif.");
        }
        LocalDate tanggal = keluhan.getTanggalLapor();
        if (tanggal == null) {
            throw new ValidasiException("Tanggal lapor wajib diisi.");
        }
        if (tanggal.isAfter(LocalDate.now())) {
            throw new ValidasiException("Tanggal lapor tidak boleh di masa depan.");
        }
        if (tanggal.isBefore(sewa.getTanggalMulai())) {
            throw new ValidasiException("Tanggal lapor tidak boleh sebelum tanggal mulai sewa.");
        }
        periksaDeskripsi(keluhan);
        keluhan.setStatus(Keluhan.STATUS_BARU);
        return keluhanDao.insert(keluhan);
    }

    /** Hanya deskripsi dan prioritas yang disimpan. */
    public void ubah(Keluhan keluhan) throws ValidasiException, SQLException {
        if (keluhan == null) {
            throw new ValidasiException("Data keluhan tidak boleh kosong.");
        }
        Keluhan lama = keluhanDao.findById(keluhan.getIdKeluhan())
                .orElseThrow(() -> new ValidasiException("Keluhan tidak ditemukan."));
        periksaDeskripsi(keluhan);
        if (!Keluhan.STATUS_BARU.equals(lama.getStatus()) || !keluhanDao.update(keluhan)) {
            throw new ValidasiException("Hanya keluhan berstatus baru yang bisa diubah.");
        }
    }

    private static void periksaDeskripsi(Keluhan keluhan) throws ValidasiException {
        if (keluhan.getDeskripsi() == null) {
            throw new ValidasiException("Deskripsi keluhan wajib diisi.");
        }
    }
}
