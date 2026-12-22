package kos.view.grafik;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import kos.util.FormatAngka;
import kos.util.Tema;

/**
 * Batang horizontal bertumpuk (100%): tiap baris dibagi menjadi segmen sesuai
 * porsinya, misalnya tagihan lunas / cicil / belum lunas. Di bawahnya ada
 * legenda berisi jumlah tiap segmen (dari semua baris); persen ditulis di
 * dalam segmen jika muat.
 *
 * Lebar segmen = lebar batang x (nilai segmen / total baris).
 */
public class StackedBarChart extends KomponenGrafik {

    private static final long serialVersionUID = 1L;

    /** baris -> (segmen -> nilai). Semua baris memakai urutan segmen yang sama. */
    private final Map<String, Map<String, Double>> data = new LinkedHashMap<>();
    private final List<String> segmen = new ArrayList<>();
    private Color[] warnaSeri = {Tema.DASH_HIJAU, Tema.DASH_KUNING, Tema.DASH_MERAH};
    private String satuan = "";

    /**
     * @param baris nama baris -> (nama segmen -> nilai). Urutan segmen diambil
     *              dari baris pertama (pakai LinkedHashMap).
     */
    public void setData(Map<String, ? extends Map<String, ? extends Number>> baris) {
        data.clear();
        segmen.clear();
        if (baris != null) {
            for (Map.Entry<String, ? extends Map<String, ? extends Number>> b : baris.entrySet()) {
                Map<String, Double> isi = new LinkedHashMap<>();
                for (Map.Entry<String, ? extends Number> s : b.getValue().entrySet()) {
                    isi.put(s.getKey(), s.getValue() == null ? 0d : Math.max(0, s.getValue().doubleValue()));
                    if (!segmen.contains(s.getKey())) {
                        segmen.add(s.getKey());
                    }
                }
                data.put(b.getKey(), isi);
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

    /** Satuan di legenda, misalnya "tagihan". */
    public void setSatuan(String satuan) {
        this.satuan = satuan == null ? "" : satuan;
        repaint();
    }

    private double totalSemua() {
        double t = 0;
        for (Map<String, Double> isi : data.values()) {
            for (double v : isi.values()) {
                t += v;
            }
        }
        return t;
    }

    @Override
    protected boolean isKosong() {
        return totalSemua() <= 0;
    }

    @Override
    protected void gambar(Graphics2D g2, int w, int h) {
        int jumlahSegmen = segmen.size();

        // Tinggi legenda: satu kolom per segmen (angka besar + nama kecil).
        double tinggiLegenda = Math.min(64, h * 0.45);
        double tinggiAreaBatang = h - tinggiLegenda - 6;
        int jumlahBaris = data.size();

        g2.setFont(Tema.FONT_DASH_KECIL.deriveFont(12f));
        FontMetrics fm = g2.getFontMetrics();
        int lebarLabelBaris = 0;
        if (jumlahBaris > 1) {
            for (String b : data.keySet()) {
                lebarLabelBaris = Math.max(lebarLabelBaris, fm.stringWidth(b));
            }
            lebarLabelBaris += 10;
        }

        double tinggiBatang = Math.min(42, tinggiAreaBatang / jumlahBaris * 0.6);
        double jarakBaris = tinggiAreaBatang / jumlahBaris;
        double kiri = lebarLabelBaris;
        double lebar = w - kiri - 2;

        int indeks = 0;
        for (Map.Entry<String, Map<String, Double>> b : data.entrySet()) {
            double y = jarakBaris * indeks + (jarakBaris - tinggiBatang) / 2;
            double totalBaris = 0;
            for (double v : b.getValue().values()) {
                totalBaris += v;
            }
            if (jumlahBaris > 1) {
                g2.setColor(Tema.DASH_TEKS);
                g2.drawString(b.getKey(), 0, (float) (y + (tinggiBatang + fm.getAscent()) / 2 - 2));
            }
            g2.setColor(Tema.DASH_TRACK);
            g2.fill(new Rectangle2D.Double(kiri, y, lebar, tinggiBatang));

            double x = kiri;
            for (int s = 0; s < jumlahSegmen && totalBaris > 0; s++) {
                Double v = b.getValue().get(segmen.get(s));
                if (v == null || v <= 0) {
                    continue;
                }
                double lebarSeg = lebar * v / totalBaris;
                Color warna = warnaSeri[s % warnaSeri.length];
                g2.setPaint(new GradientPaint(0, (float) y, warna, 0, (float) (y + tinggiBatang),
                        GrafikUtil.transparan(warna, 110)));
                g2.fill(new Rectangle2D.Double(x, y, lebarSeg, tinggiBatang));

                // Persen di dalam segmen jika muat.
                String persen = FormatAngka.persen(100 * v / totalBaris);
                if (fm.stringWidth(persen) + 8 < lebarSeg && tinggiBatang >= fm.getAscent() + 2) {
                    g2.setColor(Tema.DASH_LATAR);
                    GrafikUtil.tulisTengah(g2, persen, x + lebarSeg / 2, y + (tinggiBatang + fm.getAscent()) / 2 - 2);
                }
                x += lebarSeg;
            }
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(GrafikUtil.transparan(Tema.DASH_CYAN, 110));
            g2.draw(new Rectangle2D.Double(kiri, y, lebar, tinggiBatang));
            indeks++;
        }

        // Legenda: kolom sama lebar.
        double yLeg = h - tinggiLegenda;
        double lebarKolom = (double) w / Math.max(1, jumlahSegmen);
        Font fAngka = new Font(Tema.NAMA_FONT_ANGKA, Font.BOLD, 12);
        for (int s = 0; s < jumlahSegmen; s++) {
            double total = 0;
            for (Map<String, Double> isi : data.values()) {
                Double v = isi.get(segmen.get(s));
                total += v == null ? 0 : v;
            }
            Color warna = warnaSeri[s % warnaSeri.length];
            double x0 = lebarKolom * s;
            String angka = FormatAngka.angka(total);
            g2.setFont(GrafikUtil.fontPas(g2, fAngka, angka, lebarKolom - 12, tinggiLegenda * 0.5, 30f));
            FontMetrics fa = g2.getFontMetrics();
            double baselineAngka = yLeg + fa.getAscent();
            g2.setColor(warna);
            GrafikUtil.tulisTengah(g2, angka, x0 + lebarKolom / 2, baselineAngka);

            g2.setFont(Tema.FONT_DASH_KECIL);
            FontMetrics fk = g2.getFontMetrics();
            String nama = segmen.get(s);
            g2.setColor(Tema.DASH_TEKS_REDUP);
            GrafikUtil.tulisTengah(g2, GrafikUtil.potong(nama, fk, (int) lebarKolom - 4),
                    x0 + lebarKolom / 2, Math.min(h - 2, baselineAngka + fk.getHeight() + 2));
        }
        if (!satuan.isEmpty() && jumlahSegmen > 0) {
            // Satuan cukup sekali, di pojok kanan atas legenda.
            g2.setFont(Tema.FONT_DASH_KECIL);
            g2.setColor(GrafikUtil.transparan(Tema.DASH_TEKS_REDUP, 160));
            GrafikUtil.tulisKanan(g2, "dalam " + satuan, w - 2, yLeg - 4);
        }
    }
}
