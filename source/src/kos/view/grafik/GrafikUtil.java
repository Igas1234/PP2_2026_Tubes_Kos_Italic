package kos.view.grafik;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import kos.util.Tema;

/** Alat bantu menggambar yang dipakai bersama semua komponen grafik. */
final class GrafikUtil {

    private GrafikUtil() {
    }

    /** Salinan Graphics dengan antialiasing aktif (wajib di-dispose pemanggil). */
    static Graphics2D siapkan(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g2;
    }

    static Color transparan(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    /** Menulis teks dengan titik tengah horizontal di cx. */
    static void tulisTengah(Graphics2D g2, String teks, double cx, double baseline) {
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(teks, (float) (cx - fm.stringWidth(teks) / 2.0), (float) baseline);
    }

    /** Menulis teks rata kanan dengan ujung kanan di x. */
    static void tulisKanan(Graphics2D g2, String teks, double x, double baseline) {
        g2.drawString(teks, (float) (x - g2.getFontMetrics().stringWidth(teks)), (float) baseline);
    }

    /** Pesan "Belum ada data" di tengah area. */
    static void gambarKosong(Graphics2D g2, int w, int h, String pesan) {
        g2.setFont(Tema.FONT_DASH_KECIL.deriveFont(12f));
        g2.setColor(Tema.DASH_TEKS_REDUP);
        FontMetrics fm = g2.getFontMetrics();
        String teks = potong(pesan, fm, w - 8);
        tulisTengah(g2, teks, w / 2.0, h / 2.0 + fm.getAscent() / 2.0 - 2);
    }

    /**
     * Font sebesar mungkin (maksimal {@code ukuranMaks}) supaya teks muat di
     * lebar & tinggi yang tersedia. Dipakai angka besar agar ikut resize.
     */
    static Font fontPas(Graphics2D g2, Font dasar, String teks, double lebarMaks, double tinggiMaks,
            float ukuranMaks) {
        float ukuran = (float) Math.max(8, Math.min(ukuranMaks, tinggiMaks));
        Font f = dasar.deriveFont(ukuran);
        int lebar = g2.getFontMetrics(f).stringWidth(teks);
        if (lebar > lebarMaks && lebar > 0) {
            ukuran = (float) Math.max(8, ukuran * lebarMaks / lebar);
            f = dasar.deriveFont(ukuran);
        }
        return f;
    }

    /**
     * Font {@code dasar} yang dikecilkan setengah poin demi setengah poin sampai
     * teks muat di {@code lebarMaks}, tetapi tidak lebih kecil dari {@code ukuranMin}.
     * Dipakai sebelum {@link #potong}, supaya label lebih jarang terpotong.
     */
    static Font fontMuat(Graphics2D g2, Font dasar, String teks, double lebarMaks, float ukuranMin) {
        Font f = dasar;
        while (f.getSize2D() > ukuranMin && g2.getFontMetrics(f).stringWidth(teks) > lebarMaks) {
            f = f.deriveFont(f.getSize2D() - 0.5f);
        }
        return f;
    }

    /** Memotong teks dan menambah "..." jika lebih lebar dari batas. */
    static String potong(String teks, FontMetrics fm, int lebarMaks) {
        if (teks == null) {
            return "";
        }
        if (fm.stringWidth(teks) <= lebarMaks) {
            return teks;
        }
        String elipsis = "...";
        int akhir = teks.length();
        while (akhir > 0 && fm.stringWidth(teks.substring(0, akhir) + elipsis) > lebarMaks) {
            akhir--;
        }
        return akhir == 0 ? "" : teks.substring(0, akhir).trim() + elipsis;
    }

    /**
     * Batas atas sumbu Y yang "rapi" (1, 2, 2.5, 5, 10 x 10^n) dan habis dibagi
     * {@code jumlahGaris}. Jika {@code bulat}, tiap langkah berupa bilangan bulat.
     */
    static double batasAtasRapi(double maks, int jumlahGaris, boolean bulat) {
        if (maks <= 0) {
            return bulat ? jumlahGaris : 1;
        }
        double langkahKasar = maks / jumlahGaris;
        double pangkat = Math.pow(10, Math.floor(Math.log10(langkahKasar)));
        double[] kelipatan = {1, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10};
        double langkah = pangkat * 10;
        for (double k : kelipatan) {
            if (pangkat * k >= langkahKasar) {
                langkah = pangkat * k;
                break;
            }
        }
        if (bulat) {
            langkah = Math.max(1, Math.ceil(langkah));
        }
        return langkah * jumlahGaris;
    }
}
