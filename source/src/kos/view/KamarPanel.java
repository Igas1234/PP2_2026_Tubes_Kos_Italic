package kos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

import kos.controller.KamarController;
import kos.model.Kamar;
import kos.util.Tema;

/**
 * Halaman Data Kamar (tahap awal: daftar + pencarian). Contoh pola yang
 * dipakai semua halaman: View -> Controller (di SwingWorker) -> tampil di EDT.
 * Form tambah/ubah kamar menyusul di tahap berikutnya.
 */
public class KamarPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final KamarController kamarController = new KamarController();

    private final JTextField txtCari = new JTextField(12);
    private final JComboBox<String> cmbStatus =
            new JComboBox<>(new String[] {"Semua", Kamar.STATUS_KOSONG, Kamar.STATUS_TERISI, Kamar.STATUS_PERBAIKAN});
    private final JButton btnCari = new JButton("Cari");
    private final JLabel lblInfo = new JLabel(" ");
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {"No", "Nomor Kamar", "Tipe", "Lantai", "Status"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public KamarPanel() {
        super(new BorderLayout(0, 12));
        setBackground(Tema.LATAR);
        Tema.padding(this, 24, 24, 24, 24);

        JPanel atas = new JPanel(new BorderLayout());
        atas.setOpaque(false);
        atas.add(Tema.labelJudul("Data Kamar"), BorderLayout.NORTH);

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 8));
        filter.setOpaque(false);
        filter.add(new JLabel("Nomor:"));
        filter.add(txtCari);
        filter.add(new JLabel("Status:"));
        filter.add(cmbStatus);
        Tema.gayaTombolUtama(btnCari);
        filter.add(btnCari);
        atas.add(filter, BorderLayout.SOUTH);

        JTable tabel = new JTable(model);
        tabel.setRowHeight(26);
        tabel.getTableHeader().setReorderingAllowed(false);

        add(atas, BorderLayout.NORTH);
        add(new JScrollPane(tabel), BorderLayout.CENTER);
        lblInfo.setForeground(Tema.TEKS_REDUP);
        add(lblInfo, BorderLayout.SOUTH);

        btnCari.addActionListener(e -> muatData());
        txtCari.addActionListener(e -> muatData());

        muatData();
    }

    private void muatData() {
        final String kataKunci = txtCari.getText();
        final String status = (String) cmbStatus.getSelectedItem();
        btnCari.setEnabled(false);
        lblInfo.setText("Memuat data...");

        new SwingWorker<List<Kamar>, Void>() {
            @Override
            protected List<Kamar> doInBackground() throws Exception {
                return kamarController.cari(kataKunci, status);
            }

            @Override
            protected void done() {
                btnCari.setEnabled(true);
                try {
                    List<Kamar> daftar = get();
                    model.setRowCount(0);
                    int no = 1;
                    for (Kamar k : daftar) {
                        model.addRow(new Object[] {no++, k.getNomorKamar(), k.getNamaTipe(), k.getLantai(), k.getStatus()});
                    }
                    lblInfo.setText(daftar.size() + " kamar ditemukan.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (Exception ex) {
                    lblInfo.setText("Gagal memuat data.");
                    Pesan.kesalahan(KamarPanel.this, ex);
                }
            }
        }.execute();
    }
}
