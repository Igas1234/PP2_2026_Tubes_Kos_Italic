package kos.view.komponen;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import kos.util.Tema;

/**
 * Baris di atas tabel: filter (kata kunci + status) di kiri, tombol untuk seluruh isi tabel di kanan.
 * Bagian filter opsional, karena tidak semua halaman punya pencarian.
 */
public class BarPencarian extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JPanel kiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
    private final JPanel kanan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
    private final JTextField txtCari = new JTextField(14);
    private final JComboBox<String> cmbStatus = new JComboBox<>();
    private final JButton btnCari = Tombol.sekunder("Cari");

    /** Bar tanpa filter, hanya tombol aksi. */
    public BarPencarian() {
        super(new BorderLayout());
        setOpaque(false);
        kiri.setOpaque(false);
        kanan.setOpaque(false);
        add(kiri, BorderLayout.CENTER);
        add(kanan, BorderLayout.EAST);
    }

    /**
     * @param label   label kolom kata kunci
     * @param petunjuk tooltip: kolom apa saja yang dicari
     * @param status  isi combo status; kosongkan jika halaman tidak punya filter status
     */
    public BarPencarian(String label, String petunjuk, String... status) {
        this();
        txtCari.setToolTipText(petunjuk);
        tambahFilter(label, txtCari);
        if (status.length > 0) {
            tambahFilterStatus(status);
        }
        tambahTombolCari("Cari");
    }

    /** Menambah input filter sendiri (misalnya tanggal atau periode) di sebelah kiri. */
    public final void tambahFilter(String label, JComponent input) {
        kiri.add(label(label));
        kiri.add(input);
    }

    public final void tambahFilterStatus(String... status) {
        for (String s : status) {
            cmbStatus.addItem(s);
        }
        cmbStatus.setPrototypeDisplayValue("belum_lunas   "); // lebar cukup untuk semua status
        tambahFilter("Status:", cmbStatus);
    }

    /** Dipanggil terakhir, setelah semua filter ditambahkan. */
    public final void tambahTombolCari(String teks) {
        btnCari.setText(teks);
        kiri.add(btnCari);
    }

    public void setStatus(String status) {
        cmbStatus.setSelectedItem(status);
    }

    private static JLabel label(String teks) {
        JLabel lbl = new JLabel(teks);
        lbl.setFont(Tema.FONT_BIASA);
        lbl.setForeground(Tema.DASH_TEKS);
        Tema.padding(lbl, 0, 0, 0, 4); // ruang cadangan agar huruf akhir tidak terpotong
        return lbl;
    }

    public void saatCari(Runnable aksi) {
        btnCari.addActionListener(e -> aksi.run());
        txtCari.addActionListener(e -> aksi.run()); // tekan Enter
        cmbStatus.addActionListener(e -> aksi.run());
    }

    public void tambahAksi(JButton tombol) {
        kanan.add(tombol);
    }

    public String getKataKunci() {
        return txtCari.getText().trim();
    }

    public String getStatus() {
        return (String) cmbStatus.getSelectedItem();
    }
}
