package kos.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Hash password dengan SHA-256 dan hasil hex huruf kecil (64 karakter).
 * Hasilnya sama dengan fungsi MySQL {@code SHA2('teks', 256)}, sehingga
 * password di data uji (dibuat dengan SHA2) bisa dicocokkan dari Java.
 */
public final class HashUtil {

    private HashUtil() {
    }

    public static String sha256(String teks) {
        if (teks == null) {
            throw new IllegalArgumentException("Teks yang di-hash tidak boleh null.");
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(teks.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 wajib tersedia di setiap JVM, jadi ini praktis tidak mungkin terjadi.
            throw new IllegalStateException("Algoritma SHA-256 tidak tersedia.", e);
        }
    }
}
