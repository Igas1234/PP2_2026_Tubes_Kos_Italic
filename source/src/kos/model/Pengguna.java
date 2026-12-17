package kos.model;

import java.time.LocalDateTime;

/**
 * Entitas tabel {@code pengguna}: akun yang bisa login (admin / pengelola).
 * Semua field private dan hanya bisa diubah lewat setter yang memvalidasi
 * nilainya (enkapsulasi).
 */
public class Pengguna {

    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_PENGELOLA = "pengelola";

    private int idPengguna;
    private String username;
    private String passwordHash;
    private String namaLengkap;
    private String role;
    private boolean aktif = true;
    private LocalDateTime createdAt;

    public Pengguna() {
    }

    public int getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(int idPengguna) {
        if (idPengguna < 0) {
            throw new IllegalArgumentException("ID pengguna tidak boleh negatif.");
        }
        this.idPengguna = idPengguna;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username wajib diisi.");
        }
        if (username.trim().length() > 50) {
            throw new IllegalArgumentException("Username maksimal 50 karakter.");
        }
        this.username = username.trim();
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    /** Diisi hash SHA-256 (64 karakter hex), BUKAN password asli. */
    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || !passwordHash.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Password hash harus SHA-256 hex (64 karakter).");
        }
        this.passwordHash = passwordHash;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        if (namaLengkap == null || namaLengkap.isBlank()) {
            throw new IllegalArgumentException("Nama lengkap wajib diisi.");
        }
        this.namaLengkap = namaLengkap.trim();
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        if (!ROLE_ADMIN.equals(role) && !ROLE_PENGELOLA.equals(role)) {
            throw new IllegalArgumentException("Role harus 'admin' atau 'pengelola'.");
        }
        this.role = role;
    }

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role);
    }

    public boolean isAktif() {
        return aktif;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return namaLengkap + " (" + role + ")";
    }
}
