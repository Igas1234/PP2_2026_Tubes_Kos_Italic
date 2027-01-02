package kos.view.komponen;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;

import kos.util.Tema;

/**
 * Tombol seragam dengan tiga jenis (utama, sekunder, bahaya) dan satu tampilan nonaktif.
 *
 * Latar, garis tepi, dan teks digambar sendiri di {@link #paintComponent}, karena Nimbus
 * memakai warnanya sendiri untuk tombol nonaktif sehingga sulit dibedakan dari yang aktif.
 */
public class Tombol extends JButton {

    private static final long serialVersionUID = 1L;
    private static final int TINGGI = 30;
    private static final int RUANG_SAMPING = 15;
    private static final int RADIUS = 8;

    public enum Jenis {
        /** Hijau penuh: aksi pokok halaman atau form. */
        UTAMA,
        /** Putih bergaris hijau: aksi pendamping. */
        SEKUNDER,
        /** Putih bergaris merah: aksi berdampak besar. */
        BAHAYA
    }

    private Jenis jenis;

    private Tombol(String teks, Jenis jenis) {
        super(teks);
        this.jenis = jenis;
        setFont(Tema.FONT_TEBAL);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        aturKursor();
    }

    public static Tombol utama(String teks) {
        return new Tombol(teks, Jenis.UTAMA);
    }

    public static Tombol sekunder(String teks) {
        return new Tombol(teks, Jenis.SEKUNDER);
    }

    public static Tombol bahaya(String teks) {
        return new Tombol(teks, Jenis.BAHAYA);
    }

    /** Untuk tombol yang artinya berganti, misalnya Nonaktifkan (bahaya) menjadi Aktifkan (sekunder). */
    public void setJenis(Jenis jenis) {
        this.jenis = jenis;
        repaint();
    }

    @Override
    public void setEnabled(boolean aktif) {
        super.setEnabled(aktif);
        aturKursor();
    }

    /** Nonaktif = null: mengikuti kursor induknya (biasa, atau jam pasir saat dialog memproses). */
    private void aturKursor() {
        setCursor(isEnabled() ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : null);
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int lebarTeks = getFontMetrics(getFont()).stringWidth(getText());
        return new Dimension(lebarTeks + 2 * RUANG_SAMPING, TINGGI);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        boolean ditekan = getModel().isArmed() && getModel().isPressed();
        boolean disorot = getModel().isRollover() || ditekan;
        Color latar;
        Color garis;
        Color teks;
        if (!isEnabled()) {
            latar = Tema.TOMBOL_MATI_LATAR;
            garis = null;
            teks = Tema.TOMBOL_MATI_TEKS;
        } else if (jenis == Jenis.UTAMA) {
            latar = disorot ? Tema.PRIMER_GELAP : Tema.PRIMER;
            garis = latar;
            teks = Tema.PUTIH;
        } else {
            boolean bahaya = jenis == Jenis.BAHAYA;
            garis = bahaya ? Tema.BAHAYA : Tema.PRIMER;
            teks = garis;
            latar = !disorot ? Tema.PUTIH : bahaya ? Tema.BAHAYA_MUDA : Tema.PRIMER_MUDA;
        }

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            RoundRectangle2D bentuk = new RoundRectangle2D.Double(1, 1, getWidth() - 2.0, getHeight() - 2.0,
                    RADIUS, RADIUS);
            g2.setColor(latar);
            g2.fill(bentuk);
            if (garis != null) {
                g2.setColor(garis);
                g2.setStroke(new BasicStroke(ditekan ? 2f : 1.3f));
                g2.draw(bentuk);
            }
            if (isEnabled() && isFocusOwner()) { // penanda fokus untuk pengguna keyboard (Tab)
                g2.setColor(teks);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Double(4, 4, getWidth() - 8.0, getHeight() - 8.0,
                        RADIUS - 3.0, RADIUS - 3.0));
            }
            g2.setFont(getFont());
            g2.setColor(teks);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        } finally {
            g2.dispose();
        }
    }
}
