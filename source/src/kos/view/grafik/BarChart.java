package kos.view.grafik;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import kos.util.FormatAngka;
import kos.util.Tema;

/**
 * Grafik batang vertikal. Urutan batang = urutan kunci Map
 * (pakai LinkedHashMap). Warna batang ke-i = warna ke-i dari setWarnaSeri.
 */
public class BarChart extends KomponenGrafik {

    private static final long serialVersionUID = 1L;
    private static final int GARIS_BANTU = 4;

    private final List<String> kategori = new ArrayList<>();
    private final List<Double> nilai = new ArrayList<>();
    private Color[] warnaSeri = {Tema.DASH_CYAN};

    public void setData(Map<String, ? extends Number> data) {
        kategori.clear();
        nilai.clear();
        if (data != null) {
            for (Map.Entry<String, ? extends Number> e : data.entrySet()) {
                kategori.add(e.getKey());
                nilai.add(e.getValue() == null ? 0d : e.getValue().doubleValue());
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

    @Override
    protected boolean isKosong() {
        return kategori.isEmpty();
    }

    @Override
    protected void gambar(Graphics2D g2, int w, int h) {
        int n = kategori.size();
        double maksData = 0;
        for (double v : nilai) {
            maksData = Math.max(maksData, v);
        }
        double maksSumbu = GrafikUtil.batasAtasRapi(maksData, GARIS_BANTU, true);

        g2.setFont(Tema.FONT_DASH_KECIL);
        FontMetrics fm = g2.getFontMetrics();
        int lebarSumbu = fm.stringWidth(FormatAngka.angka(maksSumbu));
        double kiri = lebarSumbu + 8;
        double kanan = w - 6;
        double atas = fm.getHeight() + 6; // ruang label nilai di atas batang tertinggi
        double bawah = h - fm.getHeight() - 4;
        if (kanan - kiri < 20 || bawah - atas < 15) {
            GrafikUtil.gambarKosong(g2, w, h, "Area terlalu kecil");
            return;
        }

        g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f,
                new float[] {3f, 3f}, 0f));
        for (int i = 0; i <= GARIS_BANTU; i++) {
            double y = bawah - (bawah - atas) * i / GARIS_BANTU;
            g2.setColor(Tema.DASH_GRID);
            g2.draw(new Line2D.Double(kiri, y, kanan, y));
            g2.setColor(Tema.DASH_TEKS_REDUP);
            GrafikUtil.tulisKanan(g2, FormatAngka.angka(maksSumbu * i / GARIS_BANTU), kiri - 6, y + fm.getAscent() / 2.5);
        }

        double slot = (kanan - kiri) / n;
        double lebarBatang = Math.min(56, slot * 0.55);
        g2.setStroke(new BasicStroke(2f));
        for (int i = 0; i < n; i++) {
            Color warna = warnaSeri[i % warnaSeri.length];
            double v = nilai.get(i);
            double tinggi = (bawah - atas) * (v / maksSumbu);
            double x = kiri + slot * i + (slot - lebarBatang) / 2;
            double y = bawah - tinggi;

            if (tinggi > 0) {
                g2.setPaint(new GradientPaint(0, (float) y, GrafikUtil.transparan(warna, 220),
                        0, (float) bawah, GrafikUtil.transparan(warna, 40)));
                g2.fill(new Rectangle2D.Double(x, y, lebarBatang, tinggi));
                g2.setColor(warna);
                g2.draw(new Line2D.Double(x, y, x + lebarBatang, y)); // tutup atas terang
            }

            g2.setColor(warna);
            GrafikUtil.tulisTengah(g2, FormatAngka.angka(v), x + lebarBatang / 2, y - 5);
            g2.setColor(Tema.DASH_TEKS);
            String teks = GrafikUtil.potong(kategori.get(i), fm, (int) slot - 2);
            GrafikUtil.tulisTengah(g2, teks, x + lebarBatang / 2, h - 4);
        }

        // Garis dasar.
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(GrafikUtil.transparan(Tema.DASH_CYAN, 120));
        g2.draw(new Line2D.Double(kiri, bawah, kanan, bawah));
    }
}
