package kos.view.grafik;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;

import kos.util.Tema;

/**
 * Wadah bergaya "command center": latar biru tua bergradasi, garis bingkai
 * cyan tipis bersudut tegas, aksen siku di keempat sudut, dan judul di kiri
 * atas (opsional keterangan kecil di kanan atas, misalnya periode).
 */
public class PanelBingkai extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int TINGGI_JUDUL = 30;
    private static final int SIKU = 10;

    private String judul;
    private String keterangan;

    public PanelBingkai(String judul, JComponent isi) {
        super(new BorderLayout());
        this.judul = judul;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(TINGGI_JUDUL + 4, 10, 10, 10));
        setPreferredSize(new Dimension(60, 60));
        setMinimumSize(new Dimension(40, 40));
        if (isi != null) {
            add(isi, BorderLayout.CENTER);
        }
    }

    public void setData(String judul, String keterangan) {
        this.judul = judul;
        this.keterangan = keterangan;
        repaint();
    }

    public void setJudul(String judul) {
        setData(judul, keterangan);
    }

    public void setKeterangan(String keterangan) {
        setData(judul, keterangan);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = GrafikUtil.siapkan(g);
        try {
            int w = getWidth();
            int h = getHeight();

            // Latar bergradasi (atas sedikit lebih terang).
            g2.setPaint(new GradientPaint(0, 0, Tema.DASH_PANEL_ATAS, 0, h, Tema.DASH_PANEL));
            g2.fillRect(0, 0, w, h);

            // Bingkai tipis.
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(GrafikUtil.transparan(Tema.DASH_BINGKAI, 170));
            g2.drawRect(0, 0, w - 1, h - 1);

            // Aksen siku di 4 sudut (lebih tebal dan terang).
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(Tema.DASH_SUDUT);
            int k = w - 1;
            int b = h - 1;
            g2.drawLine(0, 0, SIKU, 0);
            g2.drawLine(0, 0, 0, SIKU);
            g2.drawLine(k, 0, k - SIKU, 0);
            g2.drawLine(k, 0, k, SIKU);
            g2.drawLine(0, b, SIKU, b);
            g2.drawLine(0, b, 0, b - SIKU);
            g2.drawLine(k, b, k - SIKU, b);
            g2.drawLine(k, b, k, b - SIKU);

            // Penanda kecil + judul. Judul diutamakan: font mengecil sampai 10pt
            // dulu, baru dipotong "..."; keterangan hanya tampil jika masih ada ruang.
            g2.fillRect(10, 11, 3, 12);
            int lebarJudulMaks = Math.max(0, w - 30);
            Font fJudul = Tema.FONT_DASH_PANEL;
            while (fJudul.getSize2D() > 10 && g2.getFontMetrics(fJudul).stringWidth(judul) > lebarJudulMaks) {
                fJudul = fJudul.deriveFont(fJudul.getSize2D() - 0.5f);
            }
            FontMetrics fm = g2.getFontMetrics(fJudul);
            int lebarJudul = Math.min(fm.stringWidth(judul), lebarJudulMaks);
            if (keterangan != null && !keterangan.isEmpty()) {
                g2.setFont(Tema.FONT_DASH_KECIL);
                FontMetrics fmKet = g2.getFontMetrics();
                if (19 + lebarJudul + 12 + fmKet.stringWidth(keterangan) <= w - 10) {
                    g2.setColor(Tema.DASH_TEKS_REDUP);
                    GrafikUtil.tulisKanan(g2, keterangan, w - 10, 21);
                }
            }
            g2.setFont(fJudul);
            g2.setColor(Tema.DASH_CYAN);
            g2.drawString(GrafikUtil.potong(judul, fm, lebarJudulMaks), 19, 21);

            // Garis bawah judul yang memudar ke kanan.
            g2.setStroke(new BasicStroke(1f));
            g2.setPaint(new GradientPaint(10, 0, GrafikUtil.transparan(Tema.DASH_CYAN, 140),
                    Math.max(11, w - 10), 0, GrafikUtil.transparan(Tema.DASH_CYAN, 0)));
            g2.drawLine(10, TINGGI_JUDUL, w - 10, TINGGI_JUDUL);
        } finally {
            g2.dispose();
        }
    }
}
