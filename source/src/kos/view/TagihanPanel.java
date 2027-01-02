package kos.view;

import java.awt.Color;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JComboBox;

import kos.controller.SewaController;
import kos.controller.TagihanController;
import kos.model.BiayaTambahan;
import kos.model.Dendaable;
import kos.model.DetailTagihan;
import kos.model.Sewa;
import kos.model.Tagihan;
import kos.util.FormatAngka;
import kos.util.Tema;
import kos.view.grafik.PanelKartu;
import kos.view.komponen.BarAksiBaris;
import kos.view.komponen.BarPencarian;
import kos.view.komponen.DialogForm;
import kos.view.komponen.DialogKonfirmasi;
import kos.view.komponen.HalamanDaftar;
import kos.view.komponen.InputPeriode;
import kos.view.komponen.InputTanggal;
import kos.view.komponen.Kolom;
import kos.view.komponen.PanelForm;
import kos.view.komponen.TabelData;
import kos.view.komponen.TugasLatar;
import kos.view.komponen.Tombol;

/** Halaman Tagihan: daftar per periode, rincian tagihan terpilih, penerbitan, dan denda. */
public class TagihanPanel extends HalamanDaftar<Tagihan> {

    private static final long serialVersionUID = 1L;
    private static final String SEMUA = "Semua";
    private static final int TANGGAL_JATUH_TEMPO = 10;

    private final transient TagihanController tagihanController = new TagihanController();
    private final transient SewaController sewaController = new SewaController();
    private final InputPeriode filterPeriode = new InputPeriode(LocalDate.now(), true);
    private final JButton btnTerbitkan = Tombol.utama("Terbitkan");
    private final JButton btnTerbitkanSemua = Tombol.sekunder("Terbitkan Semua");
    private final JButton btnDenda = Tombol.bahaya("Terapkan Denda");
    private final TabelData<DetailTagihan> tabelRincian = new TabelData<>(List.of(
            Kolom.teks("Jenis", 100, DetailTagihan::getJenis),
            Kolom.teks("Keterangan", 300, DetailTagihan::getKeterangan),
            Kolom.kanan("Jumlah", 130, d -> FormatAngka.rupiah(d.getJumlah()))));
    private final PanelKartu kartuRincian = new PanelKartu("Rincian Tagihan", tabelRincian);
    /** Nomor permintaan rincian terakhir; hasil dari pilihan sebelumnya diabaikan. */
    private int permintaanRincian;

    public TagihanPanel() {
        super("Tagihan", "Tagihan bulanan dan status pelunasannya", "Daftar Tagihan", "tagihan",
                new BarPencarian(),
                List.of(
                        Kolom.teks("No Tagihan", 131, Tagihan::getNoTagihan),
                        Kolom.teks("Penghuni", 134, Tagihan::getNamaPenghuni),
                        Kolom.teks("Kamar", 62, Tagihan::getNomorKamar),
                        Kolom.teks("Periode", 78, t -> InputPeriode.formatSingkat(t.getPeriode())),
                        Kolom.tengah("Jatuh Tempo", 101, t -> InputTanggal.format(t.getJatuhTempo())),
                        Kolom.kanan("Total", 90, t -> FormatAngka.rupiah(t.getTotal())),
                        Kolom.kanan("Dibayar", 90, t -> FormatAngka.rupiah(t.getTotalDibayar())),
                        Kolom.kanan("Sisa", 90, t -> FormatAngka.rupiah(t.getSisa())),
                        Kolom.status("Status", 100, Tagihan::getStatus, t -> warnaStatus(t.getStatus()))));
        bar.tambahFilter("Periode:", filterPeriode);
        bar.tambahFilterStatus(SEMUA, Tagihan.STATUS_BELUM_LUNAS, Tagihan.STATUS_CICIL, Tagihan.STATUS_LUNAS);
        bar.tambahTombolCari("Cari");
        tambahAksiHeader(btnDenda, btnTerbitkanSemua, btnTerbitkan);
        pasangRincian(kartuRincian);
        tabelRincian.setHanyaBaca();
        tabel.setKunci(Tagihan::getIdTagihan);
        pasangBarAksi(new BarAksiBaris<>(tabel, "melihat rinciannya",
                t -> t.getNoTagihan() + " - " + t.getNamaPenghuni() + " (kamar " + t.getNomorKamar() + ")"));

        filterPeriode.saatBerubah(this::muatUlang);
        tabel.saatPilihanBerubah(() -> muatRincian(tabel.getTerpilih()));
        btnTerbitkan.addActionListener(e -> bukaTerbitkan());
        btnTerbitkanSemua.addActionListener(e -> tampilkanTerbitkanSemua());
        btnDenda.addActionListener(e -> terapkanDenda());
        muatRincian(null);
        muatUlang();
    }

