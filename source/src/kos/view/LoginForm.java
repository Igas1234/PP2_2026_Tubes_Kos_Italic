package kos.view;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;

import kos.controller.AuthController;
import kos.model.Pengguna;
import kos.util.Tema;
import kos.view.komponen.Tombol;

/**
 * Form login. View ini TIDAK berisi SQL dan TIDAK memanggil DAO; semua
 * pemeriksaan login dilakukan {@link AuthController}. Pemanggilan controller
 * dijalankan di SwingWorker (thread latar) supaya tampilan tidak macet,
 * dan hasilnya ditampilkan kembali di EDT (method done()).
 */
public class LoginForm extends JFrame {

    private static final long serialVersionUID = 1L;

    private final AuthController authController = new AuthController();

    private final JTextField txtUsername = new JTextField(18);
    private final JPasswordField txtPassword = new JPasswordField(18);
    private final JButton btnMasuk = Tombol.utama("Masuk");
    private final JLabel lblStatus = new JLabel(" ");

    public LoginForm() {
        super("Login - Kosan Italic");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setResizable(false);
        bangunTampilan();
        pack();
        setLocationRelativeTo(null);
    }

    private void bangunTampilan() {
        JPanel latar = new JPanel(new BorderLayout());
        latar.setBackground(Tema.LATAR);
        Tema.padding(latar, 24, 24, 24, 24);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Tema.PRIMER);
        Tema.padding(header, 18, 20, 18, 20);
        JLabel judul = new JLabel("Kosan Italic");
        judul.setFont(Tema.FONT_JUDUL);
        judul.setForeground(Tema.PUTIH);
        JLabel sub = new JLabel("Sistem Manajemen Kos");
        sub.setFont(Tema.FONT_BIASA);
        sub.setForeground(Tema.PUTIH);
        header.add(judul, BorderLayout.NORTH);
        header.add(sub, BorderLayout.SOUTH);

        // Form
        JPanel form = Tema.panelKartu(new JPanel(new GridBagLayout()));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 4, 6, 4);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridx = 0; gc.gridy = 0;
        form.add(labelIsian("Username"), gc);
        gc.gridx = 1;
        form.add(txtUsername, gc);

        gc.gridx = 0; gc.gridy = 1;
        form.add(labelIsian("Password"), gc);
        gc.gridx = 1;
        form.add(txtPassword, gc);

        btnMasuk.setPreferredSize(new Dimension(120, 34));
        gc.gridx = 1; gc.gridy = 2; gc.fill = GridBagConstraints.NONE; gc.anchor = GridBagConstraints.EAST;
        form.add(btnMasuk, gc);

        lblStatus.setForeground(Tema.BAHAYA);
        lblStatus.setHorizontalAlignment(SwingConstants.CENTER);
        gc.gridx = 0; gc.gridy = 3; gc.gridwidth = 2; gc.fill = GridBagConstraints.HORIZONTAL;
        form.add(lblStatus, gc);

        JPanel tengah = new JPanel(new BorderLayout(0, 12));
        tengah.setOpaque(false);
        tengah.add(header, BorderLayout.NORTH);
        tengah.add(form, BorderLayout.CENTER);
        latar.add(tengah, BorderLayout.CENTER);
        setContentPane(latar);

        // Event: klik tombol / tekan Enter
        btnMasuk.addActionListener(e -> prosesLogin());
        getRootPane().setDefaultButton(btnMasuk);
    }

    /** Dipanggil di EDT saat tombol Masuk ditekan. */
    private void prosesLogin() {
        final String username = txtUsername.getText();
        final char[] password = txtPassword.getPassword();

        setSedangMemproses(true);

        new SwingWorker<Pengguna, Void>() {
            @Override
            protected Pengguna doInBackground() throws Exception {
                // Thread latar: boleh akses database (lewat controller).
                return authController.login(username, password);
            }

            @Override
            protected void done() {
                // Kembali di EDT: aman mengubah komponen Swing.
                setSedangMemproses(false);
                try {
                    Pengguna pengguna = get();
                    new MainMenu(pengguna).setVisible(true);
                    dispose();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (Exception ex) {
                    txtPassword.setText("");
                    txtPassword.requestFocusInWindow();
                    lblStatus.setText("Login gagal.");
                    Pesan.kesalahan(LoginForm.this, ex);
                }
            }
        }.execute();
    }

    private void setSedangMemproses(boolean proses) {
        btnMasuk.setEnabled(!proses);
        txtUsername.setEnabled(!proses);
        txtPassword.setEnabled(!proses);
        btnMasuk.setText(proses ? "Memeriksa..." : "Masuk");
        if (proses) {
            lblStatus.setText(" ");
        }
        setCursor(proses ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
    }

    /** Label dengan ruang cadangan di kanan, agar huruf terakhir tidak terpotong. */
    private static JLabel labelIsian(String teks) {
        JLabel lbl = new JLabel(teks);
        Tema.padding(lbl, 0, 0, 0, 6);
        return lbl;
    }
}
