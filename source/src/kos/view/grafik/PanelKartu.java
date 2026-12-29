package kos.view.grafik;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;

import kos.util.Tema;

/**
 * Wadah panel Dashboard berupa kartu putih bersudut membulat, dengan border
 * tipis abu-abu muda, bayangan halus, dan judul di kiri atas (opsional
 * keterangan kecil di kanan atas, misalnya periode).
 */
public class PanelKartu extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int TINGGI_JUDUL = 34;
    /** Ruang di tepi komponen untuk bayangan (kartu digambar sedikit ke dalam). */
    private static final int RUANG_BAYANGAN = 3;

    private String judul;
    /** Judul pengganti saat kartu sempit, dicoba berurutan dari yang terpanjang. */
    private String[] judulPendek = new String[0];
    private String keterangan;

    public PanelKartu(String judul, JComponent isi) {
        super(new BorderLayout());
        this.judul = judul;
        setOpaque(false); // sudut membulat: latar di luar kartu tetap terlihat
        setBorder(BorderFactory.createEmptyBorder(TINGGI_JUDUL + 2, 12, 12 + RUANG_BAYANGAN, 12));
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

    /**
     * Judul singkat yang dipakai jika judul lengkap tidak muat dengan ukuran
     * font normal, misalnya ("Lunas Bulan Ini", "Lunas") untuk "Tagihan Lunas
     * Bulan Ini". Dipilih yang pertama muat, supaya semua judul kartu tetap
     * berukuran sama dan sejelas mungkin.
     */
    public PanelKartu setJudulPendek(String... judulPendek) {
        this.judulPendek = judulPendek == null ? new String[0] : judulPendek.clone();
        repaint();
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = GrafikUtil.siapkan(g);
        try {
            int r = Tema.DASH_RADIUS;
            double lebar = getWidth() - 1.0;
            double tinggi = getHeight() - 1.0 - RUANG_BAYANGAN;

            // Bayangan halus: dua lapis kartu transparan yang sedikit turun.
            g2.setColor(Tema.DASH_BAYANGAN);
            g2.fill(new RoundRectangle2D.Double(0, 2, lebar, tinggi + 1, r, r));
            g2.fill(new RoundRectangle2D.Double(0, 1, lebar, tinggi + RUANG_BAYANGAN, r + 2, r + 2));

            // Kartu putih + border tipis.
            RoundRectangle2D kartu = new RoundRectangle2D.Double(0, 0, lebar, tinggi, r, r);
            g2.setColor(Tema.DASH_KARTU);
            g2.fill(kartu);
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(Tema.DASH_GARIS_KARTU);
            g2.draw(kartu);

            // Keterangan (kanan atas) hanya tampil jika masih ada ruang di samping judul.
            // Urutan: judul lengkap -> judul pendek -> font mengecil (min. 10,5pt) -> dipotong.
            int x = 12;
            int baseline = 23;
            int lebarJudulMaks = Math.max(0, getWidth() - 2 * x);
            FontMetrics fmNormal = g2.getFontMetrics(Tema.FONT_DASH_PANEL);
            String teksJudul = judul;
            for (String pendek : judulPendek) {
                if (fmNormal.stringWidth(teksJudul) <= lebarJudulMaks) {
                    break;
                }
                teksJudul = pendek;
            }
            Font fJudul = GrafikUtil.fontMuat(g2, Tema.FONT_DASH_PANEL, teksJudul, lebarJudulMaks, 10.5f);
            FontMetrics fm = g2.getFontMetrics(fJudul);
            int lebarJudul = Math.min(fm.stringWidth(teksJudul), lebarJudulMaks);
            if (keterangan != null && !keterangan.isEmpty()) {
                g2.setFont(Tema.FONT_DASH_KECIL);
                if (x + lebarJudul + 12 + g2.getFontMetrics().stringWidth(keterangan) <= getWidth() - x) {
                    g2.setColor(Tema.DASH_TEKS_REDUP);
                    GrafikUtil.tulisKanan(g2, keterangan, getWidth() - x, baseline);
                }
            }
            g2.setFont(fJudul);
            g2.setColor(Tema.DASH_TEKS);
            g2.drawString(GrafikUtil.potong(teksJudul, fm, lebarJudulMaks), x, baseline);
        } finally {
            g2.dispose();
        }
    }
}
