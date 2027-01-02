package kos.view.komponen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import kos.util.Tema;

/**
 * Tabel read-only untuk daftar objek {@code T}. Kolom "No" dibuat otomatis, dan
 * jika tidak ada baris tampil pesan di tengah tabel ("Data tidak ditemukan").
 */
public class TabelData<T> extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final String PESAN_KOSONG = "Data tidak ditemukan";

    private final transient List<Kolom<T>> kolom;
    private transient List<T> baris = List.of();
    private String pesan = "Memuat data...";
    private final ModelTabel model = new ModelTabel();
    private final JTable tabel = new JTable(model) {
        private static final long serialVersionUID = 1L;

        /** Lebar mengikuti panel; jika panel terlalu sempit, muncul scroll mendatar. */
        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getParent() == null || getPreferredSize().width <= getParent().getWidth();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getRowCount() == 0) {
                gambarPesan(g, getWidth(), getHeight());
            }
        }
    };

    public TabelData(List<Kolom<T>> kolom) {
        super(new BorderLayout());
        this.kolom = List.copyOf(kolom);
        setOpaque(false);

        // Kolom dibangun ulang karena field kolom baru terisi setelah JTable dibuat.
        model.fireTableStructureChanged();
        tabel.setFont(Tema.FONT_BIASA);
        tabel.setRowHeight(32);
        tabel.setFillsViewportHeight(true); // supaya pesan kosong bisa digambar di tengah
        tabel.setBackground(Tema.DASH_KARTU);
        tabel.setShowGrid(false);
        tabel.setIntercellSpacing(new Dimension(0, 0));
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getTableHeader().setReorderingAllowed(false);
        tabel.getTableHeader().setDefaultRenderer(new PenampilJudul());
        tabel.setDefaultRenderer(Object.class, new PenampilSel());
        tabel.getColumnModel().getColumn(0).setPreferredWidth(40);
        tabel.getColumnModel().getColumn(0).setMaxWidth(56);
        for (int i = 0; i < this.kolom.size(); i++) {
            tabel.getColumnModel().getColumn(i + 1).setPreferredWidth(this.kolom.get(i).lebar());
        }

        JScrollPane gulir = new JScrollPane(tabel);
        gulir.setBorder(BorderFactory.createLineBorder(Tema.DASH_GARIS_KARTU));
        gulir.getViewport().setBackground(Tema.DASH_KARTU);
        add(gulir, BorderLayout.CENTER);
    }

    /** Mengganti seluruh isi tabel. Harus dipanggil di EDT. */
    public void setData(List<T> data) {
        baris = List.copyOf(data);
        pesan = PESAN_KOSONG;
        model.fireTableDataChanged();
    }

    /** Mengosongkan tabel dan menampilkan pesan lain, misalnya saat gagal memuat. */
    public void setPesan(String pesan) {
        baris = List.of();
        this.pesan = pesan;
        model.fireTableDataChanged();
    }

    /** Objek pada baris terpilih, atau null jika tidak ada. */
    public T getTerpilih() {
        int i = tabel.getSelectedRow();
        return i < 0 || i >= baris.size() ? null : baris.get(i);
    }

    public void saatPilihanBerubah(Runnable aksi) {
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                aksi.run();
            }
        });
    }

    public void saatKlikGanda(Runnable aksi) {
        tabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tabel.rowAtPoint(e.getPoint()) >= 0) {
                    aksi.run();
                }
            }
        });
    }

    private void gambarPesan(Graphics g, int lebar, int tinggi) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(Tema.FONT_BIASA);
        g2.setColor(Tema.DASH_TEKS_REDUP);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(pesan, (lebar - fm.stringWidth(pesan)) / 2, tinggi / 2);
        g2.dispose();
    }

    /** isCellEditable bawaan AbstractTableModel selalu false, jadi tabel read-only. */
    private final class ModelTabel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;

        @Override
        public int getRowCount() {
            return baris == null ? 0 : baris.size();
        }

        @Override
        public int getColumnCount() {
            return kolom == null ? 0 : kolom.size() + 1;
        }

        @Override
        public String getColumnName(int k) {
            return k == 0 ? "No" : kolom.get(k - 1).judul();
        }

        @Override
        public Object getValueAt(int b, int k) {
            if (k == 0) {
                return b + 1;
            }
            Object nilai = kolom.get(k - 1).nilai().apply(baris.get(b));
            return nilai == null || nilai.toString().isBlank() ? "-" : nilai;
        }
    }

    private int perataan(int k) {
        return k == 0 ? SwingConstants.CENTER : kolom.get(k - 1).perataan();
    }

    private final class PenampilJudul extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object nilai, boolean pilih, boolean fokus,
                int b, int k) {
            super.getTableCellRendererComponent(t, nilai, false, false, b, k);
            setHorizontalAlignment(perataan(k));
            setOpaque(true);
            setFont(Tema.FONT_TEBAL);
            setBackground(Tema.DASH_LATAR);
            setForeground(Tema.DASH_TEKS);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.DASH_GARIS_KARTU),
                    BorderFactory.createEmptyBorder(8, 8, 8, 8)));
            return this;
        }
    }

    private final class PenampilSel extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        PenampilSel() {
            putClientProperty("html.disable", Boolean.TRUE); // teks "<html>" dari data tampil apa adanya
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object nilai, boolean pilih, boolean fokus,
                int b, int k) {
            super.getTableCellRendererComponent(t, nilai, pilih, false, b, k);
            Color warna = Tema.DASH_TEKS;
            boolean berwarna = k > 0 && kolom.get(k - 1).warna() != null;
            if (berwarna) {
                warna = kolom.get(k - 1).warna().apply(baris.get(b));
            }
            setHorizontalAlignment(perataan(k));
            setOpaque(true);
            setFont(berwarna ? Tema.FONT_TEBAL : Tema.FONT_BIASA);
            setBackground(pilih ? Tema.PRIMER : Tema.DASH_KARTU);
            setForeground(pilih ? Tema.PUTIH : warna);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.DASH_GRID),
                    BorderFactory.createEmptyBorder(0, 8, 0, 8)));
            setToolTipText(k == 0 ? null : nilai.toString()); // teks panjang yang terpotong bisa dibaca
            return this;
        }
    }
}
