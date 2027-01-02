package kos.view;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import kos.controller.PenggunaController;
import kos.model.Pengguna;
import kos.util.Tema;
import kos.view.komponen.BarAksiBaris;
import kos.view.komponen.BarPencarian;
import kos.view.komponen.DialogForm;
import kos.view.komponen.DialogKonfirmasi;
import kos.view.komponen.HalamanDaftar;
import kos.view.komponen.Kolom;
import kos.view.komponen.PanelForm;
import kos.view.komponen.TugasLatar;
import kos.view.komponen.Tombol;

/**
 * Halaman Pengguna: akun yang boleh login (menu ini hanya dibuat MainMenu untuk admin).
 *
 * Password dibaca sebagai char[] dari JPasswordField, bukan String. Array password dikosongkan
 * PenggunaController di blok finally; array konfirmasinya dikosongkan di {@link #ambilPassword}.
 */
public class PenggunaPanel extends HalamanDaftar<Pengguna> {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMAT_DIBUAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final transient PenggunaController controller = new PenggunaController();
    /** Admin yang sedang login. */
    private final transient Pengguna pelaku;
    private final JButton btnTambah = Tombol.utama("Tambah Pengguna");
    private final JButton btnUbah = Tombol.sekunder("Ubah");
    private final JButton btnReset = Tombol.sekunder("Reset Password");
    private final Tombol btnAktif = Tombol.bahaya("Nonaktifkan");
    private final BarAksiBaris<Pengguna> barAksi;

    public PenggunaPanel(Pengguna pelaku) {
        super("Pengguna", "Akun yang boleh login ke aplikasi dan role-nya", "Daftar Pengguna", "pengguna",
                new BarPencarian(),
                List.of(
                        Kolom.teks("Username", 130, Pengguna::getUsername),
                        Kolom.teks("Nama Lengkap", 220, Pengguna::getNamaLengkap),
                        Kolom.teks("Role", 90, Pengguna::getRole),
                        Kolom.status("Aktif", 70, p -> p.isAktif() ? "Ya" : "Tidak",
                                p -> p.isAktif() ? Tema.DASH_HIJAU : Tema.DASH_TEKS_REDUP),
                        Kolom.tengah("Dibuat", 130,
                                p -> p.getCreatedAt() == null ? "-" : FORMAT_DIBUAT.format(p.getCreatedAt()))));
        this.pelaku = pelaku;
        tambahAksiHeader(btnTambah);
        tabel.setKunci(Pengguna::getIdPengguna);
        tabel.saatPilihanBerubah(this::aturTombolAktif);
        barAksi = new BarAksiBaris<>(tabel, "mengubah akun, password, atau status aktifnya",
                p -> p.getUsername() + " (" + p.getNamaLengkap() + ")")
                .tambah(btnUbah, this::tampilkanForm)
                .tambah(btnReset, this::tampilkanReset)
                .tambah(btnAktif, p -> akunSendiri(p) ? "Ini akun Anda sendiri, tidak bisa dinonaktifkan" : null,
                        this::ubahAktif);
        pasangBarAksi(barAksi);
        tabel.saatKlikGanda(btnUbah::doClick);
        btnTambah.addActionListener(e -> tampilkanForm(null));
        muatUlang();
    }

    @Override
    protected Callable<List<Pengguna>> siapkanPencarian() {
        return controller::semuaPengguna;
    }

    /** Tombol yang sama untuk dua aksi: Nonaktifkan (merah) atau Aktifkan (hijau). */
    private void aturTombolAktif() {
        Pengguna p = tabel.getTerpilih();
        boolean aktifkan = p != null && !p.isAktif();
        btnAktif.setText(aktifkan ? "Aktifkan" : "Nonaktifkan");
        btnAktif.setJenis(aktifkan ? Tombol.Jenis.SEKUNDER : Tombol.Jenis.BAHAYA);
    }

    private boolean akunSendiri(Pengguna p) {
        return p != null && p.getIdPengguna() == pelaku.getIdPengguna();
    }

    /** @param lama pengguna yang diubah, atau null untuk tambah */
    private void tampilkanForm(Pengguna lama) {
        final boolean baru = lama == null;
        JTextField txtUsername = new JTextField(26);
        JTextField txtNama = new JTextField(26);
        JComboBox<String> cmbRole =
                new JComboBox<>(new String[] {Pengguna.ROLE_PENGELOLA, Pengguna.ROLE_ADMIN});
        JPasswordField txtPassword = new JPasswordField(26);
        JPasswordField txtKonfirmasi = new JPasswordField(26);
        PanelForm form = new PanelForm()
                .tambahBaris("Username", txtUsername)
                .tambahBaris("Nama Lengkap", txtNama)
                .tambahBaris("Role", cmbRole);
        if (baru) {
            tambahBarisPassword(form, "Password", txtPassword, txtKonfirmasi);
        } else {
            txtUsername.setText(lama.getUsername());
            txtNama.setText(lama.getNamaLengkap());
            cmbRole.setSelectedItem(lama.getRole());
            form.tambahCatatan("Password tidak berubah. Untuk menggantinya, pakai Reset Password.");
        }

        DialogForm dialog = new DialogForm(this, baru ? "Tambah Pengguna" : "Ubah Pengguna", form, "Simpan", () -> {
            Pengguna p = new Pengguna();
            p.setUsername(txtUsername.getText());
            p.setNamaLengkap(ambilNama(txtNama));
            p.setRole((String) cmbRole.getSelectedItem());
            if (baru) {
                final char[] password = ambilPassword(txtPassword, txtKonfirmasi);
                return () -> controller.tambah(p, password);
            }
            p.setIdPengguna(lama.getIdPengguna());
            return () -> {
                controller.ubah(p);
                return null;
            };
        });
        boolean berhasil = dialog.tampilkan();
        kosongkan(txtPassword, txtKonfirmasi);
        if (berhasil) {
            muatUlang();
            Pesan.info(this, baru ? "Pengguna berhasil ditambahkan."
                    : "Data pengguna berhasil diubah. Password tidak berubah."
                            + (akunSendiri(lama) ? "\nPerubahan akun Anda berlaku setelah login ulang." : ""));
        }
    }

