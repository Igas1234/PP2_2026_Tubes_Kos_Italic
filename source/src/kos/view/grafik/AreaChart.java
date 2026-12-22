package kos.view.grafik;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;

import javax.swing.ToolTipManager;

import kos.util.FormatAngka;
import kos.util.Tema;

/**
 * Grafik garis dengan area terisi gradasi (misalnya pendapatan per bulan).
 * Arahkan mouse ke titik untuk melihat nilai tepatnya (tooltip).
 */
public class AreaChart extends KomponenGrafik {

    private static final long serialVersionUID = 1L;
    private static final int GARIS_BANTU = 4;

    private final List<String> label = new ArrayList<>();
    private final List<Double> nilai = new ArrayList<>();
    private Color warna = Tema.DASH_CYAN;
    private DoubleFunction<String> formatSumbu = FormatAngka::angka;
    private DoubleFunction<String> formatNilai = FormatAngka::angka;

    /** Posisi x tiap titik pada gambar terakhir (untuk tooltip). */
    private double[] posisiX = new double[0];

    public AreaChart() {
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    /** @param label label sumbu X (urut kiri ke kanan); @param nilai nilai tiap label */
    public void setData(List<String> label, List<? extends Number> nilai) {
        this.label.clear();
        this.nilai.clear();
        if (label != null && nilai != null) {
            int n = Math.min(label.size(), nilai.size());
            for (int i = 0; i < n; i++) {
                this.label.add(label.get(i));
                Number v = nilai.get(i);
                this.nilai.add(v == null ? 0d : v.doubleValue());
            }
        }
        repaint();
    }

    public void setWarna(Color warna) {
        this.warna = warna;
        repaint();
    }

    /** Format angka di sumbu Y (misalnya FormatAngka::rupiahSingkat). */
    public void setFormatSumbu(DoubleFunction<String> format) {
        this.formatSumbu = format;
        repaint();
    }

    /** Format angka di tooltip dan label titik terakhir (misalnya FormatAngka::rupiah). */
    public void setFormatNilai(DoubleFunction<String> format) {
        this.formatNilai = format;
    }

    @Override
    protected boolean isKosong() {
        return nilai.isEmpty();
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        if (isKosong() || posisiX.length != nilai.size()) {
            return null;
        }
        int terdekat = 0;
        for (int i = 1; i < posisiX.length; i++) {
            if (Math.abs(posisiX[i] - e.getX()) < Math.abs(posisiX[terdekat] - e.getX())) {
                terdekat = i;
            }
        }
        return label.get(terdekat) + ": " + formatNilai.apply(nilai.get(terdekat));
    }

    @Override
    protected void gambar(Graphics2D g2, int w, int h) {
        int n = nilai.size();
        double maksData = 0;
        for (double v : nilai) {
            maksData = Math.max(maksData, v);
        }
        double maksSumbu = GrafikUtil.batasAtasRapi(maksData, GARIS_BANTU, false);

        g2.setFont(Tema.FONT_DASH_KECIL);
        FontMetrics fm = g2.getFontMetrics();
        int lebarSumbu = 0;
        for (int i = 0; i <= GARIS_BANTU; i++) {
            lebarSumbu = Math.max(lebarSumbu, fm.stringWidth(formatSumbu.apply(maksSumbu * i / GARIS_BANTU)));
        }
        double kiri = lebarSumbu + 8;
        double kanan = w - 10;
        double atas = 16;
        double bawah = h - fm.getHeight() - 4;
        if (kanan - kiri < 20 || bawah - atas < 20) {
            GrafikUtil.gambarKosong(g2, w, h, "Area terlalu kecil");
            return;
        }

        // Garis bantu horizontal + label sumbu Y.
        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f,
                new float[] {3f, 3f}, 0f));
        for (int i = 0; i <= GARIS_BANTU; i++) {
            double y = bawah - (bawah - atas) * i / GARIS_BANTU;
            g2.setColor(Tema.DASH_GRID);
            g2.draw(new Line2D.Double(kiri, y, kanan, y));
            g2.setColor(Tema.DASH_TEKS_REDUP);
            GrafikUtil.tulisKanan(g2, formatSumbu.apply(maksSumbu * i / GARIS_BANTU), kiri - 6, y + fm.getAscent() / 2.5);
        }

        // Koordinat tiap titik.
        double[] xs = new double[n];
        double[] ys = new double[n];
        for (int i = 0; i < n; i++) {
            xs[i] = n == 1 ? (kiri + kanan) / 2 : kiri + 12 + (kanan - kiri - 24) * i / (n - 1);
            ys[i] = bawah - (bawah - atas) * (nilai.get(i) / maksSumbu);
        }
        posisiX = xs;

        Path2D garis = new Path2D.Double();
        Path2D area = new Path2D.Double();
        area.moveTo(xs[0], bawah);
        for (int i = 0; i < n; i++) {
            if (i == 0) {
                garis.moveTo(xs[i], ys[i]);
            } else {
                garis.lineTo(xs[i], ys[i]);
            }
            area.lineTo(xs[i], ys[i]);
        }
        area.lineTo(xs[n - 1], bawah);
        area.closePath();

        g2.setPaint(new GradientPaint(0, (float) atas, GrafikUtil.transparan(warna, 130),
                0, (float) bawah, GrafikUtil.transparan(warna, 5)));
        g2.fill(area);

        g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(GrafikUtil.transparan(warna, 50));
        g2.draw(garis); // pendar
        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(warna);
        g2.draw(garis);

        // Titik + label sumbu X (dilewati sebagian jika terlalu rapat).
        int lebarLabelMaks = 0;
        for (String l : label) {
            lebarLabelMaks = Math.max(lebarLabelMaks, fm.stringWidth(l));
        }
        double jarak = n > 1 ? (xs[1] - xs[0]) : Double.MAX_VALUE;
        int loncat = Math.max(1, (int) Math.ceil((lebarLabelMaks + 6) / jarak));
        g2.setStroke(new BasicStroke(2f));
        for (int i = 0; i < n; i++) {
            Ellipse2D titik = new Ellipse2D.Double(xs[i] - 3.5, ys[i] - 3.5, 7, 7);
            g2.setColor(Tema.DASH_PANEL);
            g2.fill(titik);
            g2.setColor(warna);
            g2.draw(titik);
            if ((n - 1 - i) % loncat == 0) { // dihitung dari kanan: bulan terakhir selalu tampil
                g2.setColor(Tema.DASH_TEKS_REDUP);
                GrafikUtil.tulisTengah(g2, label.get(i), xs[i], h - 4);
            }
        }

        // Nilai titik terakhir (bulan berjalan) ditulis di atas titiknya.
        String akhir = formatNilai.apply(nilai.get(n - 1));
        g2.setFont(Tema.FONT_DASH_PANEL);
        FontMetrics fb = g2.getFontMetrics();
        double xTeks = Math.min(xs[n - 1] - fb.stringWidth(akhir) / 2.0, kanan - fb.stringWidth(akhir));
        xTeks = Math.max(kiri, xTeks);
        double yTeks = Math.max(fb.getAscent() + 2, ys[n - 1] - 10);
        g2.setColor(GrafikUtil.transparan(Tema.DASH_LATAR, 210));
        g2.fill(new java.awt.geom.Rectangle2D.Double(xTeks - 4, yTeks - fb.getAscent() - 1,
                fb.stringWidth(akhir) + 8, fb.getHeight() + 1));
        g2.setColor(Tema.DASH_TEKS);
        g2.drawString(akhir, (float) xTeks, (float) yTeks);
    }
}
