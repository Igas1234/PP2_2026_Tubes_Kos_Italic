package kos.view;

import java.awt.Color;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextField;

import kos.controller.KamarController;
import kos.controller.TipeKamarController;
import kos.model.Kamar;
import kos.model.TipeKamar;
import kos.util.Tema;
import kos.view.komponen.BarAksiBaris;
import kos.view.komponen.BarPencarian;
import kos.view.komponen.DialogForm;
import kos.view.komponen.HalamanDaftar;
import kos.view.komponen.InputAngka;
import kos.view.komponen.Kolom;
import kos.view.komponen.PanelForm;
import kos.view.komponen.TugasLatar;
import kos.view.komponen.Tombol;

/** Halaman Data Kamar: daftar, pencarian, dan form tambah/ubah kamar. */
public class KamarPanel extends HalamanDaftar<Kamar> {

    private static final long serialVersionUID = 1L;

    private final transient KamarController kamarController = new KamarController();
    private final transient TipeKamarController tipeController = new TipeKamarController();
    private final JButton btnTambah = Tombol.utama("Tambah Kamar");
    private final JButton btnUbah = Tombol.sekunder("Ubah");
    private boolean membukaForm;

    public KamarPanel() {
        super("Data Kamar", "Daftar kamar kos beserta tipe dan statusnya", "Daftar Kamar", "kamar",
                new BarPencarian("Nomor:", "Cari potongan nomor kamar",
                        "Semua", Kamar.STATUS_KOSONG, Kamar.STATUS_TERISI, Kamar.STATUS_PERBAIKAN),
                List.of(
                        Kolom.teks("Nomor Kamar", 120, Kamar::getNomorKamar),
                        Kolom.teks("Tipe", 200, Kamar::getNamaTipe),
                        Kolom.tengah("Lantai", 80, Kamar::getLantai),
                        Kolom.status("Status", 120, Kamar::getStatus, KamarPanel::warnaStatus)));
        tambahAksiHeader(btnTambah);
        tabel.setKunci(Kamar::getIdKamar);
        pasangBarAksi(new BarAksiBaris<>(tabel, "mengubah data kamar",
                k -> "Kamar " + k.getNomorKamar() + " (" + k.getNamaTipe() + ", " + k.getStatus() + ")").tambah(btnUbah, this::bukaForm));
        tabel.saatKlikGanda(btnUbah::doClick);
        btnTambah.addActionListener(e -> bukaForm(null));
        muatUlang();
    }

    /** Warna sama dengan grafik Dashboard: kosong biru, terisi hijau, perbaikan oranye. */
    private static Color warnaStatus(Kamar k) {
        return switch (k.getStatus()) {
            case Kamar.STATUS_KOSONG -> Tema.DASH_BIRU;
            case Kamar.STATUS_TERISI -> Tema.DASH_HIJAU;
            default -> Tema.DASH_ORANYE;
        };
    }

    @Override
    protected Callable<List<Kamar>> siapkanPencarian() {
        final String kataKunci = bar.getKataKunci();
        final String status = bar.getStatus();
        return () -> kamarController.cari(kataKunci, status);
    }

    /** Isi combo tipe diambil dulu di thread latar, setelah itu form dibuka. */
    private void bukaForm(Kamar lama) {
        if (membukaForm) {
            return; // klik beruntun tidak membuka dua form
        }
        membukaForm = true;
        TugasLatar.jalankan(tipeController::semuaTipe, daftarTipe -> {
            membukaForm = false;
            if (daftarTipe.isEmpty()) {
                Pesan.info(this, "Belum ada tipe kamar. Minta admin menambahkannya di halaman Tipe Kamar.");
                return;
            }
            tampilkanForm(lama, daftarTipe);
        }, ex -> {
            membukaForm = false;
            Pesan.kesalahan(this, ex);
        });
    }

    /** @param lama kamar yang diubah, atau null untuk tambah */
    private void tampilkanForm(Kamar lama, List<TipeKamar> daftarTipe) {
        final boolean baru = lama == null;
        JTextField txtNomor = new JTextField(20);
        JComboBox<TipeKamar> cmbTipe = new JComboBox<>(daftarTipe.toArray(new TipeKamar[0]));
        InputAngka spnLantai = new InputAngka(1, 1, Integer.MAX_VALUE);
        JComboBox<String> cmbStatus = new JComboBox<>(new String[] {Kamar.STATUS_KOSONG, Kamar.STATUS_PERBAIKAN});

        PanelForm form = new PanelForm()
                .tambahBaris("Nomor Kamar", txtNomor)
                .tambahBaris("Tipe", cmbTipe)
                .tambahBaris("Lantai", spnLantai)
                .tambahBaris("Status", cmbStatus);
        if (baru) {
            cmbTipe.setSelectedIndex(-1); // wajib dipilih sadar, bukan ikut pilihan pertama
            cmbStatus.setEnabled(false);
            form.tambahCatatan("Kamar baru selalu berstatus kosong.");
        } else {
            txtNomor.setText(lama.getNomorKamar());
            spnLantai.setValue(lama.getLantai());
            for (TipeKamar t : daftarTipe) {
                if (t.getIdTipe() == lama.getIdTipe()) {
                    cmbTipe.setSelectedItem(t);
                }
            }
            if (Kamar.STATUS_TERISI.equals(lama.getStatus())) {
                // 'terisi' hanya ditampilkan (terkunci) supaya data lain tetap bisa diubah.
                cmbStatus.addItem(Kamar.STATUS_TERISI);
                cmbStatus.setEnabled(false);
                form.tambahCatatan("Status terisi diatur otomatis lewat halaman Sewa.");
            }
            cmbStatus.setSelectedItem(lama.getStatus());
        }

        DialogForm dialog = new DialogForm(this, baru ? "Tambah Kamar" : "Ubah Kamar", form, "Simpan", () -> {
            Kamar kamar = new Kamar(); // objek baru: baris di tabel tidak ikut berubah jika simpan gagal
            kamar.setNomorKamar(txtNomor.getText());
            TipeKamar tipe = (TipeKamar) cmbTipe.getSelectedItem();
            kamar.setIdTipe(tipe == null ? 0 : tipe.getIdTipe()); // 0 -> "Tipe kamar wajib dipilih."
            kamar.setLantai(spnLantai.ambil("Lantai"));
            kamar.setStatus((String) cmbStatus.getSelectedItem());
            if (baru) {
                return () -> kamarController.tambah(kamar);
            }
            kamar.setIdKamar(lama.getIdKamar());
            return () -> {
                kamarController.ubah(kamar);
                return null;
            };
        });
        if (dialog.tampilkan()) {
            muatUlang();
            Pesan.info(this, baru ? "Kamar berhasil ditambahkan." : "Data kamar berhasil diubah.");
        }
    }
}
