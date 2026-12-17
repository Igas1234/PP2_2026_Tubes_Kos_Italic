package kos.util;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;

/**
 * Membuka koneksi JDBC ke MySQL berdasarkan file {@code config/db.properties}.
 *
 * File dicari di beberapa lokasi supaya aplikasi bisa dijalankan dari
 * folder repo, dari {@code source/} (VS Code), maupun dari {@code dist/} (jar):
 * <ol>
 *   <li>path di system property {@code -Dkos.config=...} (jika ada)</li>
 *   <li>{@code <folder kerja>/config/db.properties}</li>
 *   <li>{@code <folder induk folder kerja>/config/db.properties}</li>
 *   <li>{@code <folder jar/bin>/config} dan {@code <induknya>/config}</li>
 * </ol>
 *
 * Setiap pemanggilan {@link #getConnection()} membuka koneksi BARU; pemanggil
 * wajib menutupnya dengan try-with-resources.
 */
public final class Koneksi {

    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String NAMA_FILE = "db.properties";

    private static Properties konfigurasi;
    private static Path lokasiKonfigurasi;

    private Koneksi() {
    }

    public static Connection getConnection() throws SQLException {
        Properties p = muatKonfigurasi();
        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver MySQL (mysql-connector-j) tidak ditemukan di classpath.\n"
                    + "Pastikan file .jar driver ada di source/lib/ (atau dist/lib/ untuk versi jar).", e);
        }
        String url = p.getProperty("db.url");
        try {
            return DriverManager.getConnection(url, p.getProperty("db.user", "root"),
                    p.getProperty("db.password", ""));
        } catch (SQLException e) {
            throw new SQLException("Gagal terhubung ke database.\n"
                    + "Pastikan Laragon (MySQL) sudah dinyalakan dan database kos_db sudah di-import.\n"
                    + "URL: " + url + "\nDetail: " + e.getMessage(), e.getSQLState(), e.getErrorCode(), e);
        }
    }

    /** Lokasi file konfigurasi yang dipakai (untuk ditampilkan/debug). */
    public static synchronized Path getLokasiKonfigurasi() throws SQLException {
        muatKonfigurasi();
        return lokasiKonfigurasi;
    }

    private static synchronized Properties muatKonfigurasi() throws SQLException {
        if (konfigurasi != null) {
            return konfigurasi;
        }
        Set<Path> kandidat = daftarKandidat();
        for (Path path : kandidat) {
            if (Files.isRegularFile(path)) {
                Properties p = new Properties();
                try (InputStream in = Files.newInputStream(path)) {
                    p.load(in);
                } catch (IOException e) {
                    throw new SQLException("File konfigurasi tidak bisa dibaca: " + path, e);
                }
                if (p.getProperty("db.url") == null || p.getProperty("db.url").isBlank()) {
                    throw new SQLException("Properti 'db.url' belum diisi di " + path);
                }
                konfigurasi = p;
                lokasiKonfigurasi = path;
                return p;
            }
        }
        StringBuilder pesan = new StringBuilder();
        pesan.append("File konfigurasi database tidak ditemukan.\n")
             .append("Salin config/db.properties.example menjadi config/db.properties, ")
             .append("lalu sesuaikan url/user/password.\n\nLokasi yang sudah dicari:\n");
        for (Path path : kandidat) {
            pesan.append("- ").append(path).append('\n');
        }
        throw new SQLException(pesan.toString());
    }

    private static Set<Path> daftarKandidat() {
        Set<Path> hasil = new LinkedHashSet<>();
        String override = System.getProperty("kos.config");
        if (override != null && !override.isBlank()) {
            hasil.add(Paths.get(override).toAbsolutePath().normalize());
        }
        tambahFolderDanInduk(hasil, Paths.get("").toAbsolutePath());
        Path lokasiKode = lokasiKode();
        if (lokasiKode != null) {
            tambahFolderDanInduk(hasil, lokasiKode);
        }
        return hasil;
    }

    private static void tambahFolderDanInduk(Set<Path> hasil, Path folder) {
        hasil.add(folder.resolve("config").resolve(NAMA_FILE).normalize());
        Path induk = folder.getParent();
        if (induk != null) {
            hasil.add(induk.resolve("config").resolve(NAMA_FILE).normalize());
        }
    }

    /** Folder tempat file .jar berada (atau folder bin/ saat dijalankan dari VS Code). */
    private static Path lokasiKode() {
        try {
            Path p = Paths.get(Koneksi.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return Files.isRegularFile(p) ? p.getParent() : p;
        } catch (URISyntaxException | SecurityException | NullPointerException e) {
            return null;
        }
    }
}
