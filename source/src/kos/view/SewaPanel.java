package kos.view;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;

import kos.controller.KamarController;
import kos.controller.PenghuniController;
import kos.controller.SewaController;
import kos.controller.ValidasiException;
import kos.model.Kamar;
import kos.model.Pengguna;
import kos.model.Penghuni;
import kos.model.Sewa;
import kos.util.FormatAngka;
import kos.util.Tema;
import kos.view.komponen.BarPencarian;
import kos.view.komponen.DialogForm;
import kos.view.komponen.DialogKonfirmasi;
import kos.view.komponen.HalamanDaftar;
import kos.view.komponen.InputTanggal;
import kos.view.komponen.Kolom;
import kos.view.komponen.PanelForm;
import kos.view.komponen.Pilihan;
import kos.view.komponen.TugasLatar;
import kos.view.komponen.Tombol;

/**
 * Halaman Sewa: riwayat sewa, check-in, dan check-out.
 *
 * Alur check-in: tombol Check-in -> daftar penghuni & kamar kosong diambil di
 * SwingWorker -> form tampil -> Simpan -> SewaController.checkIn di SwingWorker ->
 * form ditutup, tabel dimuat ulang, pesan sukses tampil.
 */
public class SewaPanel extends HalamanDaftar<Sewa> {

    private static final long serialVersionUID = 1L;
    private static final String SEMUA = "Semua";

    private final transient SewaController sewaController = new SewaController();
    private final transient PenghuniController penghuniController = new PenghuniController();
    private final transient KamarController kamarController = new KamarController();
    /** Petugas yang sedang login; id-nya dicatat di sewa. */
    private final transient Pengguna pengguna;
    private final JButton btnCheckIn = Tombol.utama("Check-in");
    private final JButton btnCheckOut = Tombol.sekunder("Check-out");

    private record IsiCombo(List<Penghuni> penghuni, List<Kamar> kamar) {
    }

    public SewaPanel(Pengguna pengguna) {
        super("Sewa (Check-in/out)", "Siapa menempati kamar mana, sejak kapan, dan harga sewanya",
                "Daftar Sewa", "sewa",
                new BarPencarian("Cari:", "Cari nama penghuni atau nomor kamar",
                        SEMUA, Sewa.STATUS_AKTIF, Sewa.STATUS_SELESAI),
                List.of(
                        Kolom.teks("Penghuni", 190, Sewa::getNamaPenghuni),
                        Kolom.teks("Kamar", 80, Sewa::getNomorKamar),
                        Kolom.tengah("Tanggal Mulai", 125, s -> InputTanggal.format(s.getTanggalMulai())),
                        Kolom.tengah("Tanggal Selesai", 130, s -> InputTanggal.format(s.getTanggalSelesai())),
                        Kolom.kanan("Harga Sewa", 120, s -> FormatAngka.rupiah(s.getHargaSewa())),
                        Kolom.status("Status", 90, Sewa::getStatus,
                                s -> s.isAktif() ? Tema.DASH_HIJAU : Tema.DASH_TEKS_REDUP)));
        this.pengguna = pengguna;
        bar.tambahAksi(btnCheckOut);
        bar.tambahAksi(btnCheckIn);
        btnCheckOut.setEnabled(false);
        btnCheckOut.setToolTipText("Pilih baris sewa yang masih aktif");
        tabel.saatPilihanBerubah(() -> {
            Sewa s = tabel.getTerpilih();
            btnCheckOut.setEnabled(s != null && s.isAktif());
        });
        btnCheckIn.addActionListener(e -> bukaCheckIn());
        btnCheckOut.addActionListener(e -> tampilkanCheckOut(tabel.getTerpilih()));
        muatUlang();
    }

    @Override
    protected Callable<List<Sewa>> siapkanPencarian() {
        final String kataKunci = bar.getKataKunci();
        // SewaController.cari belum mengenali "Semua", jadi dikirim null (= semua status).
        final String status = SEMUA.equals(bar.getStatus()) ? null : bar.getStatus();
        return () -> sewaController.cari(kataKunci, status);
    }

    // ------------------------------------------------------------------
    // Check-in
    // ------------------------------------------------------------------

    private void bukaCheckIn() {
        btnCheckIn.setEnabled(false);
        TugasLatar.jalankan(
                () -> new IsiCombo(penghuniController.penghuniTanpaSewaAktif(),
                        kamarController.cari(null, Kamar.STATUS_KOSONG)),
                isi -> {
                    btnCheckIn.setEnabled(true);
                    if (isi.penghuni().isEmpty()) {
                        Pesan.info(this, "Semua penghuni masih punya sewa aktif.\n"
                                + "Daftarkan penghuni baru dulu di halaman Penghuni.");
                    } else if (isi.kamar().isEmpty()) {
                        Pesan.info(this, "Tidak ada kamar kosong saat ini.");
                    } else {
                        tampilkanCheckIn(isi);
                    }
                }, ex -> {
                    btnCheckIn.setEnabled(true);
                    Pesan.kesalahan(this, ex);
                });
    }

