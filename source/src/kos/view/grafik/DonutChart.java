package kos.view.grafik;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import kos.util.FormatAngka;
import kos.util.Tema;

/**
 * Grafik donat: komposisi tiap bagian terhadap total, lengkap dengan legenda
 * persentase. Legenda di kanan jika area lebar, di bawah jika area tinggi.
 *
 * Sudut tiap irisan = 360 x (nilai / total). Irisan pertama mulai dari
 * jam 12 (90 derajat) dan berputar searah jarum jam (sudut negatif).
 */
public class DonutChart extends KomponenGrafik {

    private static final long serialVersionUID = 1L;
    private static final double CELAH = 2; // derajat jarak antar irisan

    private final List<String> label = new ArrayList<>();
    private final List<Double> nilai = new ArrayList<>();
    private Color[] warnaSeri = {Tema.DASH_CYAN, Tema.DASH_HIJAU, Tema.DASH_KUNING, Tema.DASH_MERAH};
    private String satuan = "";

    public void setData(Map<String, ? extends Number> data) {
        label.clear();
        nilai.clear();
        if (data != null) {
            for (Map.Entry<String, ? extends Number> e : data.entrySet()) {
                label.add(e.getKey());
                nilai.add(e.getValue() == null ? 0d : Math.max(0, e.getValue().doubleValue()));
            }
        }
        repaint();
    }

    public void setWarnaSeri(Color... warna) {
        if (warna != null && warna.length > 0) {
            this.warnaSeri = warna.clone();
        }
        repaint();
    }

    /** Teks kecil di bawah angka total, misalnya "kamar". */
    public void setSatuan(String satuan) {
        this.satuan = satuan == null ? "" : satuan;
        repaint();
    }

    private double total() {
        double t = 0;
        for (double v : nilai) {
            t += v;
        }
        return t;
    }

    @Override
    protected boolean isKosong() {
        return total() <= 0;
    }

    @Override
    protected void gambar(Graphics2D g2, int w, int h) {
        double total = total();
        int n = label.size();
        g2.setFont(Tema.FONT_DASH_KECIL.deriveFont(12f));
        FontMetrics fm = g2.getFontMetrics();
        int tinggiBaris = fm.getHeight() + 4;

        // Lebar legenda yang dibutuhkan agar nama + angka + persen tidak terpotong.
        int lebarLegendaPerlu = 0;
        for (int i = 0; i < n; i++) {
            String kanan = FormatAngka.angka(nilai.get(i)) + "  " + FormatAngka.persen(100 * nilai.get(i) / total);
            lebarLegendaPerlu = Math.max(lebarLegendaPerlu, fm.stringWidth(label.get(i)) + fm.stringWidth(kanan) + 28);
        }
        // Legenda di kanan jika donat masih cukup besar (>= 70 px); kalau tidak, di bawah.
        double dKanan = Math.min(h - 8, w - lebarLegendaPerlu - 18);
        boolean legendaKanan = dKanan >= 70 || (dKanan >= 40 && h - tinggiBaris * n - 10 < 40);
        double d;
        double dx;
        double dy;
        double legX;
        double legY;
        if (legendaKanan) {
            d = dKanan;
            dx = 4;
            dy = (h - d) / 2;
            legX = dx + d + 14;
            legY = (h - tinggiBaris * n) / 2.0;
        } else {
            d = Math.max(20, Math.min(w - 8, h - tinggiBaris * n - 10));
            dx = (w - d) / 2;
            dy = 2;
            legX = 8;
            legY = dy + d + 8;
        }

        double tebal = d * 0.17;
        double rBusur = (d - tebal) / 2;
        double cx = dx + d / 2;
        double cy = dy + d / 2;

        // Lintasan redup di bawah irisan.
        g2.setStroke(new BasicStroke((float) tebal, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g2.setColor(Tema.DASH_TRACK);
        g2.draw(new Arc2D.Double(cx - rBusur, cy - rBusur, rBusur * 2, rBusur * 2, 0, 360, Arc2D.OPEN));

        int jumlahIrisan = 0;
        for (double v : nilai) {
            if (v > 0) {
                jumlahIrisan++;
            }
        }
        double celah = jumlahIrisan > 1 ? CELAH : 0;
        double mulai = 90;
        for (int i = 0; i < n; i++) {
            double v = nilai.get(i);
            if (v <= 0) {
                continue;
            }
            double sapuan = 360 * v / total;
            Color warna = warnaSeri[i % warnaSeri.length];
            Arc2D irisan = new Arc2D.Double(cx - rBusur, cy - rBusur, rBusur * 2, rBusur * 2,
                    mulai - celah / 2, -(sapuan - celah), Arc2D.OPEN);
            g2.setStroke(new BasicStroke((float) (tebal + 5), BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g2.setColor(GrafikUtil.transparan(warna, 45));
            g2.draw(irisan); // pendar
            g2.setStroke(new BasicStroke((float) tebal, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g2.setColor(warna);
            g2.draw(irisan);
            mulai -= sapuan;
        }

        // Total di tengah.
        String teksTotal = FormatAngka.angka(total);
        double rDalam = rBusur - tebal / 2;
        g2.setFont(GrafikUtil.fontPas(g2, new Font(Tema.NAMA_FONT_ANGKA, Font.BOLD, 12), teksTotal,
                rDalam * 1.3, rDalam * 0.75, 40f));
        FontMetrics ft = g2.getFontMetrics();
        g2.setColor(Tema.DASH_TEKS);
        double baselineTotal = cy + ft.getAscent() * (satuan.isEmpty() || rDalam <= 30 ? 0.35 : 0.2);
        GrafikUtil.tulisTengah(g2, teksTotal, cx, baselineTotal);
        if (!satuan.isEmpty() && rDalam > 30) {
            g2.setFont(Tema.FONT_DASH_KECIL);
            g2.setColor(Tema.DASH_TEKS_REDUP);
            GrafikUtil.tulisTengah(g2, satuan, cx, baselineTotal + g2.getFontMetrics().getHeight());
        }

        // Legenda: kotak warna, nama, jumlah, dan persen.
        g2.setFont(Tema.FONT_DASH_KECIL.deriveFont(12f));
        int lebarLegenda = (int) (legendaKanan ? w - legX - 2 : w - 16);
        for (int i = 0; i < n; i++) {
            double y = legY + tinggiBaris * i;
            Color warna = warnaSeri[i % warnaSeri.length];
            g2.setColor(warna);
            g2.fill(new Rectangle2D.Double(legX, y + (tinggiBaris - 10) / 2.0, 10, 10));
            String kanan = FormatAngka.angka(nilai.get(i)) + "  " + FormatAngka.persen(100 * nilai.get(i) / total);
            int lebarKanan = fm.stringWidth(kanan);
            double baseline = y + (tinggiBaris + fm.getAscent()) / 2.0 - 2;
            g2.setColor(Tema.DASH_TEKS);
            String nama = GrafikUtil.potong(label.get(i), fm, Math.max(0, lebarLegenda - lebarKanan - 24));
            g2.drawString(nama, (float) (legX + 16), (float) baseline);
            g2.setColor(warna);
            GrafikUtil.tulisKanan(g2, kanan, legX + lebarLegenda, baseline);
        }
    }
}
