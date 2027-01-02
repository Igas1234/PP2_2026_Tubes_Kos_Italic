package kos.view.komponen;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.util.List;

import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.MediaPrintableArea;
import javax.print.attribute.standard.MediaSizeName;
import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;

import kos.util.Tema;

/**
 * Tabel khusus cetak (tidak ditampilkan di halaman): berisi data laporan + baris total.
 *
 * Pencetakan memakai {@link JTable#print} bawaan Swing. Header bawaan hanya satu baris
 * dan terpotong jika panjang, jadi {@link #getPrintable} dibungkus supaya setiap baris
 * header (nama kos, judul, parameter) digambar sendiri di setiap halaman.
 */
public class TabelCetak extends JTable {

    private static final long serialVersionUID = 1L;

    private static final int MARGIN_MM = 15;
    private static final int LEBAR_A4_MM = 210;
    private static final int TINGGI_A4_MM = 297;
    private static final double POIN_PER_MM = 72 / 25.4;
    /** Lebar area cetak dalam poin; tabel dilebarkan sampai memenuhi halaman. */
    private static final int LEBAR_ISI = (int) ((LEBAR_A4_MM - 2 * MARGIN_MM) * POIN_PER_MM);

    private static final Font FONT_ISI = new Font(Tema.NAMA_FONT, Font.PLAIN, 10);
    private static final Font FONT_ISI_TEBAL = new Font(Tema.NAMA_FONT, Font.BOLD, 10);
    private static final Font[] FONT_KEPALA = {
        new Font(Tema.NAMA_FONT, Font.PLAIN, 10),
        new Font(Tema.NAMA_FONT, Font.BOLD, 16),
        new Font(Tema.NAMA_FONT, Font.PLAIN, 11)};
    private static final int JARAK_KEPALA = 12;

    private final transient MessageFormat header;
    private final transient MessageFormat footer = new MessageFormat("Halaman {0}");

    private TabelCetak(DefaultTableModel model, int[] perataan, String judul, String parameter) {
        super(model);
        header = new MessageFormat("Kosan Italic\n" + judul + "\n" + parameter);
        setFont(FONT_ISI);
        setRowHeight(20);
        setBackground(Color.WHITE);
        setGridColor(Tema.DASH_GARIS_KARTU);
        setShowGrid(true);
        setAutoResizeMode(AUTO_RESIZE_OFF);
        setDefaultRenderer(Object.class, new PenampilCetak(perataan, false));
        getTableHeader().setDefaultRenderer(new PenampilCetak(perataan, true));
        aturLebar();
        // Tabel ini tidak pernah masuk ke jendela, jadi ukurannya harus ditentukan sendiri.
        setSize(getPreferredSize());
        getTableHeader().setSize(getTableHeader().getPreferredSize());
    }

    /**
     * @param kolomTotal indeks kolom (di {@code kolom}) tempat nilai total ditulis
     * @param total      total yang sudah diformat, misalnya "Rp4.105.000"
     */
    public static <T> TabelCetak buat(String judul, String parameter, List<Kolom<T>> kolom, List<T> data,
            int kolomTotal, String total) {
        int n = kolom.size() + 1;
        Object[] judulKolom = new Object[n];
        int[] perataan = new int[n];
        judulKolom[0] = "No";
        perataan[0] = SwingConstants.CENTER;
        for (int k = 1; k < n; k++) {
            judulKolom[k] = kolom.get(k - 1).judul();
            perataan[k] = kolom.get(k - 1).perataan();
        }
        DefaultTableModel model = new DefaultTableModel(judulKolom, 0);
        for (T d : data) {
            Object[] baris = new Object[n];
            baris[0] = model.getRowCount() + 1;
            for (int k = 1; k < n; k++) {
                baris[k] = kolom.get(k - 1).nilai().apply(d);
            }
            model.addRow(baris);
        }
        Object[] barisTotal = new Object[n];
        barisTotal[1] = "TOTAL";
        barisTotal[kolomTotal + 1] = total;
        model.addRow(barisTotal);
        return new TabelCetak(model, perataan, judul, parameter);
    }

    @Override
    public boolean isCellEditable(int baris, int kolom) {
        return false;
    }

    /** Dipanggil {@link JTable#print} dan pratinjau, jadi hasil keduanya sama. */
    @Override
    public Printable getPrintable(PrintMode mode, MessageFormat header, MessageFormat footer) {
        Printable isi = super.getPrintable(mode, null, footer);
        return (g, format, halaman) -> cetakHalaman(isi, header, g, format, halaman);
    }

    /** Printable untuk pratinjau; setiap pemanggilan mulai dari halaman pertama. */
    Printable printablePratinjau() {
        return getPrintable(PrintMode.FIT_WIDTH, header, footer);
    }

    /**
     * Membuka dialog printer lalu mencetak. Proses cetaknya berjalan di thread terpisah oleh
     * Swing (interactive = true), sehingga aplikasi tidak macet.
     *
     * @return false jika pengguna membatalkan
     */
    public boolean cetak() throws PrinterException {
        return print(PrintMode.FIT_WIDTH, header, footer, true, atribut(), true);
    }

