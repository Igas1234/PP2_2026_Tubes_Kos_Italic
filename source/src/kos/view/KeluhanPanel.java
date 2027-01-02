package kos.view;

import java.awt.Color;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import kos.controller.KeluhanController;
import kos.controller.PerbaikanController;
import kos.controller.SewaController;
import kos.model.Keluhan;
import kos.model.Pengguna;
import kos.model.Perbaikan;
import kos.model.Sewa;
import kos.util.FormatAngka;
import kos.util.Tema;
import kos.view.grafik.PanelKartu;
import kos.view.komponen.BarAksiBaris;
import kos.view.komponen.BarPencarian;
import kos.view.komponen.DialogForm;
import kos.view.komponen.DialogKonfirmasi;
import kos.view.komponen.HalamanDaftar;
import kos.view.komponen.InputRupiah;
import kos.view.komponen.InputTanggal;
import kos.view.komponen.Kolom;
import kos.view.komponen.PanelForm;
import kos.view.komponen.TabelData;
import kos.view.komponen.TugasLatar;
import kos.view.komponen.Tombol;

/**
 * Halaman Keluhan & Perbaikan: daftar keluhan di atas, perbaikan untuk keluhan terpilih di bawah.
 *
 * Status tidak pernah diubah langsung dari halaman ini. Status keluhan dan kamar mengikuti
 * PerbaikanController: mulai (baru -> diproses) dan selesaikan (diproses -> selesai).
 */
public class KeluhanPanel extends HalamanDaftar<Keluhan> {

    private static final long serialVersionUID = 1L;

    private final transient KeluhanController keluhanController = new KeluhanController();
    private final transient PerbaikanController perbaikanController = new PerbaikanController();
    private final transient SewaController sewaController = new SewaController();
    /** Petugas yang sedang login; id-nya dicatat di perbaikan. */
    private final transient Pengguna pengguna;
    private final JButton btnTambah = Tombol.utama("Tambah Keluhan");
    private final JButton btnUbah = Tombol.sekunder("Ubah");
    private final JButton btnMulai = Tombol.sekunder("Mulai Perbaikan");
    private final JButton btnSelesaikan = Tombol.sekunder("Selesaikan");
    private final TabelData<Perbaikan> tabelPerbaikan = new TabelData<>(List.of(
            Kolom.tengah("Tanggal Mulai", 110, p -> InputTanggal.format(p.getTanggalMulai())),
            Kolom.tengah("Tanggal Selesai", 115, p -> InputTanggal.format(p.getTanggalSelesai())),
            Kolom.teks("Petugas", 140, Perbaikan::getNamaPetugas),
            Kolom.teks("Tindakan", 165, Perbaikan::getTindakan),
            Kolom.kanan("Biaya", 85, p -> FormatAngka.rupiah(p.getBiaya()))));
    private final PanelKartu kartuPerbaikan = new PanelKartu("Perbaikan", tabelPerbaikan);
    /** Perbaikan yang belum selesai milik keluhan terpilih, atau null. */
    private transient Perbaikan berjalan;
    /** Alasan Selesaikan belum bisa dipakai selama {@link #berjalan} masih null. */
    private String statusPerbaikan = "";
    private final BarAksiBaris<Keluhan> barAksi;
    /** Nomor permintaan perbaikan terakhir; hasil dari pilihan sebelumnya diabaikan. */
    private int permintaanPerbaikan;

