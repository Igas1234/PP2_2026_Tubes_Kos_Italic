
package kos.controller;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import kos.dao.PenghuniDao;
import kos.dao.impl.PenghuniDaoImpl;
import kos.model.Penghuni;

/**
 * Controller untuk mengelola data penghuni.
 * Validasi bisnis dilakukan di sini, SQL berada di DAO.
 */
public class PenghuniController {

    private final PenghuniDao penghuniDao;

    public PenghuniController() {
        this(new PenghuniDaoImpl());
    }

    public PenghuniController(PenghuniDao penghuniDao) {
        this.penghuniDao = penghuniDao;
    }

    /** Mengambil seluruh data penghuni. */
    public List<Penghuni> semuaPenghuni() throws SQLException {
        return penghuniDao.findAll();
    }

    /** Mencari penghuni berdasarkan kata kunci. */
    public List<Penghuni> cari(String kataKunci)
            throws SQLException {

        return penghuniDao.cari(kataKunci);
    }

    /** Mengambil penghuni yang tidak mempunyai sewa aktif. */
    public List<Penghuni> penghuniTanpaSewaAktif()
            throws SQLException {

        return penghuniDao.findTanpaSewaAktif();
    }

    /** Menambahkan penghuni baru. */
    public Penghuni tambah(Penghuni penghuni)
            throws ValidasiException, SQLException {

        periksaWajib(penghuni);

        // Jika tanggal belum diisi, gunakan hari ini.
        if (penghuni.getTanggalDaftar() == null) {
            penghuni.setTanggalDaftar(LocalDate.now());
        }

        periksaTanggal(penghuni.getTanggalDaftar());

        // ID 0 berarti data baru.
        if (penghuniDao.isNikDipakai(
                penghuni.getNik(), 0)) {

            throw new ValidasiException(
                    "NIK " + penghuni.getNik()
                    + " sudah terdaftar.");
        }

        if (penghuni.getEmail() != null
                && penghuniDao.isEmailDipakai(
                        penghuni.getEmail(), 0)) {

            throw new ValidasiException(
                    "Email " + penghuni.getEmail()
                    + " sudah digunakan.");
        }

        return penghuniDao.insert(penghuni);
    }

    /** Mengubah data penghuni yang sudah ada. */
    public void ubah(Penghuni penghuni)
            throws ValidasiException, SQLException {

        periksaWajib(penghuni);

        if (penghuni.getIdPenghuni() <= 0) {
            throw new ValidasiException(
                    "ID penghuni tidak valid.");
        }

        if (penghuni.getTanggalDaftar() == null) {
            throw new ValidasiException(
                    "Tanggal daftar wajib diisi.");
        }

        periksaTanggal(penghuni.getTanggalDaftar());

        // Pastikan penghuni benar-benar ada.
        Penghuni lama = penghuniDao
                .findById(penghuni.getIdPenghuni())
                .orElseThrow(() ->
                        new ValidasiException(
                                "Penghuni tidak ditemukan."));

        // Periksa NIK, kecuali milik penghuni yang sedang diubah.
        if (penghuniDao.isNikDipakai(
                penghuni.getNik(),
                penghuni.getIdPenghuni())) {

            throw new ValidasiException(
                    "NIK sudah digunakan penghuni lain.");
        }

        // Email NULL tidak perlu diperiksa.
        if (penghuni.getEmail() != null
                && penghuniDao.isEmailDipakai(
                        penghuni.getEmail(),
                        penghuni.getIdPenghuni())) {

            throw new ValidasiException(
                    "Email sudah digunakan penghuni lain.");
        }

        boolean berhasil = penghuniDao.update(penghuni);

        if (!berhasil) {
            throw new ValidasiException(
                    "Data penghuni gagal diperbarui.");
        }
    }

    /** Memeriksa data wajib. */
    private void periksaWajib(Penghuni penghuni)
            throws ValidasiException {

        if (penghuni == null) {
            throw new ValidasiException(
                    "Data penghuni tidak boleh kosong.");
        }

        if (penghuni.getNik() == null
                || !penghuni.getNik().matches("\\d{16}")) {

            throw new ValidasiException(
                    "NIK harus terdiri dari 16 digit angka.");
        }

        if (penghuni.getNama() == null
                || penghuni.getNama().isBlank()) {

            throw new ValidasiException(
                    "Nama penghuni wajib diisi.");
        }

        if (penghuni.getNoHp() == null
                || penghuni.getNoHp().isBlank()) {

            throw new ValidasiException(
                    "Nomor HP wajib diisi.");
        }
    }

    /** Tanggal daftar tidak boleh di masa depan. */
    private void periksaTanggal(LocalDate tanggal)
            throws ValidasiException {

        if (tanggal == null) {
            throw new ValidasiException(
                    "Tanggal daftar wajib diisi.");
        }

        if (tanggal.isAfter(LocalDate.now())) {
            throw new ValidasiException(
                    "Tanggal daftar tidak boleh di masa depan.");
        }
    }
}
