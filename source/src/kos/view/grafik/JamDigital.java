package kos.view.grafik;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import javax.swing.Timer;

import kos.util.FormatAngka;
import kos.util.Tema;

/**
 * Jam digital besar + tanggal berbahasa Indonesia ("Selasa, 22 Desember 2026").
 *
 * javax.swing.Timer menjalankan aksinya di EDT, jadi repaint() aman dipanggil
 * langsung. Timer hidup selama komponen ada di jendela: dimulai di addNotify()
 * dan berhenti di removeNotify() (misalnya saat jendela di-dispose ketika logout).
 */
public class JamDigital extends KomponenGrafik {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter FORMAT_TANGGAL =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", FormatAngka.INDONESIA);
    /** Dipakai jika format panjang tidak muat (kartu sempit): "Sel, 22 Des 2026". */
    private static final DateTimeFormatter FORMAT_TANGGAL_PENDEK =
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy", FormatAngka.INDONESIA);

    private final Timer timer = new Timer(1000, e -> repaint());

    public JamDigital() {
        timer.setInitialDelay(0);
    }

    /** Tidak ada data dari luar: jam selalu membaca waktu komputer. */
    public void setData() {
        repaint();
    }

    public void mulai() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    public void hentikan() {
        timer.stop();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        mulai();
    }

    @Override
    public void removeNotify() {
        hentikan();
        super.removeNotify();
    }

    @Override
    protected boolean isKosong() {
        return false;
    }

    @Override
    protected void gambar(Graphics2D g2, int w, int h) {
        LocalDateTime sekarang = LocalDateTime.now();
        String jam = sekarang.format(FORMAT_JAM);
        String tanggal = sekarang.format(FORMAT_TANGGAL);

        Font fJam = GrafikUtil.fontPas(g2, Tema.FONT_DASH_ANGKA, jam,
                w - 8, h * 0.55, 60f);
        g2.setFont(fJam);
        FontMetrics fm = g2.getFontMetrics();
        int baselineJam = (int) (h * 0.5 + fm.getAscent() * 0.3);

        g2.setColor(Tema.DASH_TEKS);
        GrafikUtil.tulisTengah(g2, jam, w / 2.0, baselineJam);

        if (g2.getFontMetrics(Tema.FONT_BIASA.deriveFont(10f)).stringWidth(tanggal) > w - 16) {
            tanggal = sekarang.format(FORMAT_TANGGAL_PENDEK);
        }
        Font fTgl = GrafikUtil.fontPas(g2, Tema.FONT_BIASA, tanggal, w - 16, 14, 14f);
        g2.setFont(fTgl);
        g2.setColor(Tema.DASH_TEKS_REDUP);
        GrafikUtil.tulisTengah(g2, tanggal, w / 2.0,
                Math.min(h - 4, baselineJam + g2.getFontMetrics().getHeight() + 6));
    }
}
