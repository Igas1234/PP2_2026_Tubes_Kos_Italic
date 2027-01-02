package kos.view.komponen;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import kos.util.Tema;
import kos.view.Pesan;
import kos.view.grafik.PanelKartu;

/**
 * Kerangka halaman daftar: judul, kartu putih berisi {@link BarPencarian} dan
 * {@link TabelData}, aksi umum di kanan atas, {@link BarAksiBaris} di bawah tabel, serta pemuatan data lewat SwingWorker. Kelas turunan cukup
 * menentukan kolom, filter, tombol, dan controller mana yang dipanggil.
 */
public abstract class HalamanDaftar<T> extends JPanel implements BisaMuatUlang {

    private static final long serialVersionUID = 1L;
    private static final int TINGGI_RINCIAN_MIN = 132;
    private static final int TINGGI_RINCIAN_MAKS = 190;

    protected final BarPencarian bar;
    protected final TabelData<T> tabel;
    private final JPanel header = new JPanel(new BorderLayout(12, 0));
    private final PanelKartu kartu;
    private final JPanel isi = new JPanel(new BorderLayout(0, 8));
    private PanelKartu rincian;
    private final String satuan;
    /** Nomor permintaan terakhir; hasil permintaan yang lebih lama diabaikan. */
    private int permintaan;

    /** @param satuan kata benda untuk jumlah data, misalnya "kamar" */
    protected HalamanDaftar(String judul, String subjudul, String judulKartu, String satuan,
            BarPencarian bar, List<Kolom<T>> kolom) {
        super(new BorderLayout(0, 12));
        this.bar = bar;
        this.tabel = new TabelData<>(kolom);
        this.satuan = satuan;
        setBackground(Tema.DASH_LATAR);
        Tema.padding(this, 18, 22, 16, 22);

        header.setOpaque(false);
        JLabel sub = new JLabel(subjudul);
        sub.setFont(Tema.FONT_BIASA);
        sub.setForeground(Tema.DASH_TEKS_REDUP);
        JPanel kiri = new JPanel(new BorderLayout(0, 2));
        kiri.setOpaque(false);
        kiri.add(Tema.labelJudul(judul), BorderLayout.NORTH);
        kiri.add(sub, BorderLayout.SOUTH);
        header.add(kiri, BorderLayout.CENTER);

        isi.setOpaque(false);
        isi.add(bar, BorderLayout.NORTH);
        isi.add(tabel, BorderLayout.CENTER);
        kartu = new PanelKartu(judulKartu, isi);

        add(header, BorderLayout.NORTH);
        add(kartu, BorderLayout.CENTER);
        bar.saatCari(this::muatUlang);
    }

    /**
     * Dipanggil di EDT: baca nilai filter ke variabel lokal, lalu kembalikan
     * pekerjaan (pemanggilan controller) yang akan dijalankan di thread latar.
     */
    protected abstract Callable<List<T>> siapkanPencarian();

    /** Aksi umum yang tidak butuh baris terpilih (Tambah, Check-in, ...): di kanan judul halaman. */
    protected final void tambahAksiHeader(JButton... tombol) {
        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 8));
        aksi.setOpaque(false);
        for (JButton t : tombol) {
            aksi.add(t);
        }
        header.add(aksi, BorderLayout.EAST);
    }

    /** Aksi untuk baris terpilih: bar tepat di bawah tabel. */
    protected final void pasangBarAksi(BarAksiBaris<T> barAksi) {
        isi.add(barAksi, BorderLayout.SOUTH);
    }

    /** Kartu kedua di bawah daftar, berisi rincian baris terpilih. */
    protected final void pasangRincian(PanelKartu kartuRincian) {
        rincian = kartuRincian;
        add(kartuRincian, BorderLayout.SOUTH);
    }

    /** Di jendela pendek kartu rincian ikut memendek, supaya daftar utama tetap menampilkan beberapa baris. */
    @Override
    public void doLayout() {
        if (rincian != null) {
            int tinggi = Math.max(TINGGI_RINCIAN_MIN, Math.min(TINGGI_RINCIAN_MAKS, getHeight() * 27 / 100));
            rincian.setPreferredSize(new Dimension(60, tinggi));
        }
        super.doLayout();
    }

    /** Memuat data sesuai filter yang sedang terisi. Dipanggil di EDT. */
    @Override
    public final void muatUlang() {
        Callable<List<T>> pencarian;
        try {
            pencarian = siapkanPencarian();
        } catch (IllegalArgumentException ex) { // isi filter salah, misalnya tanggal
            Pesan.kesalahan(this, ex);
            return;
        }
        final int nomor = ++permintaan;
        kartu.setKeterangan("Memuat data...");
        TugasLatar.jalankan(pencarian, data -> {
            if (nomor != permintaan) {
                return; // sudah ada pencarian yang lebih baru
            }
            tabel.setData(data);
            kartu.setKeterangan(data.size() + " " + satuan);
        }, ex -> {
            if (nomor != permintaan) {
                return;
            }
            tabel.setPesan("Gagal memuat data");
            kartu.setKeterangan("Gagal memuat data");
            Pesan.kesalahan(this, ex);
        });
    }
}
