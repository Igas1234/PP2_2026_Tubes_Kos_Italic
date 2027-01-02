package kos.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;

import kos.controller.PembayaranController;
import kos.controller.TagihanController;
import kos.model.Pembayaran;
import kos.model.Pengguna;
import kos.model.Tagihan;
import kos.util.FormatAngka;
import kos.util.Tema;
import kos.view.komponen.BarPencarian;
import kos.view.komponen.DialogForm;
import kos.view.komponen.HalamanDaftar;
import kos.view.komponen.InputRupiah;
import kos.view.komponen.InputTanggal;
import kos.view.komponen.Kolom;
import kos.view.komponen.PanelForm;
import kos.view.komponen.TugasLatar;
import kos.view.komponen.Tombol;

/** Halaman Pembayaran: riwayat uang masuk dan form mencatat pembayaran (boleh dicicil). */
public class PembayaranPanel extends HalamanDaftar<Pembayaran> {

    private static final long serialVersionUID = 1L;

    private final transient PembayaranController pembayaranController = new PembayaranController();
    private final transient TagihanController tagihanController = new TagihanController();
    /** Petugas yang sedang login; id-nya dicatat sebagai penerima uang. */
    private final transient Pengguna pengguna;
    private final InputTanggal tglDari = new InputTanggal(LocalDate.now().withDayOfMonth(1));
    private final InputTanggal tglSampai = new InputTanggal(LocalDate.now());
    private final JButton btnBayar = Tombol.utama("Catat Pembayaran");
    /** Nomor permintaan sisa terakhir; hasil dari tagihan yang dipilih sebelumnya diabaikan. */
    private int permintaanSisa;

    public PembayaranPanel(Pengguna pengguna) {
        super("Pembayaran", "Riwayat uang yang diterima dari penghuni", "Daftar Pembayaran", "pembayaran",
                new BarPencarian(),
                List.of(
                        Kolom.teks("No Pembayaran", 160, Pembayaran::getNoPembayaran),
                        Kolom.teks("No Tagihan", 135, Pembayaran::getNoTagihan),
                        Kolom.tengah("Tanggal", 95, p -> InputTanggal.format(p.getTanggalBayar())),
                        Kolom.kanan("Jumlah", 100, p -> FormatAngka.rupiah(p.getJumlahBayar())),
                        Kolom.teks("Metode", 75, Pembayaran::getMetode),
                        Kolom.teks("Petugas", 160, Pembayaran::getNamaPetugas),
                        Kolom.teks("Keterangan", 170, Pembayaran::getKeterangan)));
        this.pengguna = pengguna;
        bar.tambahFilter("Dari:", tglDari);
        bar.tambahFilter("Sampai:", tglSampai);
        bar.tambahTombolCari("Cari");
        tambahAksiHeader(btnBayar);
        tabel.setHanyaBaca(); // pembayaran tidak bisa diubah, jadi barisnya tidak punya aksi
        btnBayar.addActionListener(e -> bukaForm());
        muatUlang();
    }

    @Override
    protected Callable<List<Pembayaran>> siapkanPencarian() {
        final LocalDate dari = tglDari.ambil("Tanggal dari");
        final LocalDate sampai = tglSampai.ambil("Tanggal sampai");
        return () -> pembayaranController.cari(dari, sampai);
    }

    private void bukaForm() {
        btnBayar.setEnabled(false);
        TugasLatar.jalankan(tagihanController::tagihanBelumLunas, daftar -> {
            btnBayar.setEnabled(true);
            if (daftar.isEmpty()) {
                Pesan.info(this, "Semua tagihan sudah lunas.");
            } else {
                tampilkanForm(daftar);
            }
        }, ex -> {
            btnBayar.setEnabled(true);
            Pesan.kesalahan(this, ex);
        });
    }

    private void tampilkanForm(List<Tagihan> daftar) {
        JComboBox<Tagihan> cmbTagihan = new JComboBox<>(daftar.toArray(new Tagihan[0]));
        cmbTagihan.setSelectedIndex(-1);
        JLabel lblSisa = new JLabel("-");
        lblSisa.setFont(Tema.FONT_SUBJUDUL);
        lblSisa.setForeground(Tema.DASH_MERAH);
        InputTanggal tglBayar = new InputTanggal(LocalDate.now());
        InputRupiah txtJumlah = new InputRupiah(32);
        JComboBox<String> cmbMetode =
                new JComboBox<>(new String[] {Pembayaran.METODE_TUNAI, Pembayaran.METODE_TRANSFER});
        JTextField txtKeterangan = new JTextField(32);
        cmbTagihan.addActionListener(e -> muatSisa((Tagihan) cmbTagihan.getSelectedItem(), lblSisa));

        PanelForm form = new PanelForm()
                .tambahBaris("Tagihan", cmbTagihan)
                .tambahBaris("Sisa", lblSisa)
                .tambahBaris("Tanggal Bayar", tglBayar)
                .tambahBaris("Jumlah (Rp)", txtJumlah)
                .tambahCatatan("Boleh kurang dari sisa (dicicil).")
                .tambahBaris("Metode", cmbMetode)
                .tambahBaris("Keterangan (opsional)", txtKeterangan);

        DialogForm dialog = new DialogForm(this, "Catat Pembayaran", form, "Simpan", () -> {
            Tagihan tagihan = (Tagihan) cmbTagihan.getSelectedItem();
            Pembayaran p = new Pembayaran();
            p.setIdTagihan(tagihan == null ? 0 : tagihan.getIdTagihan()); // 0 -> "Tagihan wajib dipilih."
            p.setTanggalBayar(tglBayar.ambil("Tanggal bayar"));
            p.setJumlahBayar(txtJumlah.ambil("Jumlah bayar"));
            p.setMetode((String) cmbMetode.getSelectedItem());
            String keterangan = txtKeterangan.getText().trim();
            p.setKeterangan(keterangan.isEmpty() ? null : keterangan);
            p.setIdPengguna(pengguna.getIdPengguna());
            return () -> pembayaranController.bayar(p);
        });
        if (dialog.tampilkan()) {
            Pembayaran tersimpan = (Pembayaran) dialog.getHasil();
            muatUlang();
            Pesan.info(this, "Pembayaran " + tersimpan.getNoPembayaran() + " sebesar "
                    + FormatAngka.rupiah(tersimpan.getJumlahBayar()) + " berhasil dicatat.");
        }
    }

    /** Sisa selalu ditanyakan ke controller, bukan dari daftar combo yang bisa sudah lama. */
    private void muatSisa(Tagihan tagihan, JLabel lblSisa) {
        final int nomor = ++permintaanSisa;
        if (tagihan == null) {
            lblSisa.setText("-");
            return;
        }
        lblSisa.setText("Menghitung...");
        TugasLatar.jalankan(() -> pembayaranController.sisaTagihan(tagihan.getIdTagihan()), (BigDecimal sisa) -> {
            if (nomor == permintaanSisa) {
                lblSisa.setText(FormatAngka.rupiah(sisa));
            }
        }, ex -> {
            if (nomor == permintaanSisa) {
                lblSisa.setText("Gagal memuat sisa");
                Pesan.kesalahan(lblSisa, ex);
            }
        });
    }
}
