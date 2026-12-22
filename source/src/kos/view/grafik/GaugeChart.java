package kos.view.grafik;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

import javax.swing.Timer;

import kos.util.FormatAngka;
import kos.util.Tema;

/**
 * Gauge (speedometer) dengan jarum.
 *
 * Busur gauge berbentuk 240 derajat: mulai di 210 derajat (kiri bawah)
 * dan berputar searah jarum jam sampai -30 derajat (kanan bawah).
 * Sudut di Java2D diukur dari arah jam 3, berlawanan arah jarum jam.
 *
 * Rumus sudut jarum:  rasio = nilai / maks  (dibatasi 0..1)
 *                     sudut = 210 - 240 * rasio
 * Contoh: rasio 0 -> 210 (kiri bawah), 0,5 -> 90 (tegak lurus ke atas),
 *         1 -> -30 (kanan bawah).
 * Titik ujung jarum:  x = cx + cos(sudut) * panjang
 *                     y = cy - sin(sudut) * panjang   (dikurangi karena sumbu y
 *                                                     layar mengarah ke bawah)
 */
public class GaugeChart extends KomponenGrafik {

    private static final long serialVersionUID = 1L;

    private static final double SUDUT_AWAL = 210;
    private static final double SAPUAN = 240;

    private double nilai = Double.NaN;
    private double maks;
    private String teksNilai;
    private String keterangan;
    /** true: makin tinggi makin baik (hijau di kanan). false: kebalikannya. */
    private boolean tinggiBagus = true;

    /** Rasio yang sedang digambar; bergerak pelan menuju rasio target (animasi). */
    private double rasioTampil;
    private final Timer animasi = new Timer(15, e -> langkahAnimasi());

    public GaugeChart(boolean tinggiBagus) {
        this.tinggiBagus = tinggiBagus;
    }

    /**
     * @param nilai      nilai sekarang (misalnya 58,3 atau 2)
     * @param maks       nilai penuh (misalnya 100 untuk persen)
     * @param teksNilai  teks besar di tengah (misalnya "58,3%")
     * @param keterangan teks kecil di bawahnya (misalnya "7 dari 12 kamar")
     */
    public void setData(double nilai, double maks, String teksNilai, String keterangan) {
        this.nilai = nilai;
        this.maks = maks;
        this.teksNilai = teksNilai;
        this.keterangan = keterangan;
        if (!isKosong()) {
            animasi.start();
        }
        repaint();
    }

    public void setTinggiBagus(boolean tinggiBagus) {
        this.tinggiBagus = tinggiBagus;
        repaint();
    }

    @Override
    protected boolean isKosong() {
        return Double.isNaN(nilai) || maks <= 0;
    }

    private double rasioTarget() {
        return Math.max(0, Math.min(1, nilai / maks));
    }

    private void langkahAnimasi() {
        double target = rasioTarget();
        rasioTampil += (target - rasioTampil) * 0.18;
        if (Math.abs(target - rasioTampil) < 0.002) {
            rasioTampil = target;
            animasi.stop();
        }
        repaint();
    }

    @Override
    public void removeNotify() {
        animasi.stop();
        super.removeNotify();
    }

    /** Warna zona untuk rasio tertentu (merah / kuning / hijau). */
    private Color warnaZona(double rasio) {
        double mutu = tinggiBagus ? rasio : 1 - rasio;
        if (mutu < 0.4) {
            return Tema.DASH_MERAH;
        }
        return mutu < 0.7 ? Tema.DASH_KUNING : Tema.DASH_HIJAU;
    }

    /** Sudut (derajat) untuk rasio 0..1. */
    private static double sudut(double rasio) {
        return SUDUT_AWAL - SAPUAN * rasio;
    }