    public KeluhanPanel(Pengguna pengguna) {
        super("Keluhan & Perbaikan", "Laporan kerusakan dari penghuni dan tindak lanjutnya",
                "Daftar Keluhan", "keluhan", new BarPencarian(),
                List.of(
                        Kolom.tengah("Tanggal Lapor", 110, k -> InputTanggal.format(k.getTanggalLapor())),
                        Kolom.teks("Penghuni", 150, Keluhan::getNamaPenghuni),
                        Kolom.teks("Kamar", 65, Keluhan::getNomorKamar),
                        Kolom.teks("Deskripsi", 300, Keluhan::getDeskripsi),
                        Kolom.status("Prioritas", 80, Keluhan::getPrioritas, k -> warnaPrioritas(k.getPrioritas())),
                        Kolom.status("Status", 80, Keluhan::getStatus, k -> warnaStatus(k.getStatus()))));
        this.pengguna = pengguna;
        bar.tambahFilterStatus("Semua", Keluhan.STATUS_BARU, Keluhan.STATUS_DIPROSES, Keluhan.STATUS_SELESAI);
        bar.tambahTombolCari("Cari");
        tambahAksiHeader(btnTambah);
        tabel.setKunci(Keluhan::getIdKeluhan);
        barAksi = new BarAksiBaris<>(tabel, "mengubah keluhan atau mengelola perbaikannya",
                k -> "Kamar " + k.getNomorKamar() + " - " + k.getNamaPenghuni())
                .tambah(btnUbah, KeluhanPanel::alasanBukanBaru, this::tampilkanUbah)
                .tambah(btnMulai, KeluhanPanel::alasanBukanBaru, this::tampilkanMulai)
                .tambah(btnSelesaikan, this::alasanTidakBisaSelesaikan, k -> tampilkanSelesaikan(k, berjalan));
        pasangBarAksi(barAksi);
        tabelPerbaikan.setHanyaBaca();
        pasangRincian(kartuPerbaikan);

        tabel.saatPilihanBerubah(() -> muatPerbaikan(tabel.getTerpilih()));
        tabel.saatKlikGanda(btnUbah::doClick); // tidak melakukan apa-apa jika Ubah sedang nonaktif
        btnTambah.addActionListener(e -> bukaTambah());
        muatPerbaikan(null);
        muatUlang();
    }

    /** Sama dengan grafik Dashboard: baru merah, diproses oranye, selesai hijau. */
    private static Color warnaStatus(String status) {
        return switch (status) {
            case Keluhan.STATUS_SELESAI -> Tema.DASH_HIJAU;
            case Keluhan.STATUS_DIPROSES -> Tema.DASH_ORANYE;
            default -> Tema.DASH_MERAH;
        };
    }

    private static Color warnaPrioritas(String prioritas) {
        return switch (prioritas) {
            case "tinggi" -> Tema.DASH_MERAH;
            case "sedang" -> Tema.DASH_ORANYE;
            default -> Tema.DASH_TEKS_REDUP;
        };
    }

    @Override
    protected Callable<List<Keluhan>> siapkanPencarian() {
        final String status = bar.getStatus();
        return () -> keluhanController.cari(status);
    }

    /** Dipanggil setiap pilihan di tabel keluhan berubah (juga saat tabel dimuat ulang). */
    private void muatPerbaikan(Keluhan keluhan) {
        final int nomor = ++permintaanPerbaikan;
        berjalan = null;
        statusPerbaikan = "Memuat data perbaikan...";
        barAksi.perbarui();
        if (keluhan == null) {
            kartuPerbaikan.setKeterangan("");
            tabelPerbaikan.setPesan("Pilih keluhan di atas untuk melihat rinciannya");
            return;
        }
        kartuPerbaikan.setKeterangan("Kamar " + keluhan.getNomorKamar() + " - " + keluhan.getNamaPenghuni());
        TugasLatar.jalankan(() -> perbaikanController.perbaikanUntukKeluhan(keluhan.getIdKeluhan()), daftar -> {
            if (nomor != permintaanPerbaikan) {
                return;
            }
            if (daftar.isEmpty()) {
                tabelPerbaikan.setPesan("Belum ada perbaikan");
            } else {
                tabelPerbaikan.setData(daftar);
            }
            berjalan = daftar.stream().filter(p -> !p.isSelesai()).findFirst().orElse(null);
            statusPerbaikan = "Tidak ada perbaikan yang sedang berjalan";
            barAksi.perbarui();
        }, ex -> {
            if (nomor == permintaanPerbaikan) {
                tabelPerbaikan.setPesan("Gagal memuat perbaikan");
                statusPerbaikan = "Data perbaikan gagal dimuat, klik Cari untuk mencoba lagi";
                barAksi.perbarui();
                Pesan.kesalahan(this, ex);
            }
        });
    }

    // ------------------------------------------------------------------
    // Alasan aksi tidak boleh (null = boleh), ditampilkan BarAksiBaris
    // ------------------------------------------------------------------

    /** Berlaku untuk Ubah dan Mulai Perbaikan: keduanya hanya untuk keluhan baru. */
    private static String alasanBukanBaru(Keluhan k) {
        return switch (k.getStatus()) {
            case Keluhan.STATUS_BARU -> null;
            case Keluhan.STATUS_DIPROSES -> "Keluhan sudah diproses, tidak bisa diubah";
            default -> "Keluhan sudah selesai, tidak ada aksi lagi";
        };
    }

