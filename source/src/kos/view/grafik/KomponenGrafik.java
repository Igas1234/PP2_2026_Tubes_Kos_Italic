package kos.view.grafik;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;

import javax.swing.JComponent;

/**
 * Kelas induk semua grafik dashboard (pola Template Method).
 *
 * paintComponent() di sini sudah mengurus hal yang sama untuk semua grafik:
 * antialiasing, insets, ukuran area, dan pesan "Belum ada data". Kelas anak
 * cukup menjawab {@link #isKosong()} dan menggambar isinya di {@link #gambar}.
 * Ukuran area (w, h) dihitung ulang setiap kali digambar, jadi semua grafik
 * otomatis menyesuaikan saat jendela di-resize.
 */
public abstract class KomponenGrafik extends JComponent {

    private static final long serialVersionUID = 1L;

    private String pesanKosong = "Belum ada data";

    protected KomponenGrafik() {
        setOpaque(false); // latar digambar PanelBingkai
        // Ukuran awal kecil dan seragam supaya GridBagLayout membagi ruang murni
        // berdasarkan bobot (weightx/weighty), bukan berdasarkan isi.
        setPreferredSize(new Dimension(60, 60));
        setMinimumSize(new Dimension(40, 30));
    }

    /** Pesan saat data kosong, misalnya "Memuat data..." sebelum data pertama tiba. */
    public void setPesanKosong(String pesan) {
        this.pesanKosong = pesan;
        repaint();
    }

    /** true jika belum ada data yang bisa digambar. */
    protected abstract boolean isKosong();

    /** Menggambar isi grafik di area berukuran w x h (titik 0,0 = pojok kiri atas area). */
    protected abstract void gambar(Graphics2D g2, int w, int h);

    @Override
    protected final void paintComponent(Graphics g) {
        Graphics2D g2 = GrafikUtil.siapkan(g);
        try {
            Insets in = getInsets();
            int w = getWidth() - in.left - in.right;
            int h = getHeight() - in.top - in.bottom;
            if (w <= 0 || h <= 0) {
                return;
            }
            g2.translate(in.left, in.top);
            g2.clipRect(0, 0, w, h);
            if (isKosong()) {
                GrafikUtil.gambarKosong(g2, w, h, pesanKosong);
            } else {
                gambar(g2, w, h);
            }
        } finally {
            g2.dispose();
        }
    }
}
