package kos.view;

import java.awt.BorderLayout;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import kos.util.FormatAngka;
import kos.util.Tema;
import kos.view.grafik.PanelKartu;
import kos.view.komponen.BarPencarian;
import kos.view.komponen.BisaMuatUlang;
import kos.view.komponen.DialogPratinjau;
import kos.view.komponen.Kolom;
import kos.view.komponen.TabelCetak;
import kos.view.komponen.TabelData;
import kos.view.komponen.TugasLatar;
import kos.view.komponen.Tombol;

/**
 * Kerangka satu tab laporan: filter, tabel, total, serta tombol Pratinjau dan Cetak.
 * Yang dicetak selalu data yang SEDANG TAMPIL beserta parameternya, bukan filter yang
 * mungkin sudah diganti tetapi belum ditampilkan.
 */
abstract class TabLaporan<T> extends JPanel implements BisaMuatUlang {

    private static final long serialVersionUID = 1L;
    private static final String PETUNJUK_AWAL = "Klik Tampilkan dulu untuk memuat laporan";

    /** Pekerjaan pengambilan data + teks parameternya, misalnya "Periode: November 2026". */
    protected record Permintaan<T>(String parameter, Callable<List<T>> kerja) {
    }

    protected final BarPencarian bar = new BarPencarian();
    private final String judul;
    private final String labelTotal;
    private final int kolomTotal;
    private final transient List<Kolom<T>> kolom;
    private final TabelData<T> tabel;
    private final PanelKartu kartu;
    /** Alasan Pratinjau dan Cetak nonaktif; disembunyikan jika laporan siap dicetak. */
    private final JLabel lblPetunjuk = new JLabel(" ", SwingConstants.RIGHT);
    private final JLabel lblTotal = new JLabel(" ", SwingConstants.RIGHT);
    private final JButton btnPratinjau = Tombol.sekunder("Pratinjau");
    private final JButton btnCetak = Tombol.utama("Cetak");

    private transient List<T> dataTampil = List.of();
    private String parameterTampil = "";
    private int nomorPermintaan;

    /** @param kolomTotal indeks kolom di {@code kolom} yang dijumlahkan */
    protected TabLaporan(String judul, String labelTotal, List<Kolom<T>> kolom, int kolomTotal) {
        super(new BorderLayout());
        this.judul = judul;
        this.labelTotal = labelTotal;
        this.kolom = kolom;
        this.kolomTotal = kolomTotal;
        this.tabel = new TabelData<>(kolom);
        setBackground(Tema.DASH_LATAR);
        Tema.padding(this, 10, 0, 0, 0);

        lblTotal.setFont(Tema.FONT_SUBJUDUL);
        lblTotal.setForeground(Tema.DASH_TEKS);
        Tema.padding(lblTotal, 4, 0, 2, 12);
        JPanel isi = new JPanel(new BorderLayout(0, 8));
        isi.setOpaque(false);
        lblPetunjuk.setFont(Tema.FONT_BIASA);
        lblPetunjuk.setForeground(Tema.DASH_ORANYE_TUA);
        Tema.padding(lblPetunjuk, 2, 0, 0, 10);
        JPanel atas = new JPanel(new BorderLayout());
        atas.setOpaque(false);
        atas.add(bar, BorderLayout.NORTH);
        atas.add(lblPetunjuk, BorderLayout.SOUTH);
        isi.add(atas, BorderLayout.NORTH);
        isi.add(tabel, BorderLayout.CENTER);
        isi.add(lblTotal, BorderLayout.SOUTH);
        kartu = new PanelKartu(judul, isi);
        add(kartu, BorderLayout.CENTER);

        bar.tambahAksi(btnPratinjau);
        bar.tambahAksi(btnCetak);
        bar.saatCari(this::muatUlang);
        btnPratinjau.addActionListener(e -> pratinjau());
        btnCetak.addActionListener(e -> cetak());
        tabel.setHanyaBaca();
        setData(List.of(), "", PETUNJUK_AWAL);
    }

    /** Dipanggil di EDT: membaca filter. Boleh melempar IllegalArgumentException jika isinya salah. */
    protected abstract Permintaan<T> siapkan();

    protected abstract BigDecimal hitungTotal(List<T> data);

    @Override
    public final void muatUlang() {
        final Permintaan<T> minta;
        try {
            minta = siapkan();
        } catch (IllegalArgumentException ex) {
            Pesan.kesalahan(this, ex);
            return;
        }
        final int nomor = ++nomorPermintaan;
        kartu.setKeterangan("Memuat data...");
        TugasLatar.jalankan(minta.kerja(), data -> {
            if (nomor == nomorPermintaan) {
                setData(data, minta.parameter(), "Tidak ada data untuk dicetak. Ganti filter, lalu klik Tampilkan");
                tabel.setData(data);
            }
        }, ex -> {
            if (nomor == nomorPermintaan) {
                setData(List.of(), "Gagal memuat data", PETUNJUK_AWAL);
                tabel.setPesan("Gagal memuat data");
                Pesan.kesalahan(this, ex);
            }
        });
    }

    /** @param petunjukKosong teks di bawah tombol jika {@code data} kosong */
    private void setData(List<T> data, String parameter, String petunjukKosong) {
        dataTampil = data;
        parameterTampil = parameter;
        kartu.setKeterangan(parameter);
        lblTotal.setText(labelTotal + ": " + FormatAngka.rupiah(hitungTotal(data)));
        lblPetunjuk.setText(petunjukKosong);
        lblPetunjuk.setVisible(data.isEmpty());
        btnPratinjau.setEnabled(!data.isEmpty());
        btnCetak.setEnabled(!data.isEmpty());
    }

    private TabelCetak buatTabelCetak() {
        return TabelCetak.buat(judul, parameterTampil, kolom, dataTampil, kolomTotal,
                FormatAngka.rupiah(hitungTotal(dataTampil)));
    }

    private void pratinjau() {
        try {
            new DialogPratinjau(this, judul, buatTabelCetak(), this::cetak).setVisible(true);
        } catch (PrinterException ex) {
            Pesan.peringatan(this, "Pratinjau tidak bisa dibuat.\nDetail: " + ex.getMessage());
        }
    }

    private void cetak() {
        try {
            if (buatTabelCetak().cetak()) {
                Pesan.info(this, judul + " sudah dikirim ke printer.");
            }
        } catch (PrinterException ex) {
            Pesan.peringatan(this, "Laporan gagal dicetak. Periksa printer lalu coba lagi.\nDetail: "
                    + ex.getMessage());
        }
    }
}
