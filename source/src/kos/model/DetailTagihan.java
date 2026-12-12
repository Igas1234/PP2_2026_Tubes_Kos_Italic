package kos.model;

import java.math.BigDecimal;
import java.util.Set;

/** Entitas tabel {@code detail_tagihan}: satu baris rincian sebuah tagihan. */
public class DetailTagihan {

    public static final Set<String> JENIS_VALID =
            Set.of("sewa", "listrik", "air", "laundry", "denda", "lainnya");

    private int idDetail;
    private int idTagihan;
    private String jenis;
    private String keterangan;
    private BigDecimal jumlah = BigDecimal.ZERO;

    public DetailTagihan() {
    }

    public DetailTagihan(String jenis, String keterangan, BigDecimal jumlah) {
        setJenis(jenis);
        setKeterangan(keterangan);
        setJumlah(jumlah);
    }

    public int getIdDetail() {
        return idDetail;
    }

    public void setIdDetail(int idDetail) {
        if (idDetail < 0) {
            throw new IllegalArgumentException("ID detail tidak boleh negatif.");
        }
        this.idDetail = idDetail;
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

    public String getJenis() {
        return jenis;
    }

    public void setJenis(String jenis) {
        if (!JENIS_VALID.contains(jenis)) {
            throw new IllegalArgumentException("Jenis detail tidak dikenal: " + jenis);
        }
        this.jenis = jenis;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        if (keterangan != null && keterangan.length() > 100) {
            throw new IllegalArgumentException("Keterangan maksimal 100 karakter.");
        }
        this.keterangan = keterangan;
    }

    public BigDecimal getJumlah() {
        return jumlah;
    }

    public void setJumlah(BigDecimal jumlah) {
        if (jumlah == null || jumlah.signum() < 0) {
            throw new IllegalArgumentException("Jumlah tidak boleh kosong atau negatif.");
        }
        this.jumlah = jumlah;
    }
}
