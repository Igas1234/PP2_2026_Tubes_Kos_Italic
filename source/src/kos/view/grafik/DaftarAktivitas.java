package kos.view.grafik;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import kos.util.FormatAngka;
import kos.util.Tema;

/**
 * Daftar aktivitas terbaru (digambar manual, bukan JList/JTable): label jenis
 * berwarna, keterangan, subjek (nama penghuni / kamar), dan tanggal. Baris yang
 * tidak muat diringkas menjadi "+N aktivitas lainnya".
 */
public class DaftarAktivitas extends KomponenGrafik {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMAT_TANGGAL =
            DateTimeFormatter.ofPattern("dd MMM yyyy", FormatAngka.INDONESIA);
    private static final int TINGGI_BARIS = 36;

    /** Satu baris aktivitas yang siap ditampilkan. */
    public record Item(LocalDate tanggal, String label, String keterangan, String subjek, Color warna) {
    }

    private final List<Item> item = new ArrayList<>();

    public void setData(List<Item> daftar) {
        item.clear();
        if (daftar != null) {
            item.addAll(daftar);
        }
        repaint();
    }

    @Override
    protected boolean isKosong() {
        return item.isEmpty();
    }

    @Override
    protected void gambar(Graphics2D g2, int w, int h) {
        int muat = Math.max(1, h / TINGGI_BARIS);
        boolean adaSisa = item.size() > muat;
        int tampil = adaSisa ? Math.max(1, muat - 1) : item.size();
        if (adaSisa && h - tampil * TINGGI_BARIS < 16) {
            tampil = Math.max(1, tampil - 1);
        }

        g2.setFont(Tema.FONT_DASH_KECIL);
        FontMetrics fk = g2.getFontMetrics();
        int lebarLabel = 0;
        for (Item it : item) {
            lebarLabel = Math.max(lebarLabel, fk.stringWidth(it.label()));
        }
        lebarLabel += 12;
        int lebarTanggal = fk.stringWidth("00 Mmm 0000");

        for (int i = 0; i < tampil; i++) {
            Item it = item.get(i);
            int y = i * TINGGI_BARIS;
            Color warna = it.warna() == null ? Tema.DASH_BIRU : it.warna();

            // Label jenis: kotak bergaris warna.
            g2.setFont(Tema.FONT_DASH_KECIL);
            Rectangle2D kotak = new Rectangle2D.Double(0, y + 7, lebarLabel, 18);
            g2.setColor(GrafikUtil.transparan(warna, 28));
            g2.fill(kotak);
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(GrafikUtil.transparan(warna, 110));
            g2.draw(kotak);
            g2.setColor(warna.darker()); // lebih gelap supaya terbaca di latar muda
            GrafikUtil.tulisTengah(g2, it.label(), lebarLabel / 2.0, y + 7 + (18 + fk.getAscent()) / 2.0 - 2);

            // Tanggal di kanan.
            boolean tanggalMuat = w > lebarLabel + lebarTanggal + 80;
            if (tanggalMuat && it.tanggal() != null) {
                g2.setColor(Tema.DASH_TEKS_REDUP);
                GrafikUtil.tulisKanan(g2, it.tanggal().format(FORMAT_TANGGAL), w - 2, y + 14);
            }

            // Keterangan (atas) dan subjek (bawah).
            int x = lebarLabel + 10;
            int lebarTeks = w - x - (tanggalMuat ? lebarTanggal + 10 : 2);
            g2.setFont(Tema.FONT_DASH_PANEL.deriveFont(12f));
            g2.setColor(Tema.DASH_TEKS);
            g2.drawString(GrafikUtil.potong(it.keterangan(), g2.getFontMetrics(), lebarTeks), x, y + 14);
            g2.setFont(Tema.FONT_DASH_KECIL);
            g2.setColor(Tema.DASH_TEKS_REDUP);
            g2.drawString(GrafikUtil.potong(it.subjek(), fk, w - x - 2), x, y + 28);

            g2.setColor(Tema.DASH_GRID);
            g2.draw(new Line2D.Double(0, y + TINGGI_BARIS - 1, w, y + TINGGI_BARIS - 1));
        }

        if (adaSisa) {
            int sisa = item.size() - tampil;
            g2.setFont(Tema.FONT_DASH_KECIL);
            g2.setColor(Tema.DASH_TEKS_REDUP);
            g2.drawString(GrafikUtil.potong("+" + sisa + " aktivitas lainnya (perbesar jendela untuk melihat)", fk, w),
                    0, tampil * TINGGI_BARIS + fk.getAscent() + 4);
        }
    }
}
