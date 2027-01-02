package kos.view.komponen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import kos.util.Tema;

/**
 * Bar di bawah tabel untuk aksi yang butuh baris terpilih (Ubah, Check-out, dan lain-lain).
 *
 * Belum ada pilihan: petunjuk "Klik salah satu baris..." dan semua tombol nonaktif. Sudah ada
 * pilihan: latar hijau muda, ringkasan data, dan tombol yang boleh menjadi aktif. Aksi yang tidak
 * boleh dijelaskan alasannya sebagai teks. Bar mengikuti tabelnya sendiri, jadi halaman cukup
 * mendaftarkan tombol lewat {@link #tambah}.
 */
public class BarAksiBaris<T> extends JPanel {

    private static final long serialVersionUID = 1L;
    /** Ruang minimum untuk teks di kiri tombol; kurang dari ini tombol pindah ke bawah teks. */
    private static final int LEBAR_TEKS_MIN = 400;

    /** Satu tombol + aturan boleh/tidaknya untuk baris terpilih. */
    private record Aksi<T>(JButton tombol, Function<T, String> alasan) {
    }

    private final transient TabelData<T> tabel;
    private final transient Function<T, String> ringkasan;
    private final transient List<Aksi<T>> daftarAksi = new ArrayList<>();
    private final String petunjuk;
    private final JLabel lblUtama = label(Tema.FONT_BIASA);
    private final JLabel lblAlasan = label(Tema.FONT_BIASA);
    private final JPanel panelTeks = new JPanel();
    private final JPanel panelTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
    private final JButton btnBatal = Tombol.sekunder("Batal pilih");
    private boolean bertumpuk;

