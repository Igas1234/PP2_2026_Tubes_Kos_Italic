package kos.view;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JTextField;

import kos.controller.PenghuniController;
import kos.model.Penghuni;
import kos.view.komponen.BarAksiBaris;
import kos.view.komponen.BarPencarian;
import kos.view.komponen.DialogForm;
import kos.view.komponen.HalamanDaftar;
import kos.view.komponen.InputTanggal;
import kos.view.komponen.Kolom;
import kos.view.komponen.PanelForm;
import kos.view.komponen.Tombol;

/** Halaman Penghuni: daftar, pencarian nama/NIK/no HP, dan form tambah/ubah. */
public class PenghuniPanel extends HalamanDaftar<Penghuni> {

    private static final long serialVersionUID = 1L;

    private final transient PenghuniController controller = new PenghuniController();
    private final JButton btnTambah = Tombol.utama("Tambah Penghuni");
    private final JButton btnUbah = Tombol.sekunder("Ubah");

    public PenghuniPanel() {
        super("Penghuni", "Data identitas penghuni kos, termasuk yang sudah keluar", "Daftar Penghuni", "penghuni",
                new BarPencarian("Cari:", "Cari nama, NIK, atau no HP"),
                List.of(
                        Kolom.teks("NIK", 150, Penghuni::getNik),
                        Kolom.teks("Nama", 140, Penghuni::getNama),
                        Kolom.teks("No HP", 110, Penghuni::getNoHp),
                        Kolom.teks("Email", 175, Penghuni::getEmail),
                        Kolom.teks("Alamat Asal", 175, Penghuni::getAlamatAsal),
                        Kolom.tengah("Tanggal Daftar", 125, p -> InputTanggal.format(p.getTanggalDaftar()))));
        tambahAksiHeader(btnTambah);
        tabel.setKunci(Penghuni::getIdPenghuni);
        pasangBarAksi(new BarAksiBaris<>(tabel, "mengubah data penghuni",
                p -> p.getNama() + " (NIK " + p.getNik() + ")").tambah(btnUbah, this::tampilkanForm));
        tabel.saatKlikGanda(btnUbah::doClick);
        btnTambah.addActionListener(e -> tampilkanForm(null));
        muatUlang();
    }

    @Override
    protected Callable<List<Penghuni>> siapkanPencarian() {
        final String kataKunci = bar.getKataKunci();
        return () -> controller.cari(kataKunci);
    }

    /** @param lama penghuni yang diubah, atau null untuk tambah */
    private void tampilkanForm(Penghuni lama) {
        final boolean baru = lama == null;
        JTextField txtNik = new JTextField(26);
        JTextField txtNama = new JTextField(26);
        JTextField txtHp = new JTextField(26);
        JTextField txtEmail = new JTextField(26);
        JTextField txtAlamat = new JTextField(26);
        InputTanggal tglDaftar = new InputTanggal(baru ? LocalDate.now() : lama.getTanggalDaftar());
        if (!baru) {
            txtNik.setText(lama.getNik());
            txtNama.setText(lama.getNama());
            txtHp.setText(lama.getNoHp());
            txtEmail.setText(lama.getEmail());
            txtAlamat.setText(lama.getAlamatAsal());
        }
        PanelForm form = new PanelForm()
                .tambahBaris("NIK", txtNik)
                .tambahCatatan("16 digit angka sesuai KTP")
                .tambahBaris("Nama", txtNama)
                .tambahBaris("No HP", txtHp)
                .tambahBaris("Email (opsional)", txtEmail)
                .tambahBaris("Alamat Asal (opsional)", txtAlamat)
                .tambahBaris("Tanggal Daftar", tglDaftar);

        DialogForm dialog = new DialogForm(this, baru ? "Tambah Penghuni" : "Ubah Penghuni", form, "Simpan", () -> {
            Penghuni p = new Penghuni();
            p.setNik(txtNik.getText());
            p.setNama(batasi(txtNama, "Nama", 100));
            p.setNoHp(txtHp.getText());
            p.setEmail(batasi(txtEmail, "Email", 100));
            String alamat = batasi(txtAlamat, "Alamat asal", 255);
            p.setAlamatAsal(alamat.isEmpty() ? null : alamat);
            p.setTanggalDaftar(tglDaftar.ambil("Tanggal daftar"));
            if (baru) {
                return () -> controller.tambah(p);
            }
            p.setIdPenghuni(lama.getIdPenghuni());
            return () -> {
                controller.ubah(p);
                return null;
            };
        });
        if (dialog.tampilkan()) {
            muatUlang();
            Pesan.info(this, baru ? "Penghuni berhasil ditambahkan." : "Data penghuni berhasil diubah.");
        }
    }

    /** Panjang kolom belum dicek backend; tanpa ini yang muncul adalah pesan SQL "Data too long". */
    private static String batasi(JTextField input, String nama, int maks) {
        String teks = input.getText().trim();
        if (teks.length() > maks) {
            throw new IllegalArgumentException(nama + " maksimal " + maks + " karakter.");
        }
        return teks;
    }
}