    @Override
    protected void gambar(Graphics2D g2, int w, int h) {
        // Tinggi yang dibutuhkan: r di atas pusat + ~0,8r di bawah pusat (teks).
        double r = Math.max(10, Math.min((w - 12) / 2.0, (h - 6) / 1.8));
        double cx = w / 2.0;
        double cy = 4 + r;
        double tebal = r * 0.14;
        double rBusur = r - tebal / 2;

        // 1) Lintasan (seluruh busur, redup).
        g2.setStroke(new BasicStroke((float) tebal, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g2.setColor(Tema.DASH_TRACK);
        g2.draw(busur(cx, cy, rBusur, 0, 1));

        // 2) Cincin zona tipis di sisi luar: 3 warna agar pembaca tahu arti posisi jarum.
        double rZona = r + tebal * 0.15;
        g2.setStroke(new BasicStroke((float) Math.max(1.5, tebal * 0.22)));
        double[] batas = tinggiBagus ? new double[] {0, 0.4, 0.7, 1} : new double[] {0, 0.3, 0.6, 1};
        for (int i = 0; i < 3; i++) {
            double tengahZona = (batas[i] + batas[i + 1]) / 2;
            g2.setColor(GrafikUtil.transparan(warnaZona(tengahZona), 150));
            g2.draw(busur(cx, cy, rZona, batas[i], batas[i + 1]));
        }

        // 3) Busur nilai (terang), dari 0 sampai posisi jarum.
        Color warnaNilai = warnaZona(rasioTarget());
        if (rasioTampil > 0.001) {
            g2.setStroke(new BasicStroke((float) tebal, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            g2.setColor(warnaNilai);
            g2.draw(busur(cx, cy, rBusur, 0, rasioTampil));
        }

        // 4) Garis skala: 21 garis kecil, setiap garis ke-5 lebih panjang + label.
        double rSkalaLuar = r - tebal - 3;
        float ukuranLabel = (float) Math.max(8, Math.min(11, r * 0.12));
        g2.setFont(Tema.FONT_DASH_KECIL.deriveFont(ukuranLabel));
        for (int i = 0; i <= 20; i++) {
            double rasio = i / 20.0;
            double rad = Math.toRadians(sudut(rasio));
            boolean besar = i % 5 == 0;
            double panjang = besar ? r * 0.10 : r * 0.05;
            double cos = Math.cos(rad);
            double sin = Math.sin(rad);
            g2.setStroke(new BasicStroke(besar ? 1.6f : 1f));
            g2.setColor(besar ? Tema.DASH_TEKS : Tema.DASH_TEKS_REDUP);
            g2.draw(new java.awt.geom.Line2D.Double(
                    cx + cos * rSkalaLuar, cy - sin * rSkalaLuar,
                    cx + cos * (rSkalaLuar - panjang), cy - sin * (rSkalaLuar - panjang)));
            if (besar && r > 45) {
                String label = FormatAngka.angka(maks * rasio);
                double rLabel = rSkalaLuar - panjang - ukuranLabel;
                g2.setColor(Tema.DASH_TEKS_REDUP);
                GrafikUtil.tulisTengah(g2, label, cx + cos * rLabel, cy - sin * rLabel + ukuranLabel / 2.5);
            }
        }

        // 5) Jarum: segitiga ramping dari ekor (di belakang pusat) ke ujung.
        double rad = Math.toRadians(sudut(rasioTampil));
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        double panjangJarum = r - tebal - 6;
        double lebarPangkal = Math.max(2.5, r * 0.045);
        double ekor = r * 0.12;
        Path2D jarum = new Path2D.Double();
        jarum.moveTo(cx + cos * panjangJarum, cy - sin * panjangJarum);           // ujung
        jarum.lineTo(cx - sin * lebarPangkal, cy - cos * lebarPangkal);           // sisi kiri pangkal
        jarum.lineTo(cx - cos * ekor, cy + sin * ekor);                           // ekor
        jarum.lineTo(cx + sin * lebarPangkal, cy + cos * lebarPangkal);           // sisi kanan pangkal
        jarum.closePath();
        g2.setColor(GrafikUtil.transparan(warnaNilai, 70));
        g2.setStroke(new BasicStroke(3f));
        g2.draw(jarum); // pendar
        g2.setColor(Tema.DASH_TEKS);
        g2.fill(jarum);

        // Poros jarum.
        double rPoros = Math.max(4, r * 0.08);
        g2.setColor(Tema.DASH_PANEL);
        g2.fill(new Ellipse2D.Double(cx - rPoros, cy - rPoros, rPoros * 2, rPoros * 2));
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(warnaNilai);
        g2.draw(new Ellipse2D.Double(cx - rPoros, cy - rPoros, rPoros * 2, rPoros * 2));

        // 6) Teks nilai & keterangan di celah bawah busur.
        Font fNilai = GrafikUtil.fontPas(g2, new Font(Tema.NAMA_FONT_ANGKA, Font.BOLD, 12), teksNilai,
                r * 1.3, r * 0.34, 34f);
        g2.setFont(fNilai);
        double baselineNilai = cy + Math.max(r * 0.3, rPoros + 4) + g2.getFontMetrics().getAscent() * 0.8;
        g2.setColor(warnaNilai);
        GrafikUtil.tulisTengah(g2, teksNilai, cx, baselineNilai);

        if (keterangan != null && !keterangan.isEmpty()) {
            g2.setFont(Tema.FONT_DASH_KECIL.deriveFont((float) Math.max(9, Math.min(12, r * 0.13))));
            g2.setColor(Tema.DASH_TEKS_REDUP);
            String ket = GrafikUtil.potong(keterangan, g2.getFontMetrics(), w - 4);
            GrafikUtil.tulisTengah(g2, ket, cx,
                    Math.min(h - 2, baselineNilai + g2.getFontMetrics().getHeight() + 1));
        }
    }

    /** Busur dari rasio a ke rasio b (0..1) pada jari-jari r. */
    private static Arc2D busur(double cx, double cy, double r, double a, double b) {
        double mulai = sudut(a);
        double panjang = -SAPUAN * (b - a); // negatif = searah jarum jam
        return new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, mulai, panjang, Arc2D.OPEN);
    }
}