    /**
     * @param tujuan    kelanjutan "Klik salah satu baris di tabel untuk ...", misalnya "mengubah data kamar"
     * @param ringkasan teks setelah "Dipilih: " untuk baris terpilih
     */
    public BarAksiBaris(TabelData<T> tabel, String tujuan, Function<T, String> ringkasan) {
        super(new BorderLayout(10, 6));
        this.tabel = tabel;
        this.ringkasan = ringkasan;
        this.petunjuk = "Klik salah satu baris di tabel untuk " + tujuan + ".";
        lblAlasan.setForeground(Tema.DASH_ORANYE_TUA);
        panelTeks.setOpaque(false);
        panelTombol.setOpaque(false);
        panelTombol.add(btnBatal); // paling kiri, supaya tombol lain tidak bergeser saat ia muncul
        btnBatal.addActionListener(e -> tabel.batalPilih());
        add(panelTeks, BorderLayout.CENTER);
        susun(false);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                susun(getWidth() < lebarSebaris());
            }
        });
        tabel.saatPilihanBerubah(this::perbarui);
        perbarui();
    }

    /**
     * @param alasan null jika aksi boleh untuk baris itu, atau kalimat alasan kenapa tidak boleh
     * @param aksi   dijalankan di EDT dengan baris terpilih
     */
    public final BarAksiBaris<T> tambah(JButton tombol, Function<T, String> alasan, Consumer<T> aksi) {
        daftarAksi.add(new Aksi<>(tombol, alasan));
        panelTombol.add(tombol);
        tombol.addActionListener(e -> {
            T terpilih = tabel.getTerpilih();
            if (terpilih != null) {
                aksi.accept(terpilih);
            }
        });
        perbarui();
        return this;
    }

    /** Aksi yang selalu boleh untuk baris mana pun. */
    public final BarAksiBaris<T> tambah(JButton tombol, Consumer<T> aksi) {
        return tambah(tombol, baris -> null, aksi);
    }

    /** Menghitung ulang teks dan tombol. Perlu dipanggil sendiri hanya jika aturannya berubah tanpa ganti pilihan. */
    public final void perbarui() {
        T terpilih = tabel.getTerpilih();
        boolean ada = terpilih != null;
        Set<String> alasan = new LinkedHashSet<>(); // alasan yang sama untuk dua tombol cukup tampil sekali
        for (Aksi<T> a : daftarAksi) {
            String tidakBoleh = ada ? a.alasan().apply(terpilih) : null;
            a.tombol().setEnabled(ada && tidakBoleh == null);
            if (tidakBoleh != null) {
                alasan.add(tidakBoleh);
            }
        }
        btnBatal.setVisible(ada);
        lblUtama.setText(ada ? "Dipilih: " + ringkasan.apply(terpilih) : petunjuk);
        lblUtama.setFont(ada ? Tema.FONT_TEBAL : Tema.FONT_BIASA);
        lblUtama.setForeground(ada ? Tema.PRIMER_GELAP : Tema.DASH_TEKS_REDUP);
        lblUtama.setToolTipText(ada ? lblUtama.getText() : null);
        lblAlasan.setText(String.join(". ", alasan));
        lblAlasan.setVisible(!alasan.isEmpty());
        setBackground(ada ? Tema.PRIMER_MUDA : Tema.DASH_LATAR);
        Color garis = ada ? Tema.PRIMER_GARIS : Tema.DASH_GARIS_KARTU;
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(garis),
                BorderFactory.createEmptyBorder(7, 12, 7, 6)));
        revalidate();
        repaint();
    }

    /** Tinggi tetap untuk setiap susunan, supaya tabel tidak ikut berubah ukuran saat baris dipilih. */
    @Override
    public Dimension getPreferredSize() {
        int tinggiTeks = lblUtama.getFontMetrics(Tema.FONT_TEBAL).getHeight();
        int tinggiTombol = btnBatal.getPreferredSize().height;
        int isi = bertumpuk ? tinggiTeks + 6 + tinggiTombol : Math.max(2 * tinggiTeks, tinggiTombol);
        return new Dimension(super.getPreferredSize().width, isi + 16);
    }

    private int lebarSebaris() {
        int lebar = btnBatal.getPreferredSize().width + 6;
        for (Aksi<T> a : daftarAksi) {
            lebar += a.tombol().getPreferredSize().width + 6;
        }
        int teks = lblUtama.getFontMetrics(Tema.FONT_BIASA).stringWidth(petunjuk);
        return lebar + Math.max(LEBAR_TEKS_MIN, teks) + 40;
    }

    /** Lebar cukup: teks dua baris di kiri, tombol di kanan. Sempit: teks satu baris di atas tombol. */
    private void susun(boolean sempit) {
        if (panelTeks.getComponentCount() > 0 && sempit == bertumpuk) {
            return;
        }
        bertumpuk = sempit;
        int sisa = 2 * lblUtama.getFontMetrics(Tema.FONT_TEBAL).getHeight() - btnBatal.getPreferredSize().height;
        ((FlowLayout) panelTombol.getLayout()).setVgap(sempit ? 0 : Math.max(0, sisa / 2)); // tombol di tengah bar
        panelTeks.removeAll();
        panelTeks.setLayout(new BoxLayout(panelTeks, sempit ? BoxLayout.X_AXIS : BoxLayout.Y_AXIS));
        if (!sempit) {
            panelTeks.add(Box.createVerticalGlue());
        }
        panelTeks.add(lblUtama);
        if (sempit) {
            panelTeks.add(Box.createHorizontalStrut(12));
        }
        panelTeks.add(lblAlasan);
        panelTeks.add(Box.createGlue());
        remove(panelTombol);
        add(panelTombol, sempit ? BorderLayout.SOUTH : BorderLayout.EAST);
        revalidate();
        repaint();
    }

    private static JLabel label(Font font) {
        JLabel lbl = new JLabel() {
            private static final long serialVersionUID = 1L;

            /** Boleh menyempit: nama yang sangat panjang dipotong "..." dan tetap terbaca di tooltip. */
            @Override
            public Dimension getMinimumSize() {
                return new Dimension(0, super.getMinimumSize().height);
            }
        };
        lbl.putClientProperty("html.disable", Boolean.TRUE); // teks "<html>" dari data tampil apa adanya
        lbl.setFont(font);
        Tema.padding(lbl, 0, 0, 0, 6); // ruang cadangan agar huruf akhir tidak terpotong
        return lbl;
    }
}
