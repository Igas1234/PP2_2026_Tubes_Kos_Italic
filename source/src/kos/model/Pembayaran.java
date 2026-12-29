package kos.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Entitas tabel {@code pembayaran}: satu transaksi uang masuk untuk sebuah tagihan. */
public class Pembayaran {

    public static final String METODE_TUNAI = "tunai";
    public static final String METODE_TRANSFER = "transfer";

    private int idPembayaran;
    private String noPembayaran;
    private int idTagihan;
    private int idPengguna;
    private LocalDate tanggalBayar;
    private BigDecimal jumlahBayar = BigDecimal.ZERO;
    private String metode = METODE_TUNAI;
    private String keterangan;

    // Field tampilan (diisi dari JOIN, tidak disimpan ke tabel pembayaran).
    private String noTagihan;
    private String namaPetugas;

    public Pembayaran() {
    }

    public int getIdPembayaran() {
        return idPembayaran;
    }

    public void setIdPembayaran(int idPembayaran) {
        if (idPembayaran < 0) {
            throw new IllegalArgumentException("ID pembayaran tidak boleh negatif.");
        }
        this.idPembayaran = idPembayaran;
    }

    public String getNoPembayaran() {
        return noPembayaran;
    }

    /** Format: BYR-YYYYMMDD-0001. */
    public void setNoPembayaran(String noPembayaran) {
        if (noPembayaran == null || !noPembayaran.matches("BYR-\\d{8}-\\d{4}")) {
            throw new IllegalArgumentException("Format nomor pembayaran harus BYR-YYYYMMDD-0001.");
        }
        this.noPembayaran = noPembayaran;
    }

    public int getIdTagihan() {
        return idTagihan;
    }

    public void setIdTagihan(int idTagihan) {
        if (idTagihan <= 0) {
            throw new IllegalArgumentException("Tagihan wajib dipilih.");
        }
        this.idTagihan = idTagihan;
    }

    public int getIdPengguna() {
        return idPengguna;
    }

    public void setIdPengguna(int idPengguna) {
        if (idPengguna <= 0) {
            throw new IllegalArgumentException("Petugas penerima wajib diisi.");
        }
        this.idPengguna = idPengguna;
    }

    public LocalDate getTanggalBayar() {
        return tanggalBayar;
    }

    public void setTanggalBayar(LocalDate tanggalBayar) {
        if (tanggalBayar == null) {
            throw new IllegalArgumentException("Tanggal bayar wajib diisi.");
        }
        this.tanggalBayar = tanggalBayar;
    }

    public BigDecimal getJumlahBayar() {
        return jumlahBayar;
    }

    public void setJumlahBayar(BigDecimal jumlahBayar) {
        if (jumlahBayar == null || jumlahBayar.signum() <= 0) {
            throw new IllegalArgumentException("Jumlah bayar harus lebih dari 0.");
        }
        this.jumlahBayar = jumlahBayar;
    }

    public String getMetode() {
        return metode;
    }

    public void setMetode(String metode) {
        if (!METODE_TUNAI.equals(metode) && !METODE_TRANSFER.equals(metode)) {
            throw new IllegalArgumentException("Metode harus 'tunai' atau 'transfer'.");
        }
        this.metode = metode;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        if (keterangan != null && keterangan.length() > 255) {
            throw new IllegalArgumentException("Keterangan maksimal 255 karakter.");
        }
        this.keterangan = keterangan;
    }

    public String getNoTagihan() {
        return noTagihan;
    }

    public void setNoTagihan(String noTagihan) {
        this.noTagihan = noTagihan;
    }

    public String getNamaPetugas() {
        return namaPetugas;
    }

    public void setNamaPetugas(String namaPetugas) {
        this.namaPetugas = namaPetugas;
    }
}