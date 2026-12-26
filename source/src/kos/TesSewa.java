package kos;
import java.time.LocalDate;

import kos.controller.SewaController;
import kos.model.Sewa;

// Jalankan HANYA di database percobaan: program ini mengubah data.
public class TesSewa {
    // ganti dengan ID yang ada: penghuni tanpa sewa aktif, kamar berstatus kosong
    static final int ID_PENGHUNI = 8, ID_KAMAR = 3, ID_PENGGUNA = 1;
    static final SewaController c = new SewaController();

    public static void main(String[] args) throws Exception {
        LocalDate hariIni = LocalDate.now();

        c.checkIn(ID_PENGHUNI, ID_KAMAR, hariIni, ID_PENGGUNA);
        Sewa s = c.sewaAktif().stream()
                .filter(x -> x.getIdPenghuni() == ID_PENGHUNI)
                .findFirst().orElseThrow(() -> new AssertionError("Sewa baru tidak muncul"));
        System.out.println("OK    check-in: " + s + ", harga " + s.getHargaSewa());

        harusGagal("check-in ganda", () -> c.checkIn(ID_PENGHUNI, ID_KAMAR, hariIni, ID_PENGGUNA));
        harusGagal("tanggal selesai sebelum mulai", () -> c.checkOut(s.getIdSewa(), hariIni.minusDays(1)));

        c.checkOut(s.getIdSewa(), hariIni);
        System.out.println("OK    check-out");
        harusGagal("check-out dua kali", () -> c.checkOut(s.getIdSewa(), hariIni));
    }

    interface Aksi { void run() throws Exception; }

    static void harusGagal(String nama, Aksi aksi) throws Exception {
        try {
            aksi.run();
            System.out.println("GAGAL " + nama + ": seharusnya ditolak");
        } catch (IllegalStateException e) {
            System.out.println("OK    " + nama + " ditolak: " + e.getMessage());
        }
    }
}