    private String alasanTidakBisaSelesaikan(Keluhan k) {
        return switch (k.getStatus()) {
            case Keluhan.STATUS_BARU -> "Perbaikan belum dimulai, belum bisa diselesaikan";
            case Keluhan.STATUS_DIPROSES -> berjalan == null ? statusPerbaikan : null;
            default -> "Keluhan sudah selesai, tidak ada aksi lagi";
        };
    }

    // ------------------------------------------------------------------
    // Tambah & ubah keluhan
    // ------------------------------------------------------------------

    private void bukaTambah() {
        btnTambah.setEnabled(false);
        TugasLatar.jalankan(sewaController::sewaAktif, daftarSewa -> {
            btnTambah.setEnabled(true);
            if (daftarSewa.isEmpty()) {
                Pesan.info(this, "Belum ada sewa aktif. Keluhan hanya bisa dicatat untuk sewa aktif.");
            } else {
                tampilkanTambah(daftarSewa);
            }
        }, ex -> {
            btnTambah.setEnabled(true);
            Pesan.kesalahan(this, ex);
        });
    }

    private void tampilkanTambah(List<Sewa> daftarSewa) {
        JComboBox<Sewa> cmbSewa = new JComboBox<>(daftarSewa.toArray(new Sewa[0])); // "101 - Andi Pratama"
        cmbSewa.setSelectedIndex(-1);
        InputTanggal tglLapor = new InputTanggal(LocalDate.now());
        JTextArea txtDeskripsi = areaTeks(null);
        JComboBox<String> cmbPrioritas = comboPrioritas("sedang");

        PanelForm form = new PanelForm()
                .tambahBaris("Pelapor", cmbSewa)
                .tambahCatatan("Hanya penghuni dengan sewa aktif.")
                .tambahBaris("Tanggal Lapor", tglLapor)
                .tambahBaris("Deskripsi", new JScrollPane(txtDeskripsi))
                .tambahBaris("Prioritas", cmbPrioritas);

        DialogForm dialog = new DialogForm(this, "Tambah Keluhan", form, "Simpan", () -> {
            Sewa sewa = (Sewa) cmbSewa.getSelectedItem();
            Keluhan k = new Keluhan();
            k.setIdSewa(sewa == null ? 0 : sewa.getIdSewa()); // 0 -> "Sewa (pelapor) wajib dipilih."
            k.setTanggalLapor(tglLapor.ambil("Tanggal lapor"));
            k.setDeskripsi(txtDeskripsi.getText());
            k.setPrioritas((String) cmbPrioritas.getSelectedItem());
            return () -> keluhanController.tambah(k);
        });
        if (dialog.tampilkan()) {
            muatUlang();
            Pesan.info(this, "Keluhan berhasil dicatat dengan status baru.");
        }
    }

    private void tampilkanUbah(Keluhan lama) {
        JTextArea txtDeskripsi = areaTeks(lama.getDeskripsi());
        JComboBox<String> cmbPrioritas = comboPrioritas(lama.getPrioritas());
        PanelForm form = new PanelForm()
                .tambahBaris("Pelapor", teks(lama.getNomorKamar() + " - " + lama.getNamaPenghuni()))
                .tambahBaris("Tanggal Lapor", teks(InputTanggal.format(lama.getTanggalLapor())))
                .tambahBaris("Deskripsi", new JScrollPane(txtDeskripsi))
                .tambahBaris("Prioritas", cmbPrioritas);

        DialogForm dialog = new DialogForm(this, "Ubah Keluhan", form, "Simpan", () -> {
            Keluhan k = new Keluhan();
            k.setIdKeluhan(lama.getIdKeluhan());
            k.setDeskripsi(txtDeskripsi.getText());
            k.setPrioritas((String) cmbPrioritas.getSelectedItem());
            return () -> {
                keluhanController.ubah(k);
                return null;
            };
        });
        if (dialog.tampilkan()) {
            muatUlang();
            Pesan.info(this, "Keluhan berhasil diubah.");
        }
    }

    // ------------------------------------------------------------------
    // Mulai & selesaikan perbaikan
    // ------------------------------------------------------------------

