package kos.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

import kos.model.Pengguna;
import kos.util.Tema;
import kos.view.komponen.BisaMuatUlang;

/**
 * Jendela utama setelah login: sidebar menu di kiri, isi halaman di kanan
 * (CardLayout). Menu yang tampil disesuaikan dengan role pengguna:
 * menu master Pengguna dan Tipe Kamar hanya untuk admin.
 */
public class MainMenu extends JFrame {

    private static final long serialVersionUID = 1L;

    private final Pengguna pengguna;
    private final CardLayout kartu = new CardLayout();
    private final JPanel konten = new JPanel(kartu);
    private final List<JButton> tombolMenu = new ArrayList<>();
    /** Halaman dibuat saat pertama kali dibuka (lazy), lalu disimpan. */
    private final Map<String, Component> halamanDibuat = new LinkedHashMap<>();
    /** Disimpan supaya timer-nya bisa dihentikan saat logout. */
    private DashboardPanel dashboard;

    public MainMenu(Pengguna pengguna) {
        super("Kosan Italic - " + pengguna.getNamaLengkap());
        this.pengguna = pengguna;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 600));
        // Ukuran awal lebih besar supaya grafik Dashboard lega, tapi tidak melebihi layar.
        Dimension layar = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1360, layar.width - 40), Math.min(820, layar.height - 60));
        bangunTampilan();
        setLocationRelativeTo(null);
    }

    private void bangunTampilan() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Tema.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(220, 0));

        JLabel logo = new JLabel("Kosan Italic");
        logo.setFont(Tema.FONT_SUBJUDUL);
        logo.setForeground(Tema.PUTIH);
        Tema.padding(logo, 20, 20, 4, 20);
        JLabel info = new JLabel(pengguna.getNamaLengkap() + " (" + pengguna.getRole() + ")");
        info.setForeground(new java.awt.Color(0xB0BEC5));
        Tema.padding(info, 0, 20, 16, 20);
        sidebar.add(logo);
        sidebar.add(info);

        // Daftar menu: judul -> pembuat halaman. Supplier dipakai supaya halaman
        // baru dibuat saat diklik (tidak membebani saat login).
        Map<String, Supplier<Component>> menu = new LinkedHashMap<>();
        menu.put("Dashboard", this::halamanDashboard);
        menu.put("Data Kamar", KamarPanel::new);
        if (pengguna.isAdmin()) {
            menu.put("Tipe Kamar", TipeKamarPanel::new);
        }
        menu.put("Penghuni", PenghuniPanel::new);
        menu.put("Sewa (Check-in/out)", () -> new SewaPanel(pengguna));
        menu.put("Tagihan", TagihanPanel::new);
        menu.put("Pembayaran", () -> new PembayaranPanel(pengguna));
        menu.put("Keluhan & Perbaikan", () -> halamanSegera("Keluhan & Perbaikan"));
        menu.put("Laporan", LaporanPanel::new);
        if (pengguna.isAdmin()) {
            menu.put("Pengguna", () -> halamanSegera("Pengguna"));
        }

        for (Map.Entry<String, Supplier<Component>> item : menu.entrySet()) {
            JButton tombol = buatTombolMenu(item.getKey());
            tombol.addActionListener(e -> bukaHalaman(item.getKey(), item.getValue(), tombol));
            sidebar.add(tombol);
        }

        sidebar.add(Box.createVerticalGlue());
        JButton logout = buatTombolMenu("Logout");
        logout.addActionListener(e -> logout());
        sidebar.add(logout);
        sidebar.add(Box.createVerticalStrut(12));

        konten.setBackground(Tema.LATAR);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(sidebar, BorderLayout.WEST);
        getContentPane().add(konten, BorderLayout.CENTER);

        // Buka Dashboard sebagai halaman awal.
        bukaHalaman("Dashboard", menu.get("Dashboard"), tombolMenu.get(0));
    }

    private JButton buatTombolMenu(String teks) {
        JButton tombol = new JButton(teks);
        Tema.gayaTombolSidebar(tombol);
        tombol.setAlignmentX(Component.LEFT_ALIGNMENT);
        tombol.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        tombolMenu.add(tombol);
        return tombol;
    }

    private void bukaHalaman(String nama, Supplier<Component> pembuat, JButton tombol) {
        if (!halamanDibuat.containsKey(nama)) {
            Component halaman = pembuat.get();
            halamanDibuat.put(nama, halaman);
            konten.add(halaman, nama);
        } else if (halamanDibuat.get(nama) instanceof BisaMuatUlang daftar) {
            // Halaman lama dibuka lagi: datanya bisa berubah dari halaman lain (misalnya kamar setelah check-in).
            daftar.muatUlang();
        }
        kartu.show(konten, nama);
        for (JButton b : tombolMenu) {
            Tema.tandaiSidebarAktif(b, b == tombol);
        }
    }

    private Component halamanDashboard() {
        dashboard = new DashboardPanel();
        return dashboard;
    }

    /** Halaman sementara untuk menu yang belum dibuat. */
    private Component halamanSegera(String judul) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Tema.LATAR);
        Tema.padding(panel, 24, 24, 24, 24);
        panel.add(Tema.labelJudul(judul), BorderLayout.NORTH);
        JLabel isi = new JLabel("Halaman ini akan dibuat pada tahap berikutnya.");
        isi.setForeground(Tema.TEKS_REDUP);
        isi.setVerticalAlignment(SwingConstants.TOP);
        Tema.padding(isi, 12, 0, 0, 0);
        panel.add(isi, BorderLayout.CENTER);
        return panel;
    }

    private void logout() {
        int jawab = JOptionPane.showConfirmDialog(this, "Keluar dari aplikasi dan kembali ke login?",
                "Logout", JOptionPane.YES_NO_OPTION);
        if (jawab == JOptionPane.YES_OPTION) {
            if (dashboard != null) {
                dashboard.hentikan(); // hentikan auto-refresh & jam
            }
            dispose();
            new LoginForm().setVisible(true);
        }
    }
}
