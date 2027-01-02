package kos.view;

import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import kos.controller.TipeKamarController;
import kos.model.TipeKamar;
import kos.util.FormatAngka;
import kos.util.Tema;
import kos.view.komponen.BarAksiBaris;
import kos.view.komponen.BarPencarian;
import kos.view.komponen.DialogForm;
import kos.view.komponen.HalamanDaftar;
import kos.view.komponen.InputRupiah;
import kos.view.komponen.Kolom;
import kos.view.komponen.PanelForm;
import kos.view.komponen.Tombol;

/** Halaman master Tipe Kamar (menu ini hanya dibuat MainMenu untuk admin). */
public class TipeKamarPanel extends HalamanDaftar<TipeKamar> {

    private static final long serialVersionUID = 1L;

    private final transient TipeKamarController controller = new TipeKamarController();
    private final JButton btnTambah = Tombol.utama("Tambah Tipe");
    private final JButton btnUbah = Tombol.sekunder("Ubah");

    public TipeKamarPanel() {
        super("Tipe Kamar", "Jenis kamar, harga bulanan, dan fasilitasnya", "Daftar Tipe Kamar", "tipe",
                new BarPencarian(),
                List.of(
                        Kolom.teks("Nama Tipe", 130, TipeKamar::getNamaTipe),
                        Kolom.kanan("Harga Bulanan", 130, t -> FormatAngka.rupiah(t.getHargaBulanan())),
                        Kolom.teks("Fasilitas", 340, TipeKamar::getFasilitas)));
        tambahAksiHeader(btnTambah);
        tabel.setKunci(TipeKamar::getIdTipe);
        pasangBarAksi(new BarAksiBaris<>(tabel, "mengubah tipe kamar",
                t -> t.getNamaTipe() + " (" + FormatAngka.rupiah(t.getHargaBulanan()) + " per bulan)").tambah(btnUbah, this::tampilkanForm));
        tabel.saatKlikGanda(btnUbah::doClick);
        btnTambah.addActionListener(e -> tampilkanForm(null));
        muatUlang();
    }

    @Override
    protected Callable<List<TipeKamar>> siapkanPencarian() {
        return controller::semuaTipe;
    }

    /** @param lama tipe yang diubah, atau null untuk tambah */
    private void tampilkanForm(TipeKamar lama) {
        final boolean baru = lama == null;
        JTextField txtNama = new JTextField(26);
        InputRupiah txtHarga = new InputRupiah(26);
        JTextArea txtFasilitas = new JTextArea(4, 26);
        txtFasilitas.setFont(Tema.FONT_BIASA);
        txtFasilitas.setLineWrap(true);
        txtFasilitas.setWrapStyleWord(true);

        PanelForm form = new PanelForm()
                .tambahBaris("Nama Tipe", txtNama)
                .tambahBaris("Harga Bulanan (Rp)", txtHarga)
                .tambahCatatan(baru ? "Contoh: 1500000 atau 1.500.000"
                        : "Harga baru hanya berlaku untuk check-in berikutnya.")
                .tambahBaris("Fasilitas", new JScrollPane(txtFasilitas));
        if (!baru) {
            txtNama.setText(lama.getNamaTipe());
            txtHarga.setNilai(lama.getHargaBulanan());
            txtFasilitas.setText(lama.getFasilitas());
        }

        DialogForm dialog = new DialogForm(this, baru ? "Tambah Tipe Kamar" : "Ubah Tipe Kamar", form, "Simpan", () -> {
            TipeKamar tipe = new TipeKamar();
            tipe.setNamaTipe(txtNama.getText());
            tipe.setHargaBulanan(txtHarga.ambil("Harga bulanan"));
            String fasilitas = txtFasilitas.getText().trim();
            tipe.setFasilitas(fasilitas.isEmpty() ? null : fasilitas);
            if (baru) {
                return () -> controller.tambah(tipe);
            }
            tipe.setIdTipe(lama.getIdTipe());
            return () -> {
                controller.ubah(tipe);
                return null;
            };
        });
        if (dialog.tampilkan()) {
            muatUlang();
            Pesan.info(this, baru ? "Tipe kamar berhasil ditambahkan." : "Tipe kamar berhasil diubah.");
        }
    }
}
