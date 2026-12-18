
package kos;

import java.util.List;
import kos.controller.PenghuniController;
import kos.model.Penghuni;

public class PenghuniBackendTest {

    public static void main(String[] args) {

        PenghuniController controller =
                new PenghuniController();

        System.out.println("=== TEST BACKEND PENGHUNI ===");

        try {
            List<Penghuni> daftar =
                    controller.semuaPenghuni();

            System.out.println(
                    "Jumlah penghuni: " + daftar.size()
            );

            for (Penghuni p : daftar) {
                System.out.println("--------------------");
                System.out.println(
                        "ID       : " + p.getIdPenghuni()
                );
                System.out.println(
                        "NIK      : " + p.getNik()
                );
                System.out.println(
                        "Nama     : " + p.getNama()
                );
                System.out.println(
                        "No HP    : " + p.getNoHp()
                );
                System.out.println(
                        "Email    : " + p.getEmail()
                );
                System.out.println(
                        "Tanggal  : " + p.getTanggalDaftar()
                );
            }

            System.out.println(
                    "\nTEST BERHASIL: Data penghuni berhasil dibaca."
            );

        } catch (Exception e) {
            System.out.println("\nTEST GAGAL!");
            e.printStackTrace();
        }


System.out.println("\n=== TEST PENCARIAN ===");

try {
    List<Penghuni> hasil = controller.cari("Andi");

    System.out.println("Jumlah hasil: " + hasil.size());

    for (Penghuni p : hasil) {
        System.out.println(
            p.getNama() + " | " + p.getNik()
        );
    }

    System.out.println("TEST PENCARIAN SELESAI");

} catch (Exception e) {
    e.printStackTrace();
}


System.out.println("\n=== TEST PENGHUNI TANPA SEWA AKTIF ===");

try {
    List<Penghuni> hasil =
            controller.penghuniTanpaSewaAktif();

    System.out.println(
            "Jumlah penghuni tanpa sewa aktif: "
            + hasil.size()
    );

    for (Penghuni p : hasil) {
        System.out.println(
                p.getNama() + " | ID: "
                + p.getIdPenghuni()
        );
    }

    System.out.println(
            "TEST PENGHUNI TANPA SEWA AKTIF SELESAI"
    );

} catch (Exception e) {
    e.printStackTrace();
}


System.out.println("\n=== TEST TAMBAH PENGHUNI ===");

try {
    Penghuni baru = new Penghuni();

    baru.setNik("3273010101000099");
    baru.setNama("Test Penghuni Backend");
    baru.setNoHp("081299999999");
    baru.setEmail("test.backend99@example.com");
    baru.setAlamatAsal("Bandung");

    Penghuni hasil = controller.tambah(baru);

    System.out.println("Penghuni berhasil ditambahkan!");
    System.out.println("ID      : " + hasil.getIdPenghuni());
    System.out.println("Nama    : " + hasil.getNama());
    System.out.println("NIK     : " + hasil.getNik());
    System.out.println("Tanggal : " + hasil.getTanggalDaftar());

} catch (Exception e) {
    System.out.println("TEST TAMBAH GAGAL!");
    e.printStackTrace();
}


System.out.println("\n=== TEST NIK DUPLIKAT ===");

try {
    Penghuni duplikat = new Penghuni();

    // Menggunakan NIK milik Andi
    duplikat.setNik("3273010101000001");
    duplikat.setNama("Penghuni Percobaan");
    duplikat.setNoHp("081299999998");
    duplikat.setEmail("percobaan@example.com");
    duplikat.setAlamatAsal("Bandung");

    controller.tambah(duplikat);

    System.out.println(
        "TEST GAGAL: NIK duplikat diterima!"
    );

} catch (kos.controller.ValidasiException e) {

    System.out.println(
        "TEST BERHASIL: NIK duplikat ditolak."
    );

    System.out.println("Pesan: " + e.getMessage());

} catch (Exception e) {
    System.out.println("Terjadi error lain:");
    e.printStackTrace();
}

    }
}
