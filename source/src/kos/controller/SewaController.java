package kos.controller;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import kos.dao.SewaDao;
import kos.dao.impl.SewaDaoImpl;
import kos.model.Sewa;

public class SewaController {
    private final SewaDao dao = new SewaDaoImpl();

    public List<Sewa> cari(String kataKunci, String status) throws SQLException {
        return dao.cari(kataKunci, status);
    }

    public List<Sewa> sewaAktif() throws SQLException {
        return dao.findAktif();
    }

    public void checkIn(int idPenghuni, int idKamar, LocalDate tanggalMulai, int idPengguna) throws SQLException {
        if (idPenghuni <= 0 || idKamar <= 0 || idPengguna <= 0 || tanggalMulai == null) {
            throw new IllegalArgumentException("Penghuni, kamar, pengguna, dan tanggal mulai wajib diisi");
        }
        dao.checkIn(idPenghuni, idKamar, tanggalMulai, idPengguna);
    }

    public void checkOut(int idSewa, LocalDate tanggalSelesai) throws SQLException {
        if (idSewa <= 0 || tanggalSelesai == null) {
            throw new IllegalArgumentException("Sewa dan tanggal selesai wajib diisi");
        }
        dao.checkOut(idSewa, tanggalSelesai);
    }
}