    private void tampilkanMulai(Keluhan keluhan) {
        InputTanggal tglMulai = new InputTanggal(LocalDate.now());
        JTextArea txtTindakan = areaTeks(null);
        PanelForm form = formPerbaikan(keluhan)
                .tambahBaris("Tanggal Mulai", tglMulai)
                .tambahBaris("Tindakan (opsional)", new JScrollPane(txtTindakan));

        DialogForm dialog = new DialogForm(this, "Mulai Perbaikan", form, "Mulai Perbaikan", () -> {
            final LocalDate mulai = tglMulai.ambil("Tanggal mulai");
            final String tindakan = txtTindakan.getText();
            final int idPengguna = pengguna.getIdPengguna();
            boolean yakin = DialogKonfirmasi.tanya(form, "Konfirmasi Mulai Perbaikan",
                    "Mulai perbaikan kamar " + keluhan.getNomorKamar() + " per " + InputTanggal.format(mulai) + "?\n"
                            + "Keluhan menjadi diproses dan status kamar menjadi perbaikan.",
                    "Mulai Perbaikan");
            return yakin ? () -> perbaikanController.mulai(keluhan.getIdKeluhan(), mulai, tindakan, idPengguna) : null;
        });
        if (dialog.tampilkan()) {
            muatUlang();
            Pesan.info(this, "Perbaikan dimulai. Status kamar " + keluhan.getNomorKamar() + " sekarang perbaikan.");
        }
    }

    private void tampilkanSelesaikan(Keluhan keluhan, Perbaikan perbaikan) {
        InputTanggal tglSelesai = new InputTanggal(LocalDate.now());
        JTextArea txtTindakan = areaTeks(perbaikan.getTindakan());
        InputRupiah txtBiaya = new InputRupiah(26);
        PanelForm form = formPerbaikan(keluhan)
                .tambahBaris("Tanggal Mulai", teks(InputTanggal.format(perbaikan.getTanggalMulai())))
                .tambahBaris("Tanggal Selesai", tglSelesai)
                .tambahBaris("Tindakan", new JScrollPane(txtTindakan))
                .tambahCatatan("Kosongkan untuk memakai catatan awal.")
                .tambahBaris("Biaya (Rp)", txtBiaya)
                .tambahCatatan("Isi 0 jika tidak ada biaya.");

        DialogForm dialog = new DialogForm(this, "Selesaikan Perbaikan", form, "Selesaikan", () -> {
            final LocalDate selesai = tglSelesai.ambil("Tanggal selesai");
            final String tindakan = txtTindakan.getText();
            final BigDecimal biaya = txtBiaya.ambil("Biaya");
            if (biaya == null) {
                throw new IllegalArgumentException("Biaya wajib diisi (boleh 0).");
            }
            boolean yakin = DialogKonfirmasi.tanya(form, "Konfirmasi Selesaikan Perbaikan",
                    "Selesaikan perbaikan kamar " + keluhan.getNomorKamar() + " per " + InputTanggal.format(selesai)
                            + "\ndengan biaya " + FormatAngka.rupiah(biaya) + "?\n"
                            + "Perbaikan yang sudah selesai tidak bisa diubah lagi.",
                    "Selesaikan");
            return yakin ? () -> {
                perbaikanController.selesaikan(perbaikan.getIdPerbaikan(), selesai, tindakan, biaya);
                return null;
            } : null;
        });
        if (dialog.tampilkan()) {
            muatUlang();
            Pesan.info(this, "Perbaikan selesai. Status keluhan dan kamar sudah diperbarui.");
        }
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------

    private static PanelForm formPerbaikan(Keluhan keluhan) {
        JTextArea deskripsi = areaTeks(keluhan.getDeskripsi());
        deskripsi.setEditable(false);
        deskripsi.setFocusable(false);
        return new PanelForm()
                .tambahBaris("Kamar", teks(keluhan.getNomorKamar() + " - " + keluhan.getNamaPenghuni()))
                .tambahBaris("Tanggal Lapor", teks(InputTanggal.format(keluhan.getTanggalLapor())))
                .tambahBaris("Keluhan", new JScrollPane(deskripsi));
    }

    private static JTextArea areaTeks(String isi) {
        JTextArea area = new JTextArea(isi, 3, 30);
        area.setFont(Tema.FONT_BIASA);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    /** Label data di form; "html.disable" supaya nama berisi "<html>" tampil apa adanya. */
    private static JComponent teks(String isi) {
        JLabel label = new JLabel();
        label.putClientProperty("html.disable", Boolean.TRUE);
        label.setFont(Tema.FONT_BIASA);
        label.setText(isi);
        return label;
    }

    private static JComboBox<String> comboPrioritas(String terpilih) {
        JComboBox<String> combo = new JComboBox<>(new String[] {"rendah", "sedang", "tinggi"});
        combo.setSelectedItem(terpilih);
        return combo;
    }
}