    static PrintRequestAttributeSet atribut() {
        PrintRequestAttributeSet a = new HashPrintRequestAttributeSet();
        a.add(MediaSizeName.ISO_A4);
        a.add(new MediaPrintableArea(MARGIN_MM, MARGIN_MM, LEBAR_A4_MM - 2 * MARGIN_MM,
                TINGGI_A4_MM - 2 * MARGIN_MM, MediaPrintableArea.MM));
        return a;
    }

    /** Halaman A4 dengan margin yang sama dengan {@link #atribut()}. */
    static PageFormat halamanA4() {
        Paper kertas = new Paper();
        kertas.setSize(LEBAR_A4_MM * POIN_PER_MM, TINGGI_A4_MM * POIN_PER_MM);
        kertas.setImageableArea(MARGIN_MM * POIN_PER_MM, MARGIN_MM * POIN_PER_MM,
                (LEBAR_A4_MM - 2 * MARGIN_MM) * POIN_PER_MM, (TINGGI_A4_MM - 2 * MARGIN_MM) * POIN_PER_MM);
        PageFormat format = new PageFormat();
        format.setPaper(kertas);
        return format;
    }

    /** Kepala laporan digambar di atas, lalu tabel dicetak di sisa ruang di bawahnya. */
    private static int cetakHalaman(Printable isi, MessageFormat header, Graphics g, PageFormat format, int halaman)
            throws PrinterException {
        String[] baris = header.format(new Object[] {halaman + 1}).split("\n");
        double tinggi = JARAK_KEPALA;
        for (int i = 0; i < baris.length; i++) {
            tinggi += g.getFontMetrics(FONT_KEPALA[i]).getHeight();
        }
        final double tinggiKepala = tinggi;
        PageFormat sisa = new PageFormat() {
            @Override
            public double getImageableX() {
                return format.getImageableX();
            }

            @Override
            public double getImageableY() {
                return format.getImageableY() + tinggiKepala;
            }

            @Override
            public double getImageableWidth() {
                return format.getImageableWidth();
            }

            @Override
            public double getImageableHeight() {
                return format.getImageableHeight() - tinggiKepala;
            }
        };
        Graphics2D gIsi = (Graphics2D) g.create();
        try {
            if (isi.print(gIsi, sisa, halaman) == NO_SUCH_PAGE) {
                return NO_SUCH_PAGE;
            }
        } finally {
            gIsi.dispose();
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.translate(format.getImageableX(), format.getImageableY());
            g2.setColor(Color.BLACK);
            float y = 0;
            for (int i = 0; i < baris.length; i++) {
                g2.setFont(FONT_KEPALA[i]);
                FontMetrics fm = g2.getFontMetrics();
                float x = (float) ((format.getImageableWidth() - fm.stringWidth(baris[i])) / 2);
                g2.drawString(baris[i], x, y + fm.getAscent());
                y += fm.getHeight();
            }
        } finally {
            g2.dispose();
        }
        return PAGE_EXISTS;
    }

    private static final int NO_SUCH_PAGE = Printable.NO_SUCH_PAGE;
    private static final int PAGE_EXISTS = Printable.PAGE_EXISTS;

    /** Lebar kolom mengikuti isi terpanjang (tidak ada teks terpotong), lalu dilebarkan ke lebar halaman. */
    private void aturLebar() {
        int n = getColumnCount();
        int[] lebar = new int[n];
        int jumlah = 0;
        for (int k = 0; k < n; k++) {
            lebar[k] = getTableHeader().getDefaultRenderer()
                    .getTableCellRendererComponent(this, getColumnName(k), false, false, -1, k).getPreferredSize().width;
            for (int b = 0; b < getRowCount(); b++) {
                lebar[k] = Math.max(lebar[k], prepareRenderer(getCellRenderer(b, k), b, k).getPreferredSize().width);
            }
            lebar[k] += 3;
            jumlah += lebar[k];
        }
        int tambahan = Math.max(0, LEBAR_ISI - jumlah) / Math.max(1, n - 1);
        for (int k = 0; k < n; k++) {
            TableColumn kolom = getColumnModel().getColumn(k);
            kolom.setPreferredWidth(lebar[k] + (k == 0 ? 0 : tambahan));
            kolom.setWidth(kolom.getPreferredWidth());
        }
    }

    private static final class PenampilCetak extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final int[] perataan;
        private final boolean judul;

        PenampilCetak(int[] perataan, boolean judul) {
            this.perataan = perataan;
            this.judul = judul;
            putClientProperty("html.disable", Boolean.TRUE);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object nilai, boolean pilih, boolean fokus,
                int b, int k) {
            super.getTableCellRendererComponent(t, nilai, false, false, b, k);
            boolean total = !judul && b == t.getRowCount() - 1;
            setOpaque(true);
            setHorizontalAlignment(perataan[k]);
            setFont(judul || total ? FONT_ISI_TEBAL : FONT_ISI);
            setForeground(Color.BLACK);
            setBackground(judul || total ? Tema.DASH_TRACK : Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(judul ? 5 : 0, 5, judul ? 5 : 0, 5));
            return this;
        }
    }
}
