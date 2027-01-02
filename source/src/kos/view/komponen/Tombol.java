package kos.view.komponen;

import java.awt.Cursor;

import javax.swing.JButton;

import kos.util.Tema;

/** Pembuat tombol seragam: utama (hijau, aksi simpan/tambah) dan sekunder (putih). */
public final class Tombol {

    private Tombol() {
    }

    public static JButton utama(String teks) {
        JButton tombol = new JButton(teks);
        Tema.gayaTombolUtama(tombol);
        return tombol;
    }

    public static JButton sekunder(String teks) {
        JButton tombol = new JButton(teks);
        tombol.setFont(Tema.FONT_TEBAL);
        tombol.setBackground(Tema.PUTIH);
        tombol.setForeground(Tema.DASH_TEKS);
        tombol.setFocusPainted(false);
        tombol.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return tombol;
    }
}
