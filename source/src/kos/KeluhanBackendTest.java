package kos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.List;

import kos.controller.KeluhanController;
import kos.controller.SewaController;
import kos.controller.ValidasiException;
import kos.model.Keluhan;
import kos.model.Sewa;
import kos.util.Koneksi;

/** Tes backend Keluhan. Data yang dibuat tes ini dihapus lagi di akhir. */
public class KeluhanBackendTest {

    private static final KeluhanController controller = new KeluhanController();
    private static int gagal = 0;

    private interface Aksi {
        void jalankan() throws Exception;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== TEST BACKEND KELUHAN ===");
        List<Keluhan> awal = controller.cari("Semua");
        for (Keluhan k : awal) {
            System.out.println(k.getTanggalLapor() + " | " + k.getNomorKamar() + " | "
                    + k.getNamaPenghuni() + " | " + k.getStatus() + " | " + k.getDeskripsi());
        }

        List<Sewa> aktif = new SewaController().sewaAktif();
        if (aktif.isEmpty()) {
            System.out.println("Tidak ada sewa aktif, tes dihentikan.");
            return;
        }
        Sewa sewa = aktif.get(0);

        Keluhan baru = buat(sewa.getIdSewa(), LocalDate.now(), "Tes: kran bocor");
        try {
            controller.tambah(baru);
            cek("tambah: ID terisi", baru.getIdKeluhan() > 0);
            cek("tambah: jumlah bertambah 1", controller.cari(null).size() == awal.size() + 1);

            baru.setDeskripsi("Tes: kran bocor parah");
            baru.setPrioritas("tinggi");
            controller.ubah(baru);
            Keluhan hasil = controller.cari("baru").stream()
                    .filter(k -> k.getIdKeluhan() == baru.getIdKeluhan())
                    .findFirst().orElse(null);
            cek("ubah: tersimpan", hasil != null && "tinggi".equals(hasil.getPrioritas())
                    && hasil.getDeskripsi().endsWith("parah"));

            tolak("tanggal di masa depan", () -> controller.tambah(
                    buat(sewa.getIdSewa(), LocalDate.now().plusDays(1), "x")));
            tolak("tanggal sebelum mulai sewa", () -> controller.tambah(
                    buat(sewa.getIdSewa(), sewa.getTanggalMulai().minusDays(1), "x")));
            tolak("sewa tidak ada", () -> controller.tambah(buat(999999, LocalDate.now(), "x")));
            tolak("status filter salah", () -> controller.cari("batal"));
        } finally {
            if (baru.getIdKeluhan() > 0) {
                try (Connection c = Koneksi.getConnection();
                     PreparedStatement ps = c.prepareStatement("DELETE FROM keluhan WHERE id_keluhan = ?")) {
                    ps.setInt(1, baru.getIdKeluhan());
                    ps.executeUpdate();
                }
            }
        }
        System.out.println(gagal == 0 ? "\nSEMUA TES LULUS" : "\nADA " + gagal + " TES GAGAL");
    }

    private static Keluhan buat(int idSewa, LocalDate tanggal, String deskripsi) {
        Keluhan k = new Keluhan();
        k.setIdSewa(idSewa);
        k.setTanggalLapor(tanggal);
        k.setDeskripsi(deskripsi);
        return k;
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