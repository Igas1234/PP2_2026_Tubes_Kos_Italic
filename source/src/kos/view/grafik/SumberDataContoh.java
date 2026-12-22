package kos.view.grafik;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import kos.model.Aktivitas;

// SEMENTARA: hapus file ini setelah DashboardController (Danny) selesai
// dan Dashboard sudah memakai SumberDataController.

/**
 * SEMENTARA - angka contoh untuk Dashboard selama DashboardController belum ada.
 *
 * Angka di sini dihitung manual dari database/data_uji.sql (kondisi
 * 5 Desember 2026), jadi seharusnya SAMA dengan hasil DashboardController
 * nanti saat memakai data uji. Bisa dipakai Danny sebagai patokan uji.
 * Tidak ada akses database sama sekali.
 */
public class SumberDataContoh implements SumberDataDashboard {

    /** Pendapatan (pembayaran diterima) per bulan di data uji. */
    private static final Map<YearMonth, BigDecimal> PENDAPATAN = Map.of(
            YearMonth.of(2026, 10), new BigDecimal("10975000"),
            YearMonth.of(2026, 11), new BigDecimal("8435000"),
            YearMonth.of(2026, 12), new BigDecimal("3493000"));

    @Override
    public Map<String, Integer> jumlahKamarPerStatus() {
        Map<String, Integer> hasil = new LinkedHashMap<>();
        hasil.put("kosong", 4);
        hasil.put("terisi", 7);
        hasil.put("perbaikan", 1);
        return hasil;
    }

    @Override
    public int jumlahPenghuniAktif() {
        return 7;
    }

    @Override
    public int jumlahTagihanBelumLunas() {
        return 8; // Nov: 2 cicil + 1 belum; Des: 1 cicil + 4 belum
    }

    @Override
    public BigDecimal totalTunggakan() {
        return new BigDecimal("8871000"); // Nov 2.715.000 + Des 6.156.000
    }

    @Override
    public BigDecimal pendapatanBulanIni() {
        return PENDAPATAN.getOrDefault(YearMonth.now(), new BigDecimal("3493000"));
    }

    @Override
    public int jumlahKeluhanTerbuka() {
        return 2;
    }

    @Override
    public Map<YearMonth, BigDecimal> pendapatanPerBulan(int jumlahBulan) {
        Map<YearMonth, BigDecimal> hasil = new LinkedHashMap<>();
        YearMonth sekarang = YearMonth.now();
        for (int i = jumlahBulan - 1; i >= 0; i--) {
            YearMonth bulan = sekarang.minusMonths(i);
            hasil.put(bulan, PENDAPATAN.getOrDefault(bulan, BigDecimal.ZERO));
        }
        return hasil;
    }

    @Override
    public Map<String, Integer> jumlahKeluhanPerStatus() {
        Map<String, Integer> hasil = new LinkedHashMap<>();
        hasil.put("baru", 1);
        hasil.put("diproses", 1);
        hasil.put("selesai", 2);
        return hasil;
    }

    @Override
    public Map<String, Integer> jumlahTagihanPerStatus(YearMonth periode) {
        // Data uji Desember 2026 (dipakai untuk periode apa pun).
        Map<String, Integer> hasil = new LinkedHashMap<>();
        hasil.put("lunas", 2);
        hasil.put("cicil", 1);
        hasil.put("belum_lunas", 4);
        return hasil;
    }

    @Override
    public double persenTagihanLunas(YearMonth periode) {
        return 100.0 * 2 / 7;
    }

    @Override
    public List<Aktivitas> aktivitasTerbaru(int batas) {
        List<Aktivitas> semua = List.of(
                new Aktivitas(LocalDate.of(2026, 12, 4), Aktivitas.JENIS_PEMBAYARAN, "Cicilan ke-1",
                        new BigDecimal("600000"), "Budi Santoso", "201"),
                new Aktivitas(LocalDate.of(2026, 12, 4), Aktivitas.JENIS_KELUHAN,
                        "Lampu kamar berkedip-kedip saat malam hari.", null, "Siti Rahmawati", "102"),
                new Aktivitas(LocalDate.of(2026, 12, 3), Aktivitas.JENIS_PEMBAYARAN, "Lunas",
                        new BigDecimal("888000"), "Andi Pratama", "101"),
                new Aktivitas(LocalDate.of(2026, 12, 2), Aktivitas.JENIS_PEMBAYARAN, "Lunas",
                        new BigDecimal("2005000"), "Nur Aisyah", "301"),
                new Aktivitas(LocalDate.of(2026, 11, 28), Aktivitas.JENIS_PEMBAYARAN,
                        "Lunas sebelum check-out, termasuk denda", new BigDecimal("1335000"),
                        "Putri Ayu Wulandari", "204"),
                new Aktivitas(LocalDate.of(2026, 11, 25), Aktivitas.JENIS_KELUHAN,
                        "Plafon bocor saat hujan dan dinding dekat jendela lembap.", null,
                        "Putri Ayu Wulandari", "204"),
                new Aktivitas(LocalDate.of(2026, 11, 20), Aktivitas.JENIS_PEMBAYARAN, "Cicilan ke-1",
                        new BigDecimal("500000"), "Siti Rahmawati", "102"),
                new Aktivitas(LocalDate.of(2026, 11, 10), Aktivitas.JENIS_PEMBAYARAN,
                        "Pelunasan (cicilan ke-2)", new BigDecimal("605000"), "Rizky Maulana", "203"));
        return semua.subList(0, Math.min(batas, semua.size()));
    }

    @Override
    public boolean isDataContoh() {
        return true;
    }
}