    private void tampilkanCheckIn(IsiCombo isi) {
        JComboBox<Pilihan<Penghuni>> cmbPenghuni = new JComboBox<>();
        for (Penghuni p : isi.penghuni()) {
            cmbPenghuni.addItem(new Pilihan<>(p, p.getNama() + " (" + p.getNik() + ")")); // nama bisa kembar
        }
        JComboBox<Pilihan<Kamar>> cmbKamar = new JComboBox<>();
        for (Kamar k : isi.kamar()) {
            cmbKamar.addItem(new Pilihan<>(k, k.getNomorKamar() + " - " + k.getNamaTipe()
                    + ", lantai " + k.getLantai()));
        }
        cmbPenghuni.setSelectedIndex(-1);
        cmbKamar.setSelectedIndex(-1);
        InputTanggal tglMulai = new InputTanggal(LocalDate.now());

        PanelForm form = new PanelForm()
                .tambahBaris("Penghuni", cmbPenghuni)
                .tambahBaris("Kamar", cmbKamar)
                .tambahCatatan("Harga sewa otomatis mengikuti harga tipe kamar saat ini.")
                .tambahBaris("Tanggal Mulai", tglMulai);

        DialogForm dialog = new DialogForm(this, "Check-in Penghuni", form, "Check-in", () -> {
            final int idPenghuni = cmbPenghuni.getSelectedItem() instanceof Pilihan<?> p
                    && p.nilai() instanceof Penghuni penghuni ? penghuni.getIdPenghuni() : 0;
            final int idKamar = cmbKamar.getSelectedItem() instanceof Pilihan<?> p
                    && p.nilai() instanceof Kamar kamar ? kamar.getIdKamar() : 0;
            final LocalDate mulai = ambilTanggal(tglMulai, "Tanggal mulai");
            final int idPengguna = pengguna.getIdPengguna();
            return aturanSewa(() -> sewaController.checkIn(idPenghuni, idKamar, mulai, idPengguna));
        });
        if (dialog.tampilkan()) {
            muatUlang();
            Pesan.info(this, "Check-in berhasil. Status kamar sekarang terisi.");
        }
    }

    // ------------------------------------------------------------------
    // Check-out
    // ------------------------------------------------------------------

    private void tampilkanCheckOut(Sewa sewa) {
        if (sewa == null || !sewa.isAktif()) {
            return;
        }
        InputTanggal tglSelesai = new InputTanggal(LocalDate.now());
        PanelForm form = new PanelForm()
                .tambahBaris("Penghuni", new JLabel(sewa.getNamaPenghuni()))
                .tambahBaris("Kamar", new JLabel(sewa.getNomorKamar()))
                .tambahBaris("Tanggal Mulai", new JLabel(InputTanggal.format(sewa.getTanggalMulai())))
                .tambahBaris("Tanggal Selesai", tglSelesai);

        DialogForm dialog = new DialogForm(this, "Check-out Penghuni", form, "Check-out", () -> {
            final LocalDate selesai = ambilTanggal(tglSelesai, "Tanggal selesai");
            boolean yakin = DialogKonfirmasi.tanya(form, "Konfirmasi Check-out",
                    "Check-out " + sewa.getNamaPenghuni() + " dari kamar " + sewa.getNomorKamar()
                            + " per " + InputTanggal.format(selesai) + "?\nCheck-out tidak bisa dibatalkan.",
                    "Check-out");
            return yakin ? aturanSewa(() -> sewaController.checkOut(sewa.getIdSewa(), selesai)) : null;
        });
        if (dialog.tampilkan()) {
            muatUlang();
            Pesan.info(this, "Check-out berhasil. Status kamar sudah diperbarui.");
        }
    }

    // ------------------------------------------------------------------
    // Penyesuaian dengan SewaController (lihat dokumen/PERMINTAAN_BACKEND.md bagian 7)
    // ------------------------------------------------------------------

    /** Tanggal di masa depan belum ditolak SewaController, jadi dicegah di form. */
    private static LocalDate ambilTanggal(InputTanggal input, String nama) {
        LocalDate tanggal = input.ambil(nama);
        if (tanggal.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(nama + " tidak boleh di masa depan.");
        }
        return tanggal;
    }

    @FunctionalInterface
    private interface AksiSewa {
        void jalankan() throws Exception;
    }

    /**
     * Pelanggaran aturan sewa ("Kamar tidak kosong", dll.) dilempar backend sebagai
     * IllegalStateException. Diubah menjadi ValidasiException supaya pesannya tampil apa
     * adanya di dialog "Periksa Input", bukan sebagai "kesalahan tak terduga".
     */
    private static Callable<Void> aturanSewa(AksiSewa aksi) {
        return () -> {
            try {
                aksi.jalankan();
                return null;
            } catch (IllegalStateException ex) {
                throw new ValidasiException(ex.getMessage());
            }
        };
    }
}