    /** Sama dengan grafik Dashboard: lunas hijau, cicil oranye, belum lunas merah. */
    static Color warnaStatus(String status) {
        return switch (status) {
            case Tagihan.STATUS_LUNAS -> Tema.DASH_HIJAU;
            case Tagihan.STATUS_CICIL -> Tema.DASH_ORANYE;
            default -> Tema.DASH_MERAH;
        };
    }

    @Override
    protected Callable<List<Tagihan>> siapkanPencarian() {
        final int tahun = filterPeriode.getTahun();
        final int bulan = filterPeriode.getBulan(); // 0 = semua bulan di tahun itu
        final String status = bar.getStatus();
        return () -> tagihanController.cari(tahun, bulan, status);
    }

    private void muatRincian(Tagihan tagihan) {
        final int nomor = ++permintaanRincian;
        if (tagihan == null) {
            kartuRincian.setKeterangan("");
            tabelRincian.setPesan("Pilih tagihan di atas untuk melihat rinciannya");
            return;
        }
        kartuRincian.setKeterangan(tagihan.getNoTagihan() + " - " + tagihan.getNamaPenghuni());
        TugasLatar.jalankan(() -> tagihanController.detailTagihan(tagihan.getIdTagihan()), rincian -> {
            if (nomor == permintaanRincian) {
                tabelRincian.setData(rincian);
            }
        }, ex -> {
            if (nomor == permintaanRincian) {
                tabelRincian.setPesan("Gagal memuat rincian");
                Pesan.kesalahan(this, ex);
            }
        });
    }

    // ------------------------------------------------------------------
    // Terbitkan satu tagihan
    // ------------------------------------------------------------------

    private void bukaTerbitkan() {
        btnTerbitkan.setEnabled(false);
        TugasLatar.jalankan(sewaController::sewaAktif, daftarSewa -> {
            btnTerbitkan.setEnabled(true);
            if (daftarSewa.isEmpty()) {
                Pesan.info(this, "Belum ada sewa aktif yang bisa ditagih.");
            } else {
                tampilkanTerbitkan(daftarSewa);
            }
        }, ex -> {
            btnTerbitkan.setEnabled(true);
            Pesan.kesalahan(this, ex);
        });
    }

    private void tampilkanTerbitkan(List<Sewa> daftarSewa) {
        JComboBox<Sewa> cmbSewa = new JComboBox<>(daftarSewa.toArray(new Sewa[0])); // "101 - Andi Pratama"
        cmbSewa.setSelectedIndex(-1);
        InputPeriode periode = new InputPeriode(periodeAwal(), false);
        InputTanggal jatuhTempo = buatJatuhTempo(periode);
        PanelBiayaTambahan biaya = new PanelBiayaTambahan();

        PanelForm form = new PanelForm()
                .tambahBaris("Sewa", cmbSewa)
                .tambahCatatan("Biaya sewa otomatis diambil dari harga sewa penghuni.")
                .tambahBaris("Periode", periode)
                .tambahBaris("Jatuh Tempo", jatuhTempo)
                .tambahBaris("Biaya Tambahan", biaya);

        DialogForm dialog = new DialogForm(this, "Terbitkan Tagihan", form, "Terbitkan", () -> {
            Sewa sewa = (Sewa) cmbSewa.getSelectedItem();
            if (sewa == null) {
                throw new IllegalArgumentException("Sewa wajib dipilih.");
            }
            final LocalDate bulan = periode.getPeriode();
            final LocalDate tempo = jatuhTempo.ambil("Jatuh tempo");
            final List<BiayaTambahan> tambahan = biaya.ambil();
            return () -> tagihanController.terbitkan(sewa.getIdSewa(), bulan, tempo, tambahan);
        });
        if (dialog.tampilkan()) {
            Tagihan baru = (Tagihan) dialog.getHasil();
            tampilkanPeriode(baru.getPeriode());
            Pesan.info(this, "Tagihan " + baru.getNoTagihan() + " berhasil diterbitkan.\nTotal: "
                    + FormatAngka.rupiah(baru.getTotal()));
        }
    }

    // ------------------------------------------------------------------
    // Terbitkan semua & denda
    // ------------------------------------------------------------------

