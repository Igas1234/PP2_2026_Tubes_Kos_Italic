package kos.view.komponen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import kos.util.Tema;

/** Pratinjau cetak: halaman digambar dari Printable yang sama dengan yang dikirim ke printer. */
public class DialogPratinjau extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final double SKALA = 1.4;

    public DialogPratinjau(Component induk, String judul, TabelCetak tabel, Runnable cetak) throws PrinterException {
        super(SwingUtilities.getWindowAncestor(induk), "Pratinjau - " + judul, Dialog.ModalityType.APPLICATION_MODAL);

        JPanel daftar = new JPanel();
        daftar.setLayout(new BoxLayout(daftar, BoxLayout.Y_AXIS));
        daftar.setBackground(Tema.DASH_TRACK);
        Tema.padding(daftar, 16, 24, 16, 24);
        List<BufferedImage> halaman = gambarHalaman(tabel);
        for (BufferedImage gambar : halaman) {
            JLabel lembar = new JLabel(new ImageIcon(gambar));
            lembar.setBorder(BorderFactory.createLineBorder(Tema.DASH_GARIS_KARTU));
            lembar.setAlignmentX(Component.CENTER_ALIGNMENT);
            daftar.add(lembar);
            daftar.add(Box.createVerticalStrut(16));
        }
        JScrollPane gulir = new JScrollPane(daftar);
        gulir.setBorder(BorderFactory.createEmptyBorder());
        gulir.getVerticalScrollBar().setUnitIncrement(24);

        JLabel jumlah = new JLabel(halaman.size() + " halaman");
        jumlah.setForeground(Tema.DASH_TEKS_REDUP);
        Tema.padding(jumlah, 0, 0, 0, 8); // ruang cadangan agar huruf akhir tidak terpotong
        JButton btnCetak = Tombol.utama("Cetak");
        btnCetak.addActionListener(e -> cetak.run());
        JButton btnTutup = Tombol.sekunder("Tutup");
        btnTutup.addActionListener(e -> dispose());
        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        aksi.setOpaque(false);
        aksi.add(btnTutup);
        aksi.add(btnCetak);
        JPanel bawah = new JPanel(new BorderLayout());
        bawah.setBackground(Tema.DASH_KARTU);
        Tema.padding(bawah, 10, 18, 10, 18);
        bawah.add(jumlah, BorderLayout.WEST);
        bawah.add(aksi, BorderLayout.EAST);

        getContentPane().add(gulir, BorderLayout.CENTER);
        getContentPane().add(bawah, BorderLayout.SOUTH);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        Dimension layar = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(getWidth() + 24, layar.width - 40), Math.min(getHeight(), layar.height - 80));
        setLocationRelativeTo(getOwner());
    }

    /** Meminta Printable menggambar halaman 0, 1, 2, ... sampai NO_SUCH_PAGE, persis seperti printer. */
    static List<BufferedImage> gambarHalaman(TabelCetak tabel) throws PrinterException {
        PageFormat format = TabelCetak.halamanA4();
        Printable printable = tabel.printablePratinjau();
        List<BufferedImage> hasil = new ArrayList<>();
        while (true) {
            BufferedImage gambar = new BufferedImage((int) Math.round(format.getWidth() * SKALA),
                    (int) Math.round(format.getHeight() * SKALA), BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = gambar.createGraphics();
            try {
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, gambar.getWidth(), gambar.getHeight());
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                g2.scale(SKALA, SKALA);
                if (printable.print(g2, format, hasil.size()) == Printable.NO_SUCH_PAGE) {
                    return hasil;
                }
            } finally {
                g2.dispose();
            }
            hasil.add(gambar);
        }
    }
}
