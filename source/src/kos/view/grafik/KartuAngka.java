package kos.view.grafik;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

import kos.util.Tema;

/**
 * Kartu satu angka besar (misalnya "7" atau "Rp8.871.000") dengan keterangan
 * kecil di bawahnya. Ukuran font angka mengikuti ukuran kartu.
 */
public class KartuAngka extends KomponenGrafik {

    private static final long serialVersionUID = 1L;

    private Color warna;
    private String nilai;
    private String keterangan;

    public KartuAngka(Color warna) {
        this.warna = warna;
    }

    /** @param nilai teks angka yang sudah diformat; null = belum ada data */
    public void setData(String nilai, String keterangan) {
        this.nilai = nilai;
        this.keterangan = keterangan;
        repaint();
    }

    public void setWarna(Color warna) {
        this.warna = warna;
        repaint();
    }

    @Override
    protected boolean isKosong() {
        return nilai == null;
    }

    @Override
    protected void gambar(Graphics2D g2, int w, int h) {
        int kiri = 0;
        int lebar = w - 2;
        // Font keterangan: 12pt, dikecilkan sampai 10pt jika tiap baris (maks. 2) tidak muat.
        Font fKet = Tema.FONT_DASH_KECIL.deriveFont(12f);
        List<String> barisKet = bungkus(keterangan, g2.getFontMetrics(fKet), lebar);
        while (fKet.getSize2D() > 10 && adaYangTerpotong(barisKet)) {
            fKet = fKet.deriveFont(fKet.getSize2D() - 0.5f);
            barisKet = bungkus(keterangan, g2.getFontMetrics(fKet), lebar);
        }
        g2.setFont(fKet);
        FontMetrics fk = g2.getFontMetrics();
        // Angka besar diutamakan: keterangan paling banyak memakai 45% tinggi kartu.
        int barisMuat = (int) (h * 0.45 / fk.getHeight());
        while (barisKet.size() > barisMuat) {
            barisKet.remove(barisKet.size() - 1);
        }
        int tinggiKet = barisKet.size() * fk.getHeight();

        Font fAngka = GrafikUtil.fontPas(g2, Tema.FONT_DASH_ANGKA, nilai,
                lebar, (h - tinggiKet) * 0.78, 54f);
        g2.setFont(fAngka);
        FontMetrics fm = g2.getFontMetrics();
        int baseline = (int) ((h - tinggiKet) / 2.0 + fm.getAscent() * 0.38);

        g2.setColor(warna);
        g2.drawString(nilai, kiri, baseline);

        g2.setFont(fKet);
        g2.setColor(Tema.DASH_TEKS_REDUP);
        int y = h - 5 - (barisKet.size() - 1) * fk.getHeight();
        for (String baris : barisKet) {
            g2.drawString(baris, kiri, y);
            y += fk.getHeight();
        }
    }

    private static boolean adaYangTerpotong(List<String> baris) {
        for (String b : baris) {
            if (b.endsWith("...")) {
                return true;
            }
        }
        return false;
    }

    /** Memecah keterangan per kata menjadi maksimal 2 baris; sisanya dipotong "...". */
    private static List<String> bungkus(String teks, FontMetrics fm, int lebar) {
        List<String> hasil = new ArrayList<>();
        if (teks == null || teks.isBlank()) {
            return hasil;
        }
        if (fm.stringWidth(teks) <= lebar) {
            hasil.add(teks);
            return hasil;
        }
        String[] kata = teks.split(" ");
        StringBuilder baris = new StringBuilder();
        int i = 0;
        for (; i < kata.length; i++) {
            String coba = baris.length() == 0 ? kata[i] : baris + " " + kata[i];
            if (fm.stringWidth(coba) > lebar && baris.length() > 0) {
                break;
            }
            baris.setLength(0);
            baris.append(coba);
        }
        hasil.add(GrafikUtil.potong(baris.toString(), fm, lebar));
        if (i < kata.length) {
            String sisa = String.join(" ", java.util.Arrays.copyOfRange(kata, i, kata.length));
            hasil.add(GrafikUtil.potong(sisa.startsWith("· ") ? sisa.substring(2) : sisa, fm, lebar));
        }
        return hasil;
    }
}
