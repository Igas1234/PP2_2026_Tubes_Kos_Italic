package kos;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

import kos.controller.KeluhanController;
import kos.controller.PerbaikanController;
import kos.controller.SewaController;
import kos.controller.ValidasiException;
import kos.model.Keluhan;
import kos.model.Perbaikan;
import kos.model.Sewa;
import kos.util.Koneksi;

/** Tes backend Perbaikan. Data yang dibuat tes ini dihapus lagi di akhir. */
public class PerbaikanBackendTest {

    private static int gagal = 0;

    private interface Aksi {
        void jalankan() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== TEST BACKEND PERBAIKAN ===");
        KeluhanController keluhanController = new KeluhanController();
        PerbaikanController controller = new PerbaikanController();

        // Cari sewa aktif yang kamarnya sedang tidak diperbaiki.
        Sewa sewa = null;
        for (Sewa s : new SewaController().sewaAktif()) {
            if ("terisi".equals(statusKamar(s.getIdKamar()))) {
                sewa = s;
                break;
            }
        }
        int idPetugas = angka("SELECT MIN(id_pengguna) FROM pengguna WHERE aktif = 1");
        if (sewa == null || idPetugas == 0) {
            System.out.println("Butuh sewa aktif di kamar 'terisi' dan pengguna aktif. Tes dihentikan.");
            return;
        }
        int idKamar = sewa.getIdKamar();
        LocalDate hariIni = LocalDate.now();

        Keluhan keluhan = new Keluhan();
        keluhan.setIdSewa(sewa.getIdSewa());
        keluhan.setTanggalLapor(hariIni);
        keluhan.setDeskripsi("Tes: pintu rusak");
        keluhanController.tambah(keluhan);
        int idKeluhan = keluhan.getIdKeluhan();

        try {
            tolak("mulai sebelum tanggal lapor",
                    () -> controller.mulai(idKeluhan, hariIni.minusDays(1), "cek", idPetugas));
            tolak("mulai di masa depan",
                    () -> controller.mulai(idKeluhan, hariIni.plusDays(1), "cek", idPetugas));

            Perbaikan p = controller.mulai(idKeluhan, hariIni, "Cek engsel", idPetugas);
            cek("mulai: ID terisi", p.getIdPerbaikan() > 0);
            cek("mulai: keluhan diproses", "diproses".equals(statusKeluhan(idKeluhan)));
            cek("mulai: kamar perbaikan", "perbaikan".equals(statusKamar(idKamar)));
            tolak("mulai dobel", () -> controller.mulai(idKeluhan, hariIni, "cek", idPetugas));
            tolak("biaya kosong", () -> controller.selesaikan(p.getIdPerbaikan(), hariIni, "", null));
            tolak("biaya negatif",
                    () -> controller.selesaikan(p.getIdPerbaikan(), hariIni, "", new BigDecimal("-1")));

            controller.selesaikan(p.getIdPerbaikan(), hariIni, "Ganti engsel", new BigDecimal("50000"));
            Perbaikan hasil = controller.perbaikanUntukKeluhan(idKeluhan).get(0);
            cek("selesai: data tersimpan", hasil.isSelesai() && "Ganti engsel".equals(hasil.getTindakan())
                    && hasil.getBiaya().compareTo(new BigDecimal("50000")) == 0);
            cek("selesai: keluhan selesai", "selesai".equals(statusKeluhan(idKeluhan)));
            cek("selesai: kamar kembali terisi", "terisi".equals(statusKamar(idKamar)));
            tolak("selesaikan dua kali",
                    () -> controller.selesaikan(p.getIdPerbaikan(), hariIni, "", BigDecimal.ZERO));
        } finally {
            jalankan("DELETE FROM perbaikan WHERE id_keluhan = ?", idKeluhan);
            jalankan("DELETE FROM keluhan WHERE id_keluhan = ?", idKeluhan);
            jalankan("UPDATE kamar SET status = 'terisi' WHERE id_kamar = ?", idKamar);
        }
        System.out.println(gagal == 0 ? "\nSEMUA TES LULUS" : "\nADA " + gagal + " TES GAGAL");
    }

    private static String statusKamar(int id) throws SQLException {
        return teks("SELECT status FROM kamar WHERE id_kamar = ?", id);
    }

    private static String statusKeluhan(int id) throws SQLException {
        return teks("SELECT status FROM keluhan WHERE id_keluhan = ?", id);
    }

    private static int angka(String sql) throws SQLException {
        String hasil = teks(sql);
        return hasil == null ? 0 : Integer.parseInt(hasil);
    }

    private static String teks(String sql, Object... args) throws SQLException {
        try (Connection c = Koneksi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static void jalankan(String sql, int id) throws SQLException {
        try (Connection c = Koneksi.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private static void cek(String nama, boolean lulus) {
        System.out.println((lulus ? "[LULUS] " : "[GAGAL] ") + nama);
        if (!lulus) {
            gagal++;
        }
    }

    private static void tolak(String nama, Aksi aksi) throws Exception {
        try {
            aksi.jalankan();
            cek("ditolak: " + nama, false);
        } catch (ValidasiException e) {
            cek("ditolak: " + nama + " -> " + e.getMessage(), true);
        }
    }
}