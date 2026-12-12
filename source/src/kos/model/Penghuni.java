package kos.model;

import java.time.LocalDate;

/** Entitas tabel {@code penghuni}: data orang yang (pernah) tinggal di kos. */
public class Penghuni {

    private int idPenghuni;
    private String nik;
    private String nama;
    private String noHp;
    private String email;
    private String alamatAsal;
    private LocalDate tanggalDaftar;

    public Penghuni() {
    }

    public int getIdPenghuni() {
        return idPenghuni;
    }

    public void setIdPenghuni(int idPenghuni) {
        if (idPenghuni < 0) {
            throw new IllegalArgumentException("ID penghuni tidak boleh negatif.");
        }
        this.idPenghuni = idPenghuni;
    }

    public String getNik() {
        return nik;
    }

    public void setNik(String nik) {
        if (nik == null || !nik.trim().matches("\\d{16}")) {
            throw new IllegalArgumentException("NIK harus 16 digit angka.");
        }
        this.nik = nik.trim();
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        if (nama == null || nama.isBlank()) {
            throw new IllegalArgumentException("Nama penghuni wajib diisi.");
        }
        this.nama = nama.trim();
    }

    public String getNoHp() {
        return noHp;
    }

    public void setNoHp(String noHp) {
        if (noHp == null || !noHp.trim().matches("[0-9+]{8,15}")) {
            throw new IllegalArgumentException("No HP harus 8-15 digit.");
        }
        this.noHp = noHp.trim();
    }

    public String getEmail() {
        return email;
    }

    /** Email boleh kosong (NULL); jika diisi, formatnya dicek sederhana. */
    public void setEmail(String email) {
        if (email == null || email.isBlank()) {
            this.email = null;
            return;
        }
        if (!email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Format email tidak valid.");
        }
        this.email = email.trim();
    }

    public String getAlamatAsal() {
        return alamatAsal;
    }

    public void setAlamatAsal(String alamatAsal) {
        this.alamatAsal = alamatAsal;
    }

    public LocalDate getTanggalDaftar() {
        return tanggalDaftar;
    }

    public void setTanggalDaftar(LocalDate tanggalDaftar) {
        if (tanggalDaftar == null) {
            throw new IllegalArgumentException("Tanggal daftar wajib diisi.");
        }
        this.tanggalDaftar = tanggalDaftar;
    }

    @Override
    public String toString() {
        return nama;
    }
}