    private void tampilkanReset(Pengguna target) {
        JPasswordField txtPassword = new JPasswordField(26);
        JPasswordField txtKonfirmasi = new JPasswordField(26);
        JLabel lblUsername = new JLabel();
        lblUsername.putClientProperty("html.disable", Boolean.TRUE);
        lblUsername.setFont(Tema.FONT_BIASA);
        lblUsername.setText(target.getUsername());
        PanelForm form = new PanelForm().tambahBaris("Username", lblUsername);
        tambahBarisPassword(form, "Password Baru", txtPassword, txtKonfirmasi);

        DialogForm dialog = new DialogForm(this, "Reset Password", form, "Reset Password", () -> {
            final char[] password = ambilPassword(txtPassword, txtKonfirmasi);
            boolean yakin = DialogKonfirmasi.tanya(form, "Konfirmasi Reset Password",
                    "Ganti password akun " + target.getUsername() + "?\nPassword lama tidak bisa dipakai lagi.",
                    "Reset Password");
            if (!yakin) {
                Arrays.fill(password, '\0');
                return null;
            }
            return () -> {
                controller.resetPassword(target.getIdPengguna(), password);
                return null;
            };
        });
        boolean berhasil = dialog.tampilkan();
        kosongkan(txtPassword, txtKonfirmasi);
        if (berhasil) {
            muatUlang();
            Pesan.info(this, "Password akun " + target.getUsername() + " berhasil diganti.");
        }
    }

    private void ubahAktif(Pengguna target) {
        final boolean aktifkan = !target.isAktif();
        String aksi = aktifkan ? "Aktifkan" : "Nonaktifkan";
        String judul = "Konfirmasi " + aksi + " Pengguna";
        String pesan = aksi + " akun " + target.getUsername() + " (" + target.getNamaLengkap() + ")?\n"
                + (aktifkan ? "Akun ini bisa login lagi dengan password lamanya."
                        : "Akun ini tidak bisa login, tetapi riwayat transaksinya tetap tersimpan.");
        boolean yakin = aktifkan ? DialogKonfirmasi.tanya(this, judul, pesan, aksi)
                : DialogKonfirmasi.tanyaBahaya(this, judul, pesan, aksi);
        if (!yakin) {
            return;
        }
        btnAktif.setEnabled(false);
        TugasLatar.jalankan(() -> {
            controller.setAktif(target.getIdPengguna(), aktifkan, pelaku);
            return null;
        }, h -> {
            barAksi.perbarui();
            muatUlang();
            Pesan.info(this, "Akun " + target.getUsername() + (aktifkan ? " diaktifkan." : " dinonaktifkan."));
        }, ex -> {
            barAksi.perbarui();
            Pesan.kesalahan(this, ex);
        });
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------

    private static void tambahBarisPassword(PanelForm form, String label, JPasswordField password,
            JPasswordField konfirmasi) {
        form.tambahBaris(label, password)
                .tambahCatatan("Minimal 6 karakter.")
                .tambahBaris("Konfirmasi Password", konfirmasi);
    }

    /**
     * Dipanggil paling akhir saat membaca form, supaya array tidak tertinggal di memori
     * jika isian lain salah.
     *
     * @return password yang wajib diteruskan ke controller (controller yang mengosongkannya)
     */
    private static char[] ambilPassword(JPasswordField input, JPasswordField inputKonfirmasi) {
        char[] password = input.getPassword();
        char[] konfirmasi = inputKonfirmasi.getPassword();
        try {
            if (!Arrays.equals(password, konfirmasi)) {
                Arrays.fill(password, '\0');
                throw new IllegalArgumentException("Password dan konfirmasi password tidak sama.");
            }
            return password;
        } finally {
            Arrays.fill(konfirmasi, '\0');
        }
    }

    private static void kosongkan(JPasswordField... input) {
        for (JPasswordField f : input) {
            f.setText("");
        }
    }

    /** Panjang nama belum dicek backend; tanpa ini yang muncul adalah pesan SQL "Data too long". */
    private static String ambilNama(JTextField input) {
        String nama = input.getText().trim();
        if (nama.length() > 100) {
            throw new IllegalArgumentException("Nama lengkap maksimal 100 karakter.");
        }
        return nama;
    }
}
