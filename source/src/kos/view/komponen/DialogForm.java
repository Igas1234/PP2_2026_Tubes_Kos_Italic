package kos.view.komponen;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import kos.util.Tema;
import kos.view.Pesan;

/**
 * Dialog modal berisi {@link PanelForm} dengan tombol Simpan dan Batal.
 *
 * Alur Simpan: input dibaca di EDT -> controller dipanggil di SwingWorker ->
 * jika berhasil dialog ditutup; jika gagal pesannya tampil dan form TETAP terbuka
 * supaya isian tidak hilang.
 */
public class DialogForm extends JDialog {

    private static final long serialVersionUID = 1L;

    /** Membaca input form (di EDT) dan mengembalikan pekerjaan untuk thread latar. */
    @FunctionalInterface
    public interface PembacaForm {
        /** @return pekerjaan yang memanggil controller, atau null jika pengguna membatalkan */
        Callable<?> baca() throws Exception;
    }

    private final transient PembacaForm pembaca;
    private final JButton btnSimpan;
    private final JButton btnBatal = Tombol.sekunder("Batal");
    private boolean memproses;
    private boolean berhasil;
    private transient Object hasil;

    public DialogForm(Component induk, String judul, PanelForm form, String teksSimpan, PembacaForm pembaca) {
        this(induk, judul, form, Tombol.utama(teksSimpan), pembaca);
    }

    /** @param btnSimpan tombol simpan dengan jenis lain, misalnya {@code Tombol.bahaya("Check-out")} */
    public DialogForm(Component induk, String judul, PanelForm form, JButton btnSimpan, PembacaForm pembaca) {
        super(SwingUtilities.getWindowAncestor(induk), judul, Dialog.ModalityType.APPLICATION_MODAL);
        this.pembaca = pembaca;
        this.btnSimpan = btnSimpan;

        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        aksi.setOpaque(false);
        aksi.add(btnBatal);
        aksi.add(btnSimpan);

        JPanel isi = new JPanel(new BorderLayout(0, 14));
        isi.setBackground(Tema.DASH_KARTU);
        Tema.padding(isi, 18, 22, 16, 22);
        isi.add(form, BorderLayout.CENTER);
        isi.add(aksi, BorderLayout.SOUTH);
        setContentPane(isi);

        btnSimpan.addActionListener(e -> simpan());
        btnBatal.addActionListener(e -> batal());
        // Enter = Simpan. Tidak memakai setDefaultButton karena Nimbus memudarkan warna default button.
        getRootPane().registerKeyboardAction(e -> simpan(), KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0),
                JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        getRootPane().registerKeyboardAction(e -> batal(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                batal();
            }
        });
        pack();
        setResizable(false);
        setLocationRelativeTo(getOwner());
    }

    /**
     * Menampilkan dialog dan menunggu sampai ditutup.
     *
     * @return true hanya jika controller selesai tanpa kesalahan
     */
    public boolean tampilkan() {
        setVisible(true); // modal: baris berikutnya jalan setelah dialog ditutup
        return berhasil;
    }

    /** Nilai yang dikembalikan pekerjaan (misalnya tagihan baru), setelah {@link #tampilkan()} bernilai true. */
    public Object getHasil() {
        return hasil;
    }

    private void simpan() {
        if (memproses) {
            return;
        }
        Callable<?> kerja;
        try {
            kerja = pembaca.baca();
        } catch (Exception ex) {
            Pesan.kesalahan(this, ex);
            return;
        }
        if (kerja == null) {
            return;
        }
        setMemproses(true);
        TugasLatar.jalankan(kerja, h -> {
            hasil = h;
            berhasil = true;
            dispose();
        }, ex -> {
            setMemproses(false);
            Pesan.kesalahan(this, ex);
        });
    }

    /** Selama proses simpan dialog tidak bisa ditutup, supaya hasilnya pasti terlihat. */
    private void batal() {
        if (!memproses) {
            dispose();
        }
    }

    private void setMemproses(boolean proses) {
        memproses = proses;
        btnSimpan.setEnabled(!proses);
        btnBatal.setEnabled(!proses);
        setCursor(Cursor.getPredefinedCursor(proses ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
    }
}
