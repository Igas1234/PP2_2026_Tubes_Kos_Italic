package kos.view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;

import kos.model.Aktivitas;
import kos.util.FormatAngka;
import kos.util.Tema;
import kos.view.grafik.AreaChart;
import kos.view.grafik.BarChart;
import kos.view.grafik.DaftarAktivitas;
import kos.view.grafik.DonutChart;
import kos.view.grafik.GaugeChart;
import kos.view.grafik.JamDigital;
import kos.view.grafik.KartuAngka;
import kos.view.grafik.KomponenGrafik;
import kos.view.grafik.PanelBingkai;
import kos.view.grafik.StackedBarChart;
import kos.view.grafik.SumberDataContoh;
import kos.view.grafik.SumberDataDashboard;

/**
 * Halaman Dashboard bergaya "command center" (tema gelap).
 *
 * Alur data: tombol/timer -> {@link #muatData(boolean)} -> SwingWorker memanggil
 * {@link SumberDataDashboard} di thread latar -> hasilnya (satu objek
 * {@link DataDashboard}) diterapkan ke semua grafik di EDT lewat done().
 * Tidak ada SQL di sini; data asli nanti datang dari DashboardController.
 */
public class DashboardPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int JEDA_REFRESH_MS = 60_000;
    private static final int JUMLAH_BULAN_PENDAPATAN = 6;
    private static final int BATAS_AKTIVITAS = 8;
    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter FORMAT_BULAN_PENDEK =
            DateTimeFormatter.ofPattern("MMM yy", FormatAngka.INDONESIA);
    private static final DateTimeFormatter FORMAT_BULAN =
            DateTimeFormatter.ofPattern("MMMM yyyy", FormatAngka.INDONESIA);

    // SEMENTARA: ganti baris ini menjadi  new SumberDataController()  setelah
    // DashboardController (Danny) selesai. Hanya baris ini yang perlu diubah di halaman ini.
    private final SumberDataDashboard sumber = new SumberDataContoh();

    private final Timer timerRefresh = new Timer(JEDA_REFRESH_MS, e -> muatData(false));
    private boolean sedangMemuat;
    private boolean pernahBerhasil;

    // Komponen header
    private final JButton btnMuatUlang = new JButton("Muat Ulang");
    private final JLabel lblStatus = new JLabel("Memuat data...");

    // Komponen grafik
    private final JamDigital jam = new JamDigital();
    private final KartuAngka kartuTerisi = new KartuAngka(Tema.DASH_HIJAU);
    private final KartuAngka kartuTagihan = new KartuAngka(Tema.DASH_KUNING);
    private final GaugeChart gaugeHunian = new GaugeChart(true);
    private final GaugeChart gaugeLunas = new GaugeChart(true);
    private final GaugeChart gaugeKeluhan = new GaugeChart(false);
    private final AreaChart areaPendapatan = new AreaChart();
    private final BarChart barKamar = new BarChart();
    private final DonutChart donutKamar = new DonutChart();
    private final BarChart barKeluhan = new BarChart();
    private final StackedBarChart stackTagihan = new StackedBarChart();
    private final DaftarAktivitas daftarAktivitas = new DaftarAktivitas();
    private final KartuAngka kartuTunggakan = new KartuAngka(Tema.DASH_MERAH);
    private final KartuAngka kartuPendapatan = new KartuAngka(Tema.DASH_CYAN);

    private final PanelBingkai bingkaiLunas = new PanelBingkai("TAGIHAN LUNAS BULAN INI", gaugeLunas);
    private final PanelBingkai bingkaiStack = new PanelBingkai("TAGIHAN BULAN INI", stackTagihan);
    private final PanelBingkai bingkaiPendapatan = new PanelBingkai("PENDAPATAN BULAN INI", kartuPendapatan);

    public DashboardPanel() {
        super(new BorderLayout());
        setBackground(Tema.DASH_LATAR);
        aturGrafik();

        add(buatHeader(), BorderLayout.NORTH);
        JScrollPane gulir = new JScrollPane(buatIsi());
        gulir.setBorder(BorderFactory.createEmptyBorder());
        gulir.getViewport().setBackground(Tema.DASH_LATAR);
        gulir.getVerticalScrollBar().setUnitIncrement(16);
        gulir.getHorizontalScrollBar().setUnitIncrement(16);
        add(gulir, BorderLayout.CENTER);

        btnMuatUlang.addActionListener(e -> muatData(true));
        muatData(false);
        timerRefresh.start();
    }

    /** Menghentikan semua timer (auto-refresh & jam). Dipanggil MainMenu saat logout. */
    public void hentikan() {
        timerRefresh.stop();
        jam.hentikan();
    }

    @Override
    public void removeNotify() {
        hentikan(); // pengaman: jendela ditutup/di-dispose tanpa lewat logout
        super.removeNotify();
    }

    // ------------------------------------------------------------------
    // Tata letak
    // ------------------------------------------------------------------

    private void aturGrafik() {
        Color[] warnaKamar = {Tema.DASH_CYAN, Tema.DASH_HIJAU, Tema.DASH_KUNING};     // kosong, terisi, perbaikan
        Color[] warnaKeluhan = {Tema.DASH_MERAH, Tema.DASH_KUNING, Tema.DASH_HIJAU};  // baru, diproses, selesai
        barKamar.setWarnaSeri(warnaKamar);
        donutKamar.setWarnaSeri(warnaKamar);
        donutKamar.setSatuan("kamar");
        barKeluhan.setWarnaSeri(warnaKeluhan);
        stackTagihan.setWarnaSeri(Tema.DASH_HIJAU, Tema.DASH_KUNING, Tema.DASH_MERAH); // lunas, cicil, belum
        stackTagihan.setSatuan("jumlah tagihan");
        areaPendapatan.setWarna(Tema.DASH_CYAN);
        areaPendapatan.setFormatSumbu(FormatAngka::rupiahSingkat);
        areaPendapatan.setFormatNilai(FormatAngka::rupiah);

        aturPesanKosong("Memuat data...");
    }

    /** Pesan yang tampil di grafik selama datanya kosong. */
    private void aturPesanKosong(String pesan) {
        for (KomponenGrafik g : new KomponenGrafik[] {kartuTerisi, kartuTagihan, gaugeHunian, gaugeLunas,
                gaugeKeluhan, areaPendapatan, barKamar, donutKamar, barKeluhan, stackTagihan,
                daftarAktivitas, kartuTunggakan, kartuPendapatan}) {
            g.setPesanKosong(pesan);
        }
    }

    private JComponent buatHeader() {
        JPanel header = new HeaderDashboard();
        header.setLayout(new GridLayout(1, 3)); // 3 kolom sama lebar -> judul tepat di tengah
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 8, 14));

        JPanel kiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        kiri.setOpaque(false);
        Tema.gayaTombolDashboard(btnMuatUlang);
        btnMuatUlang.setToolTipText("Muat ulang data (otomatis setiap 60 detik)");
        lblStatus.setFont(Tema.FONT_DASH_KECIL);
        lblStatus.setForeground(Tema.DASH_TEKS_REDUP);
        // Lebar tetap supaya teks status tidak terpotong saat berganti isi.
        lblStatus.setPreferredSize(new Dimension(
                lblStatus.getFontMetrics(lblStatus.getFont()).stringWidth("Gagal memuat data  ") + 4,
                lblStatus.getFontMetrics(lblStatus.getFont()).getHeight()));
        kiri.add(btnMuatUlang);
        kiri.add(lblStatus);

        JPanel tengah = new JPanel(new BorderLayout());
        tengah.setOpaque(false);
        JLabel judul = new JLabel("KOSAN ITALIC", SwingConstants.CENTER);
        judul.setFont(Tema.FONT_DASH_JUDUL);
        judul.setForeground(Tema.DASH_TEKS);
        JLabel sub = new JLabel("PUSAT PEMANTAUAN KOS", SwingConstants.CENTER);
        sub.setFont(Tema.FONT_DASH_KECIL);
        sub.setForeground(Tema.DASH_CYAN);
        tengah.add(judul, BorderLayout.CENTER);
        tengah.add(sub, BorderLayout.SOUTH);

        JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        kanan.setOpaque(false);
        if (sumber.isDataContoh()) {
            JLabel contoh = new JLabel("DATA CONTOH");
            contoh.setFont(Tema.FONT_DASH_PANEL);
            contoh.setForeground(Tema.DASH_KUNING);
            contoh.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Tema.DASH_KUNING),
                    BorderFactory.createEmptyBorder(3, 8, 3, 8)));
            contoh.setToolTipText("Angka masih contoh; menunggu DashboardController dari backend.");
            kanan.add(contoh);
        }
        // Nama & role pengguna sudah tampil di sidebar MainMenu, jadi tidak diulang di sini.

        header.add(kiri);
        header.add(tengah);
        header.add(kanan);
        return header;
    }

    private JComponent buatIsi() {
        IsiDashboard isi = new IsiDashboard();
        isi.setLayout(new GridBagLayout());
        isi.setBackground(Tema.DASH_LATAR);
        isi.setBorder(BorderFactory.createEmptyBorder(0, 9, 9, 9));

        // Baris atas: jam, 2 kartu angka, 3 gauge.
        JPanel atas = baris(
                sel(new PanelBingkai("WAKTU", jam), 1.35),
                sel(new PanelBingkai("KAMAR TERISI", kartuTerisi), 1.0),
                sel(new PanelBingkai("TAGIHAN BELUM LUNAS", kartuTagihan), 1.0),
                sel(new PanelBingkai("TINGKAT HUNIAN", gaugeHunian), 1.1),
                sel(bingkaiLunas, 1.1),
                sel(new PanelBingkai("KELUHAN TERBUKA", gaugeKeluhan), 1.1));

        // Baris tengah: tren pendapatan + 3 grafik komposisi.
        JPanel tengah = baris(
                sel(new PanelBingkai("PENDAPATAN 6 BULAN TERAKHIR", areaPendapatan), 2.0),
                sel(new PanelBingkai("KAMAR PER STATUS", barKamar), 1.05),
                sel(new PanelBingkai("KOMPOSISI STATUS KAMAR", donutKamar), 1.35),
                sel(new PanelBingkai("KELUHAN PER STATUS", barKeluhan), 1.05));

        // Baris bawah: stacked bar, aktivitas, dua kartu ringkas bertumpuk.
        JPanel kolomKartu = new JPanel(new GridLayout(2, 1, 0, 10));
        kolomKartu.setOpaque(false);
        kolomKartu.setPreferredSize(new Dimension(60, 60));
        kolomKartu.add(new PanelBingkai("TOTAL TUNGGAKAN", kartuTunggakan));
        kolomKartu.add(bingkaiPendapatan);
        JPanel bawah = baris(
                sel(bingkaiStack, 1.5),
                sel(new PanelBingkai("AKTIVITAS TERBARU", daftarAktivitas), 2.3),
                sel(kolomKartu, 1.2));

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.fill = GridBagConstraints.BOTH;
        gc.weightx = 1;
        gc.insets = new Insets(5, 0, 5, 0);
        gc.gridy = 0;
        gc.weighty = 1.0;
        isi.add(atas, gc);
        gc.gridy = 1;
        gc.weighty = 1.25;
        isi.add(tengah, gc);
        gc.gridy = 2;
        gc.weighty = 1.15;
        isi.add(bawah, gc);
        return isi;
    }

    /** Pasangan komponen + bobot lebar. */
    private record Sel(Component komponen, double bobot) {
    }

    private static Sel sel(Component komponen, double bobot) {
        return new Sel(komponen, bobot);
    }

    /** Satu baris panel; lebar tiap panel sebanding dengan bobotnya. */
    private static JPanel baris(Sel... sel) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(60, 60));
        p.setMinimumSize(new Dimension(60, 60));
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridy = 0;
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        for (int i = 0; i < sel.length; i++) {
            gc.gridx = i;
            gc.weightx = sel[i].bobot();
            gc.insets = new Insets(0, i == 0 ? 0 : 5, 0, i == sel.length - 1 ? 0 : 5);
            p.add(sel[i].komponen(), gc);
        }
        return p;
    }

    // ------------------------------------------------------------------
    // Memuat data
    // ------------------------------------------------------------------

    /** Semua angka dashboard dalam satu paket, diisi di thread latar. */
    private static final class DataDashboard {
        YearMonth bulanIni;
        Map<String, Integer> kamarPerStatus;
        int penghuniAktif;
        int tagihanBelumLunas;
        BigDecimal totalTunggakan;
        BigDecimal pendapatanBulanIni;
        int keluhanTerbuka;
        Map<YearMonth, BigDecimal> pendapatanPerBulan;
        Map<String, Integer> keluhanPerStatus;
        Map<String, Integer> tagihanPerStatus;
        double persenTagihanLunas;
        List<Aktivitas> aktivitas;
    }

    /**
     * @param manual true jika dari tombol Muat Ulang: kesalahan ditampilkan
     *               sebagai dialog. Refresh otomatis hanya menulis status, supaya
     *               tidak memunculkan dialog setiap 60 detik saat database mati.
     */
    private void muatData(boolean manual) {
        if (sedangMemuat) {
            return; // jangan menumpuk SwingWorker jika yang sebelumnya belum selesai
        }
        sedangMemuat = true;
        btnMuatUlang.setEnabled(false);
        lblStatus.setText("Memuat data...");
        final YearMonth bulanIni = YearMonth.now();

        new SwingWorker<DataDashboard, Void>() {
            @Override
            protected DataDashboard doInBackground() throws Exception {
                // Thread latar: hanya memanggil sumber data, TIDAK menyentuh komponen Swing.
                DataDashboard d = new DataDashboard();
                d.bulanIni = bulanIni;
                d.kamarPerStatus = sumber.jumlahKamarPerStatus();
                d.penghuniAktif = sumber.jumlahPenghuniAktif();
                d.tagihanBelumLunas = sumber.jumlahTagihanBelumLunas();
                d.totalTunggakan = sumber.totalTunggakan();
                d.pendapatanBulanIni = sumber.pendapatanBulanIni();
                d.keluhanTerbuka = sumber.jumlahKeluhanTerbuka();
                d.pendapatanPerBulan = sumber.pendapatanPerBulan(JUMLAH_BULAN_PENDAPATAN);
                d.keluhanPerStatus = sumber.jumlahKeluhanPerStatus();
                d.tagihanPerStatus = sumber.jumlahTagihanPerStatus(bulanIni);
                d.persenTagihanLunas = sumber.persenTagihanLunas(bulanIni);
                d.aktivitas = sumber.aktivitasTerbaru(BATAS_AKTIVITAS);
                return d;
            }

            @Override
            protected void done() {
                // Kembali di EDT: aman mengisi grafik.
                sedangMemuat = false;
                btnMuatUlang.setEnabled(true);
                try {
                    tampilkan(get());
                    pernahBerhasil = true;
                    lblStatus.setText("Diperbarui " + LocalTime.now().format(FORMAT_JAM));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (Exception ex) {
                    lblStatus.setText("Gagal memuat data");
                    if (!pernahBerhasil) {
                        aturPesanKosong("Belum ada data");
                    }
                    if (manual || !pernahBerhasil) {
                        Pesan.kesalahan(DashboardPanel.this, ex);
                    }
                }
            }
        }.execute();
    }

    /** Dipanggil di EDT: menerjemahkan angka mentah ke setData(...) tiap grafik. */
    private void tampilkan(DataDashboard d) {
        aturPesanKosong("Belum ada data"); // bukan "Memuat data..." lagi
        String namaBulan = d.bulanIni.format(FORMAT_BULAN);

        // --- Kamar ---
        int kosong = nol(d.kamarPerStatus.get("kosong"));
        int terisi = nol(d.kamarPerStatus.get("terisi"));
        int perbaikan = nol(d.kamarPerStatus.get("perbaikan"));
        int totalKamar = kosong + terisi + perbaikan;

        kartuTerisi.setData(String.valueOf(terisi),
                "dari " + totalKamar + " kamar · " + d.penghuniAktif + " penghuni aktif");
        if (totalKamar > 0) {
            double hunian = 100.0 * terisi / totalKamar;
            gaugeHunian.setData(hunian, 100, FormatAngka.persen(hunian), terisi + " dari " + totalKamar + " kamar");
        } else {
            gaugeHunian.setData(Double.NaN, 0, null, null);
        }

        Map<String, Integer> kamar = new LinkedHashMap<>();
        kamar.put("Kosong", kosong);
        kamar.put("Terisi", terisi);
        kamar.put("Perbaikan", perbaikan);
        barKamar.setData(totalKamar > 0 ? kamar : null);
        donutKamar.setData(kamar);

        // --- Tagihan ---
        kartuTagihan.setData(String.valueOf(d.tagihanBelumLunas), "status belum lunas + cicil");
        int lunas = nol(d.tagihanPerStatus.get("lunas"));
        int cicil = nol(d.tagihanPerStatus.get("cicil"));
        int belum = nol(d.tagihanPerStatus.get("belum_lunas"));
        int totalTagihanBulanIni = lunas + cicil + belum;
        if (totalTagihanBulanIni > 0) {
            gaugeLunas.setData(d.persenTagihanLunas, 100, FormatAngka.persen(d.persenTagihanLunas),
                    lunas + " dari " + totalTagihanBulanIni + " tagihan");
        } else {
            gaugeLunas.setData(Double.NaN, 0, null, null); // belum ada tagihan terbit bulan ini
        }
        Map<String, Integer> segmen = new LinkedHashMap<>();
        segmen.put("Lunas", lunas);
        segmen.put("Cicil", cicil);
        segmen.put("Belum lunas", belum);
        Map<String, Map<String, Integer>> stack = new LinkedHashMap<>();
        stack.put(namaBulan, segmen);
        stackTagihan.setData(stack);
        bingkaiStack.setKeterangan(namaBulan);

        // --- Keluhan ---
        int baru = nol(d.keluhanPerStatus.get("baru"));
        int diproses = nol(d.keluhanPerStatus.get("diproses"));
        int selesai = nol(d.keluhanPerStatus.get("selesai"));
        int totalKeluhan = baru + diproses + selesai;
        gaugeKeluhan.setData(d.keluhanTerbuka, Math.max(1, totalKeluhan), String.valueOf(d.keluhanTerbuka),
                totalKeluhan == 0 ? "belum ada keluhan" : "dari " + totalKeluhan + " keluhan");
        Map<String, Integer> keluhan = new LinkedHashMap<>();
        keluhan.put("Baru", baru);
        keluhan.put("Diproses", diproses);
        keluhan.put("Selesai", selesai);
        barKeluhan.setData(keluhan);

        // --- Pendapatan ---
        List<String> label = new ArrayList<>();
        List<BigDecimal> nilai = new ArrayList<>();
        for (Map.Entry<YearMonth, BigDecimal> e : d.pendapatanPerBulan.entrySet()) {
            label.add(e.getKey().format(FORMAT_BULAN_PENDEK));
            nilai.add(e.getValue() == null ? BigDecimal.ZERO : e.getValue());
        }
        areaPendapatan.setData(label, nilai);
        kartuPendapatan.setData(FormatAngka.rupiah(d.pendapatanBulanIni), "uang diterima " + namaBulan);
        kartuTunggakan.setData(FormatAngka.rupiah(d.totalTunggakan),
                d.tagihanBelumLunas + " tagihan belum lunas");

        // --- Aktivitas ---
        List<DaftarAktivitas.Item> item = new ArrayList<>();
        for (Aktivitas a : d.aktivitas) {
            String subjek = nvl(a.getNamaPenghuni()) + " · Kamar " + nvl(a.getNomorKamar());
            if (a.isPembayaran()) {
                String ket = FormatAngka.rupiah(a.getJumlah())
                        + (a.getKeterangan() == null || a.getKeterangan().isBlank() ? "" : " · " + a.getKeterangan());
                item.add(new DaftarAktivitas.Item(a.getTanggal(), "BAYAR", ket, subjek, Tema.DASH_HIJAU));
            } else {
                item.add(new DaftarAktivitas.Item(a.getTanggal(), "KELUHAN", nvl(a.getKeterangan()), subjek,
                        Tema.DASH_KUNING));
            }
        }
        daftarAktivitas.setData(item);
    }

    private static int nol(Integer v) {
        return v == null ? 0 : v;
    }

    private static String nvl(String s) {
        return s == null ? "-" : s;
    }

    // ------------------------------------------------------------------
    // Komponen pembantu khusus halaman ini
    // ------------------------------------------------------------------

    /** Latar header: garis cyan di bawah dengan "tab" trapesium di tengah (di belakang judul). */
    private static final class HeaderDashboard extends JPanel {
        private static final long serialVersionUID = 1L;

        HeaderDashboard() {
            setOpaque(true);
            setBackground(Tema.DASH_LATAR);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                double lebarTab = Math.max(200, Math.min(460, w / 3.0 - 30));
                double x1 = (w - lebarTab) / 2;
                double x2 = x1 + lebarTab;
                double miring = 22;

                Path2D tab = new Path2D.Double();
                tab.moveTo(x1 - miring, 0);
                tab.lineTo(x2 + miring, 0);
                tab.lineTo(x2, h - 4);
                tab.lineTo(x1, h - 4);
                tab.closePath();
                g2.setPaint(new GradientPaint(0, 0, Tema.DASH_PANEL_ATAS, 0, h, Tema.DASH_LATAR));
                g2.fill(tab);

                g2.setStroke(new BasicStroke(1.5f));
                g2.setColor(Tema.DASH_CYAN);
                Path2D garis = new Path2D.Double();
                garis.moveTo(10, h - 4);
                garis.lineTo(x1, h - 4);
                garis.lineTo(x1 - miring, 0);
                garis.moveTo(x2 + miring, 0);
                garis.lineTo(x2, h - 4);
                garis.lineTo(w - 10, h - 4);
                g2.draw(garis);
                g2.setStroke(new BasicStroke(3f));
                g2.draw(new java.awt.geom.Line2D.Double(x1 + 30, h - 4, x2 - 30, h - 4));
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Wadah isi dashboard di dalam JScrollPane. Selama viewport lebih besar dari
     * ukuran minimum, isi mengikuti ukuran viewport (grafik ikut resize). Jika
     * jendela lebih kecil dari minimum, muncul scrollbar alih-alih grafik gepeng.
     */
    private static final class IsiDashboard extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        // Cukup untuk jendela minimum MainMenu (960x600 dikurangi sidebar & header).
        private static final Dimension MINIMUM = new Dimension(720, 470);

        @Override
        public Dimension getPreferredSize() {
            return MINIMUM;
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return MINIMUM;
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientasi, int arah) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientasi, int arah) {
            return orientasi == SwingConstants.VERTICAL ? r.height : r.width;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getParent() instanceof JViewport v && v.getWidth() >= MINIMUM.width;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport v && v.getHeight() >= MINIMUM.height;
        }
    }
}
