package kos.model;

import java.math.BigDecimal;

/** Entitas tabel {@code tipe_kamar}: master tipe kamar, harga, dan fasilitas. */
public class TipeKamar {

    private int idTipe;
    private String namaTipe;
    private BigDecimal hargaBulanan = BigDecimal.ZERO;
    private String fasilitas;

    public TipeKamar() {
    }

    public TipeKamar(int idTipe, String namaTipe, BigDecimal hargaBulanan) {
        setIdTipe(idTipe);
        setNamaTipe(namaTipe);
        setHargaBulanan(hargaBulanan);
    }

    public int getIdTipe() {
        return idTipe;
    }

    public void setIdTipe(int idTipe) {
        if (idTipe < 0) {
            throw new IllegalArgumentException("ID tipe tidak boleh negatif.");
        }
        this.idTipe = idTipe;
    }

    public String getNamaTipe() {
        return namaTipe;
    }

    public void setNamaTipe(String namaTipe) {
        if (namaTipe == null || namaTipe.isBlank()) {
            throw new IllegalArgumentException("Nama tipe wajib diisi.");
        }
        if (namaTipe.trim().length() > 50) {
            throw new IllegalArgumentException("Nama tipe maksimal 50 karakter.");
        }
        this.namaTipe = namaTipe.trim();
    }

    public BigDecimal getHargaBulanan() {
        return hargaBulanan;
    }

    public void setHargaBulanan(BigDecimal hargaBulanan) {
        if (hargaBulanan == null || hargaBulanan.signum() < 0) {
            throw new IllegalArgumentException("Harga bulanan tidak boleh kosong atau negatif.");
        }
        this.hargaBulanan = hargaBulanan;
    }

    public String getFasilitas() {
        return fasilitas;
    }

    public void setFasilitas(String fasilitas) {
        this.fasilitas = fasilitas;
    }

    @Override
    public String toString() {
        return namaTipe;
    }
}
