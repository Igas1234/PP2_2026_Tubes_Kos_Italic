package kos.model;
 
import java.math.BigDecimal;
import java.time.LocalDate;
 
/**
 * Entitas tabel {@code tagihan} (HEADER transaksi). Rinciannya ada di
 * {@link DetailTagihan}. Aturan: total = jumlah semua detail, status
 * ditentukan dari total pembayaran (lihat {@link #tentukanStatus(BigDecimal)}).
 */
public class Tagihan {
 
    public static final String STATUS_BELUM_LUNAS = "belum_lunas";
    public static final String STATUS_CICIL = "cicil";
    public static final String STATUS_LUNAS = "lunas";
 
    private int idTagihan;
    private String noTagihan;
    private int idSewa;
    private LocalDate periode;
    private LocalDate tanggalTerbit;
    private LocalDate jatuhTempo;
    private BigDecimal total = BigDecimal.ZERO;
    private String status = STATUS_BELUM_LUNAS;
 
    // Field tampilan (diisi dari JOIN, tidak disimpan ke tabel tagihan).
    private String namaPenghuni;
    private String nomorKamar;
    private BigDecimal totalDibayar = BigDecimal.ZERO;
 
    public Tagihan() {
    }
 
    /**
     * Menentukan status tagihan dari total yang sudah dibayar.
     * Dipakai controller Pembayaran nanti (tanpa SQL di sini).
     */
    public String tentukanStatus(BigDecimal totalDibayar) {
        if (totalDibayar == null || totalDibayar.signum() <= 0) {
            return STATUS_BELUM_LUNAS;
        }
        return totalDibayar.compareTo(total) >= 0 ? STATUS_LUNAS : STATUS_CICIL;
    }
 
    public int getIdTagihan() {
        return idTagihan;
    }
 
    public void setIdTagihan(int idTagihan) {
        if (idTagihan < 0) {
            throw new IllegalArgumentException("ID tagihan tidak boleh negatif.");
        }
        this.idTagihan = idTagihan;
    }
 
    public String getNoTagihan() {
        return noTagihan;
    }
 
    /** Format: TGH-YYYYMM-0001. */
    public void setNoTagihan(String noTagihan) {
        if (noTagihan == null || !noTagihan.matches("TGH-\\d{6}-\\d{4}")) {
            throw new IllegalArgumentException("Format nomor tagihan harus TGH-YYYYMM-0001.");
        }
        this.noTagihan = noTagihan;
    }
 
    public int getIdSewa() {
        return idSewa;
    }
 
    public void setIdSewa(int idSewa) {
        if (idSewa <= 0) {
            throw new IllegalArgumentException("Sewa wajib dipilih.");
        }
        this.idSewa = idSewa;
    }
 
    public LocalDate getPeriode() {
        return periode;
    }
 
    /** Periode selalu tanggal 1 (sesuai CHECK di database). */
    public void setPeriode(LocalDate periode) {
        if (periode == null || periode.getDayOfMonth() != 1) {
            throw new IllegalArgumentException("Periode harus tanggal 1 pada bulan tagihan.");
        }
        this.periode = periode;
    }
 
    public LocalDate getTanggalTerbit() {
        return tanggalTerbit;
    }
 
    public void setTanggalTerbit(LocalDate tanggalTerbit) {
        if (tanggalTerbit == null) {
            throw new IllegalArgumentException("Tanggal terbit wajib diisi.");
        }
        this.tanggalTerbit = tanggalTerbit;
    }
 
    public LocalDate getJatuhTempo() {
        return jatuhTempo;
    }
 
    public void setJatuhTempo(LocalDate jatuhTempo) {
        if (jatuhTempo == null) {
            throw new IllegalArgumentException("Jatuh tempo wajib diisi.");
        }
        if (tanggalTerbit != null && jatuhTempo.isBefore(tanggalTerbit)) {
            throw new IllegalArgumentException("Jatuh tempo tidak boleh sebelum tanggal terbit.");
        }
        this.jatuhTempo = jatuhTempo;
    }
 
    public BigDecimal getTotal() {
        return total;
    }
 
    public void setTotal(BigDecimal total) {
        if (total == null || total.signum() < 0) {
            throw new IllegalArgumentException("Total tagihan tidak boleh kosong atau negatif.");
        }
        this.total = total;
    }
 
    public String getStatus() {
        return status;
    }
 
    public void setStatus(String status) {
        if (!STATUS_BELUM_LUNAS.equals(status) && !STATUS_CICIL.equals(status)
                && !STATUS_LUNAS.equals(status)) {
            throw new IllegalArgumentException("Status tagihan harus belum_lunas, cicil, atau lunas.");
        }
        this.status = status;
    }
 
    public String getNamaPenghuni() {
        return namaPenghuni;
    }
 
    public void setNamaPenghuni(String namaPenghuni) {
        this.namaPenghuni = namaPenghuni;
    }
 
    public String getNomorKamar() {
        return nomorKamar;
    }
 
    public void setNomorKamar(String nomorKamar) {
        this.nomorKamar = nomorKamar;
    }
 
    public BigDecimal getTotalDibayar() {
        return totalDibayar;
    }
 
    public void setTotalDibayar(BigDecimal totalDibayar) {
        this.totalDibayar = (totalDibayar == null) ? BigDecimal.ZERO : totalDibayar;
    }
 
    /** Sisa yang belum dibayar = total - total dibayar. */
    public BigDecimal getSisa() {
        return total.subtract(totalDibayar);
    }
 
    /** Dipakai combo tagihan di halaman Pembayaran. */
    @Override
    public String toString() {
        String nama = (namaPenghuni == null) ? "" : " - " + namaPenghuni;
        String kamar = (nomorKamar == null) ? "" : " (" + nomorKamar + ")";
        return noTagihan + nama + kamar;
    }
}
 