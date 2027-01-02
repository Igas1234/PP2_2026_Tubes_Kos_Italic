package kos.view;

import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import kos.controller.LaporanController;
import kos.report.BarisPendapatan;
import kos.report.BarisTunggakan;
import kos.util.FormatAngka;
import kos.util.Tema;
import kos.view.komponen.BisaMuatUlang;
import kos.view.komponen.InputPeriode;
import kos.view.komponen.InputTanggal;
import kos.view.komponen.Kolom;

/** Halaman Laporan (F6): tab Tunggakan dan Pendapatan, masing-masing bisa dipratinjau dan dicetak. */
public class LaporanPanel extends JPanel implements BisaMuatUlang {

    private static final long serialVersionUID = 1L;

    private final transient LaporanController controller = new LaporanController();
    private final JTabbedPane tab = new JTabbedPane();

    public LaporanPanel() {
        super(new BorderLayout(0, 12));
        setBackground(Tema.DASH_LATAR);
        Tema.padding(this, 18, 22, 16, 22);

        JPanel header = new JPanel(new BorderLayout(0, 2));
        header.setOpaque(false);
        JLabel sub = new JLabel("Laporan tunggakan dan pendapatan, siap dicetak");
        sub.setFont(Tema.FONT_BIASA);
        sub.setForeground(Tema.DASH_TEKS_REDUP);
        header.add(Tema.labelJudul("Laporan"), BorderLayout.NORTH);
        header.add(sub, BorderLayout.SOUTH);

        tab.addTab("Tunggakan", new TabTunggakan());
        tab.addTab("Pendapatan", new TabPendapatan());
        tab.addChangeListener(e -> muatUlang());
        add(header, BorderLayout.NORTH);
        add(tab, BorderLayout.CENTER);
        muatUlang();
    }

    /** Memuat ulang tab yang sedang terbuka. */
    @Override
    public final void muatUlang() {
        ((BisaMuatUlang) tab.getSelectedComponent()).muatUlang();
    }

    private final class TabTunggakan extends TabLaporan<BarisTunggakan> {
        private static final long serialVersionUID = 1L;
        private final InputPeriode periode = new InputPeriode(LocalDate.now(), false);

        TabTunggakan() {
            super("Laporan Tunggakan", "Total Sisa", List.of(
                    Kolom.teks("No Tagihan", 140, BarisTunggakan::getNoTagihan),
                    Kolom.teks("Penghuni", 160, BarisTunggakan::getNamaPenghuni),
                    Kolom.teks("Kamar", 65, BarisTunggakan::getNomorKamar),
                    Kolom.tengah("Jatuh Tempo", 105, b -> InputTanggal.format(b.getJatuhTempo())),
                    Kolom.kanan("Total", 105, b -> FormatAngka.rupiah(b.getTotal())),
                    Kolom.kanan("Dibayar", 105, b -> FormatAngka.rupiah(b.getDibayar())),
                    Kolom.kanan("Sisa", 105, b -> FormatAngka.rupiah(b.getSisa())),
                    Kolom.status("Status", 100, BarisTunggakan::getStatus,
                            b -> TagihanPanel.warnaStatus(b.getStatus()))), 6);
            bar.tambahFilter("Periode:", periode);
            bar.tambahTombolCari("Tampilkan");
            periode.saatBerubah(this::muatUlang);
        }

        @Override
        protected Permintaan<BarisTunggakan> siapkan() {
            final LocalDate bulan = periode.getPeriode();
            return new Permintaan<>("Periode: " + InputPeriode.format(bulan),
                    () -> controller.laporanTunggakan(bulan.getYear(), bulan.getMonthValue()));
        }

        @Override
        protected BigDecimal hitungTotal(List<BarisTunggakan> data) {
            return LaporanController.totalSisa(data);
        }
    }

    private final class TabPendapatan extends TabLaporan<BarisPendapatan> {
        private static final long serialVersionUID = 1L;
        private final InputTanggal dari = new InputTanggal(LocalDate.now().withDayOfMonth(1));
        private final InputTanggal sampai = new InputTanggal(LocalDate.now());

        TabPendapatan() {
            super("Laporan Pendapatan", "Total Pendapatan", List.of(
                    Kolom.teks("Tipe Kamar", 260, BarisPendapatan::getNamaTipe),
                    Kolom.tengah("Jumlah Transaksi", 160, BarisPendapatan::getJumlahTransaksi),
                    Kolom.kanan("Pendapatan", 180, b -> FormatAngka.rupiah(b.getPendapatan()))), 2);
            bar.tambahFilter("Dari:", dari);
            bar.tambahFilter("Sampai:", sampai);
            bar.tambahTombolCari("Tampilkan");
        }

        @Override
        protected Permintaan<BarisPendapatan> siapkan() {
            final LocalDate awal = dari.ambil("Tanggal dari");
            final LocalDate akhir = sampai.ambil("Tanggal sampai");
            return new Permintaan<>("Tanggal: " + InputTanggal.format(awal) + " s.d. " + InputTanggal.format(akhir),
                    () -> controller.laporanPendapatan(awal, akhir));
        }

        @Override
        protected BigDecimal hitungTotal(List<BarisPendapatan> data) {
            return LaporanController.totalPendapatan(data);
        }
    }
}