    private void tampilkanTerbitkanSemua() {
        InputPeriode periode = new InputPeriode(periodeAwal(), false);
        InputTanggal jatuhTempo = buatJatuhTempo(periode);
        PanelForm form = new PanelForm()
                .tambahBaris("Periode", periode)
                .tambahBaris("Jatuh Tempo", jatuhTempo)
                .tambahCatatan("Hanya biaya sewa, untuk sewa aktif yang belum ditagih.");
        final LocalDate[] dipilih = new LocalDate[1];

        DialogForm dialog = new DialogForm(this, "Terbitkan Semua Tagihan", form, "Terbitkan Semua", () -> {
            final LocalDate bulan = periode.getPeriode();
            final LocalDate tempo = jatuhTempo.ambil("Jatuh tempo");
            boolean yakin = DialogKonfirmasi.tanya(form, "Konfirmasi Terbitkan Semua",
                    "Terbitkan tagihan " + InputPeriode.format(bulan) + " untuk semua sewa aktif\n"
                            + "yang belum ditagih, dengan jatuh tempo " + InputTanggal.format(tempo) + "?",
                    "Terbitkan");
            dipilih[0] = bulan;
            return yakin ? () -> tagihanController.terbitkanSemua(bulan, tempo) : null;
        });
        if (dialog.tampilkan()) {
            int jumlah = (Integer) dialog.getHasil();
            tampilkanPeriode(dipilih[0]);
            Pesan.info(this, jumlah == 0
                    ? "Tidak ada tagihan baru. Semua sewa aktif sudah ditagih untuk " + InputPeriode.format(dipilih[0])
                            + ",\natau sewanya baru mulai setelah periode itu."
                    : jumlah + " tagihan " + InputPeriode.format(dipilih[0]) + " berhasil diterbitkan.");
        }
    }

    private void terapkanDenda() {
        final LocalDate hariIni = LocalDate.now();
        boolean yakin = DialogKonfirmasi.tanyaBahaya(this, "Konfirmasi Terapkan Denda",
                "Tambahkan denda " + FormatAngka.rupiah(Dendaable.DENDA_TETAP) + " ke semua tagihan (semua periode)\n"
                        + "yang belum lunas dan lewat jatuh tempo per " + InputTanggal.format(hariIni) + "?\n"
                        + "Tagihan yang sudah kena denda dilewati. Denda tidak bisa dibatalkan.",
                "Terapkan");
        if (!yakin) {
            return;
        }
        btnDenda.setEnabled(false);
        TugasLatar.jalankan(() -> tagihanController.terapkanDenda(hariIni), jumlah -> {
            btnDenda.setEnabled(true);
            muatUlang();
            Pesan.info(this, jumlah == 0 ? "Tidak ada tagihan yang perlu dikenai denda."
                    : jumlah + " tagihan dikenai denda.");
        }, ex -> {
            btnDenda.setEnabled(true);
            Pesan.kesalahan(this, ex);
        });
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------

    /**
     * Bulan ini, atau bulan depan jika tanggal 10 sudah lewat: backend menolak
     * jatuh tempo yang lebih awal dari hari ini.
     */
    private static LocalDate periodeAwal() {
        LocalDate hariIni = LocalDate.now();
        LocalDate bulanIni = hariIni.withDayOfMonth(1);
        return hariIni.getDayOfMonth() <= TANGGAL_JATUH_TEMPO ? bulanIni : bulanIni.plusMonths(1);
    }

    /** Jatuh tempo ikut menjadi tanggal 10 saat periode diganti, kecuali sudah diubah pengguna. */
    private static InputTanggal buatJatuhTempo(InputPeriode periode) {
        final LocalDate[] bawaan = {periode.getPeriode().withDayOfMonth(TANGGAL_JATUH_TEMPO)};
        InputTanggal input = new InputTanggal(bawaan[0]);
        periode.saatBerubah(() -> {
            try {
                LocalDate baru = periode.getPeriode().withDayOfMonth(TANGGAL_JATUH_TEMPO);
                if (input.ambil("Jatuh tempo").equals(bawaan[0])) {
                    input.setTanggal(baru);
                }
                bawaan[0] = baru;
            } catch (IllegalArgumentException ex) {
                // Tahun/tanggal sedang diketik dan belum benar; pesannya muncul saat disimpan.
            }
        });
        return input;
    }

    /** Mengarahkan filter ke periode yang baru diterbitkan supaya hasilnya langsung terlihat. */
    private void tampilkanPeriode(LocalDate periode) {
        bar.setStatus(SEMUA);
        filterPeriode.setPeriode(periode);
        muatUlang();
    }
}
