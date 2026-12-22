package kos.util;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/**
 * Konstanta warna/font dan helper gaya komponen, supaya semua form
 * tampil seragam. Look and Feel memakai Nimbus (bawaan Java Swing).
 */
public final class Tema {

    public static final Color PRIMER = new Color(0x2E7D6B);        // hijau "Kosan Italic"
    public static final Color PRIMER_GELAP = new Color(0x1F5A4D);
    public static final Color AKSEN = new Color(0xF2A541);
    public static final Color LATAR = new Color(0xF4F6F5);
    public static final Color PUTIH = Color.WHITE;
    public static final Color TEKS = new Color(0x263238);
    public static final Color TEKS_REDUP = new Color(0x607D8B);
    public static final Color SIDEBAR = new Color(0x1F2D2A);
    public static final Color SIDEBAR_HOVER = new Color(0x2F4440);
    public static final Color BAHAYA = new Color(0xC0392B);

    public static final String NAMA_FONT = "Segoe UI";
    public static final Font FONT_BIASA = new Font(NAMA_FONT, Font.PLAIN, 13);
    public static final Font FONT_TEBAL = new Font(NAMA_FONT, Font.BOLD, 13);
    public static final Font FONT_JUDUL = new Font(NAMA_FONT, Font.BOLD, 22);
    public static final Font FONT_SUBJUDUL = new Font(NAMA_FONT, Font.BOLD, 16);

    // ------------------------------------------------------------------
    // Tema gelap KHUSUS halaman Dashboard ("command center").
    // Halaman lain tetap memakai warna terang di atas.
    // ------------------------------------------------------------------
    public static final Color DASH_LATAR = new Color(0x040B1F);        // biru tua hampir hitam
    public static final Color DASH_PANEL = new Color(0x071530);        // isi panel (bawah)
    public static final Color DASH_PANEL_ATAS = new Color(0x0B2048);   // isi panel (atas, gradasi)
    public static final Color DASH_BINGKAI = new Color(0x1C7FB0);      // garis bingkai tipis
    public static final Color DASH_SUDUT = new Color(0x00E5FF);        // aksen sudut bingkai
    public static final Color DASH_GRID = new Color(0x163259);         // garis bantu grafik
    public static final Color DASH_TRACK = new Color(0x112850);        // lintasan gauge
    public static final Color DASH_TEKS = new Color(0xE6F4FF);
    public static final Color DASH_TEKS_REDUP = new Color(0x7E9CC0);
    public static final Color DASH_CYAN = new Color(0x00E5FF);
    public static final Color DASH_HIJAU = new Color(0x2EE6A6);
    public static final Color DASH_KUNING = new Color(0xFFC940);
    public static final Color DASH_MERAH = new Color(0xFF4D6A);

    /** Font angka besar & jam (monospace supaya digit tidak "goyang"). */
    public static final String NAMA_FONT_ANGKA = "Consolas";
    public static final Font FONT_DASH_JUDUL = new Font(NAMA_FONT, Font.BOLD, 26);
    public static final Font FONT_DASH_PANEL = new Font(NAMA_FONT, Font.BOLD, 12);
    public static final Font FONT_DASH_KECIL = new Font(NAMA_FONT, Font.PLAIN, 11);

    private Tema() {
    }

    /** Tombol bergaya dashboard gelap: latar transparan, bingkai cyan. */
    public static void gayaTombolDashboard(JButton tombol) {
        tombol.setFont(FONT_DASH_PANEL);
        tombol.setForeground(DASH_CYAN);
        tombol.setBackground(DASH_PANEL_ATAS);
        tombol.setContentAreaFilled(false); // lihat catatan Nimbus di gayaTombolSidebar
        tombol.setOpaque(true);
        tombol.setFocusPainted(false);
        tombol.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DASH_BINGKAI),
                BorderFactory.createEmptyBorder(5, 14, 5, 14)));
        tombol.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Memasang Nimbus; jika gagal, tetap memakai Look and Feel bawaan. */
    public static void pasangLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException
                | UnsupportedLookAndFeelException e) {
            System.err.println("Nimbus tidak tersedia, memakai Look and Feel bawaan: " + e.getMessage());
        }
        UIManager.put("control", LATAR);
        UIManager.put("nimbusBase", PRIMER_GELAP);
        UIManager.put("nimbusFocus", AKSEN);
        UIManager.put("nimbusSelectionBackground", PRIMER);
        UIManager.put("defaultFont", FONT_BIASA);
    }

    /** Tombol aksi utama (warna primer, teks putih). */
    public static void gayaTombolUtama(JButton tombol) {
        tombol.setFont(FONT_TEBAL);
        tombol.setBackground(PRIMER);
        tombol.setForeground(PUTIH);
        tombol.setFocusPainted(false);
        tombol.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Tombol menu di sidebar: datar, rata kiri, berubah warna saat dipilih. */
    public static void gayaTombolSidebar(JButton tombol) {
        tombol.setFont(FONT_BIASA);
        tombol.setForeground(PUTIH);
        tombol.setBackground(SIDEBAR);
        // Nimbus mengabaikan setBackground pada tombol biasa. Dengan
        // contentAreaFilled=false + opaque=true, latar diisi warna kita sendiri.
        tombol.setContentAreaFilled(false);
        tombol.setOpaque(true);
        tombol.setBorderPainted(false);
        tombol.setFocusPainted(false);
        tombol.setHorizontalAlignment(JButton.LEFT);
        tombol.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        tombol.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public static void tandaiSidebarAktif(JButton tombol, boolean aktif) {
        tombol.setBackground(aktif ? PRIMER : SIDEBAR);
        tombol.setFont(aktif ? FONT_TEBAL : FONT_BIASA);
    }

    /** Panel putih dengan padding, untuk membungkus isi form. */
    public static JPanel panelKartu(JPanel panel) {
        panel.setBackground(PUTIH);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xDDE3E1)),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)));
        return panel;
    }

    public static JLabel labelJudul(String teks) {
        JLabel label = new JLabel(teks);
        label.setFont(FONT_JUDUL);
        label.setForeground(TEKS);
        return label;
    }

    public static void padding(JComponent komponen, int atas, int kiri, int bawah, int kanan) {
        komponen.setBorder(BorderFactory.createEmptyBorder(atas, kiri, bawah, kanan));
    }
}
