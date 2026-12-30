package kos.report;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Satu baris laporan tunggakan: tagihan yang belum lunas pada satu periode. Hanya untuk dibaca. */
public class BarisTunggakan {

    private final String noTagihan;
    private final String namaPenghuni;
    private final String nomorKamar;
    private final LocalDate jatuhTempo;
    private final BigDecimal total;
    private final BigDecimal dibayar;
    private final BigDecimal sisa;
    private final String status;

    public BarisTunggakan(String noTagihan, String namaPenghuni, String nomorKamar, LocalDate jatuhTempo,
                          BigDecimal total, BigDecimal dibayar, BigDecimal sisa, String status) {
        this.noTagihan = noTagihan;
        this.namaPenghuni = namaPenghuni;
        this.nomorKamar = nomorKamar;
        this.jatuhTempo = jatuhTempo;
        this.total = total;
        this.dibayar = dibayar;
        this.sisa = sisa;
        this.status = status;
    }

    public String getNoTagihan() {
        return noTagihan;
    }

    public String getNamaPenghuni() {
        return namaPenghuni;
    }

    public String getNomorKamar() {
        return nomorKamar;
    }

    public LocalDate getJatuhTempo() {
        return jatuhTempo;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public BigDecimal getDibayar() {
        return dibayar;
    }

    public BigDecimal getSisa() {
        return sisa;
    }

    public String getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return noTagihan + " - " + namaPenghuni + " (" + nomorKamar + ") sisa " + sisa;
    }
}