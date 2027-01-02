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

    // Tombol, baris tabel, dan bar aksi (kos.view.komponen)
    public static final Color PRIMER_MUDA = new Color(0xE3F3EC);   // hover tombol sekunder, latar bar saat ada pilihan
    public static final Color PRIMER_GARIS = new Color(0xA9D5C5);  // garis tepi bar saat ada pilihan
    public static final Color BAHAYA_MUDA = new Color(0xFCEBE9);   // hover tombol bahaya
    public static final Color BARIS_HOVER = new Color(0xEFF8F4);   // baris tabel yang dilewati kursor
    public static final Color TOMBOL_MATI_LATAR = new Color(0xE5E7EB);
    public static final Color TOMBOL_MATI_TEKS = new Color(0x9CA3AF);

    public static final String NAMA_FONT = "Segoe UI";
    public static final Font FONT_BIASA = new Font(NAMA_FONT, Font.PLAIN, 13);
    public static final Font FONT_TEBAL = new Font(NAMA_FONT, Font.BOLD, 13);
    public static final Font FONT_JUDUL = new Font(NAMA_FONT, Font.BOLD, 22);
    public static final Font FONT_SUBJUDUL = new Font(NAMA_FONT, Font.BOLD, 16);

    // ------------------------------------------------------------------
    // Palet halaman Dashboard (terang, kartu putih). Semua komponen di
    // kos.view.grafik mengambil warna dari sini, tidak ada warna hard-code.
    // ------------------------------------------------------------------
    public static final Color DASH_LATAR = new Color(0xF4F6F9);        // latar area konten
    public static final Color DASH_KARTU = PUTIH;                      // isi kartu panel
    public static final Color DASH_GARIS_KARTU = new Color(0xE5E7EB);  // border tipis kartu
    public static final Color DASH_BAYANGAN = new Color(16, 24, 40, 12); // bayangan halus kartu
    public static final Color DASH_GRID = new Color(0xEEF0F3);         // garis bantu grafik
    public static final Color DASH_TRACK = new Color(0xE9ECF1);        // lintasan gauge/donat/batang
    public static final Color DASH_TEKS = new Color(0x1F2937);         // judul & angka netral
    public static final Color DASH_TEKS_REDUP = new Color(0x6B7280);   // keterangan & sumbu
    /** Aksen = warna utama aplikasi (sama dengan sidebar/menu aktif). */
    public static final Color DASH_AKSEN = PRIMER;
    public static final Color DASH_HIJAU = new Color(0x16A34A);        // terisi, lunas, selesai
    public static final Color DASH_ORANYE = new Color(0xD97706);       // cicil, perbaikan, peringatan
    public static final Color DASH_ORANYE_TUA = new Color(0x9A4D00);   // teks peringatan di latar berwarna
    public static final Color DASH_MERAH = new Color(0xDC2626);        // tunggakan, belum lunas, keluhan baru
    public static final Color DASH_BIRU = new Color(0x2563EB);         // informasi
    /** Radius sudut kartu (px). */
    public static final int DASH_RADIUS = 12;

    public static final Font FONT_DASH_PANEL = new Font(NAMA_FONT, Font.BOLD, 13);
    public static final Font FONT_DASH_KECIL = new Font(NAMA_FONT, Font.PLAIN, 11);
    /** Dasar font angka besar; ukurannya diatur komponen sesuai ruang. */
    public static final Font FONT_DASH_ANGKA = new Font(NAMA_FONT, Font.BOLD, 12);

    private Tema() {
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
