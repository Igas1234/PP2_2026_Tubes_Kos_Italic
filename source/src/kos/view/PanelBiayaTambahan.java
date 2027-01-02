package kos.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import kos.model.BiayaTambahan;
import kos.util.FormatAngka;
import kos.view.komponen.InputRupiah;
import kos.view.komponen.Kolom;
import kos.view.komponen.TabelData;
import kos.view.komponen.Tombol;

/** Daftar biaya tambahan di form Terbitkan Tagihan: baris input di atas, tabel di bawah. */
class PanelBiayaTambahan extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JComboBox<String> cmbJenis =
            new JComboBox<>(new String[] {"listrik", "air", "laundry", "lainnya"});
    private final JTextField txtKeterangan = new JTextField(14);
    private final InputRupiah txtJumlah = new InputRupiah(8);
    private final JButton btnHapus = Tombol.sekunder("Hapus");
    private final transient List<BiayaTambahan> daftar = new ArrayList<>();
    private final TabelData<BiayaTambahan> tabel = new TabelData<>(List.of(
            Kolom.teks("Jenis", 80, BiayaTambahan::getJenis),
            Kolom.teks("Keterangan", 200, BiayaTambahan::getKeterangan),
            Kolom.kanan("Jumlah", 110, b -> FormatAngka.rupiah(b.hitungJumlah()))));

    PanelBiayaTambahan() {
        super(new BorderLayout(0, 6));
        setOpaque(false);
        JButton btnTambah = Tombol.sekunder("Tambah");
        JPanel input = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        input.setOpaque(false);
        cmbJenis.setToolTipText("Jenis biaya");
        txtKeterangan.setToolTipText("Keterangan, misalnya Token listrik");
        txtJumlah.setToolTipText("Jumlah dalam rupiah");
        input.add(cmbJenis);
        input.add(txtKeterangan);
        input.add(new JLabel("Rp"));
        input.add(txtJumlah);
        input.add(btnTambah);
        input.add(btnHapus);
        tabel.setPreferredSize(new Dimension(0, 130));
        add(input, BorderLayout.NORTH);
        add(tabel, BorderLayout.CENTER);

        btnTambah.addActionListener(e -> tambah());
        txtKeterangan.addActionListener(e -> tambah()); // Enter di sini menambah biaya, bukan menyimpan tagihan
        txtJumlah.addActionListener(e -> tambah());
        btnHapus.addActionListener(e -> {
            daftar.remove(tabel.getTerpilih());
            segarkan();
        });
        tabel.saatPilihanBerubah(() -> btnHapus.setEnabled(tabel.getTerpilih() != null));
        segarkan();
    }

    private void tambah() {
        try {
            BigDecimal jumlah = txtJumlah.ambil("Jumlah biaya");
            if (jumlah == null || jumlah.signum() <= 0) {
                throw new IllegalArgumentException("Jumlah biaya harus lebih dari 0.");
            }
            daftar.add(new BiayaTambahan((String) cmbJenis.getSelectedItem(), txtKeterangan.getText().trim(), jumlah));
        } catch (IllegalArgumentException ex) {
            Pesan.kesalahan(this, ex);
            return;
        }
        txtKeterangan.setText("");
        txtJumlah.setText("");
        segarkan();
        txtKeterangan.requestFocusInWindow();
    }

    private void segarkan() {
        btnHapus.setEnabled(false);
        if (daftar.isEmpty()) {
            tabel.setPesan("Tidak ada biaya tambahan");
        } else {
            tabel.setData(daftar);
        }
    }

    /** @throws IllegalArgumentException jika ada isian yang belum dimasukkan ke daftar, supaya tidak hilang diam-diam */
    List<BiayaTambahan> ambil() {
        if (!txtKeterangan.getText().isBlank() || !txtJumlah.getText().isBlank()) {
            throw new IllegalArgumentException(
                    "Biaya tambahan yang sedang diisi belum masuk daftar.\nKlik Tambah, atau kosongkan isiannya.");
        }
        return List.copyOf(daftar);
    }
}
