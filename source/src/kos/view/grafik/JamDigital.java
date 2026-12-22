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

        Font fJam = GrafikUtil.fontPas(g2, new Font(Tema.NAMA_FONT_ANGKA, Font.BOLD, 12), jam,
                w - 8, h * 0.55, 60f);
        g2.setFont(fJam);
        FontMetrics fm = g2.getFontMetrics();
        int baselineJam = (int) (h * 0.5 + fm.getAscent() * 0.3);

        g2.setColor(GrafikUtil.transparan(Tema.DASH_CYAN, 55));
        GrafikUtil.tulisTengah(g2, jam, w / 2.0 + 1, baselineJam + 1);
        g2.setColor(Tema.DASH_CYAN);
        GrafikUtil.tulisTengah(g2, jam, w / 2.0, baselineJam);

        Font fTgl = GrafikUtil.fontPas(g2, Tema.FONT_DASH_PANEL, tanggal, w - 8, 14, 14f);
        g2.setFont(fTgl);
        g2.setColor(Tema.DASH_TEKS);
        GrafikUtil.tulisTengah(g2, tanggal, w / 2.0,
                Math.min(h - 4, baselineJam + g2.getFontMetrics().getHeight() + 6));
    }
}
