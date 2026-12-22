package kos.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Format angka gaya Indonesia untuk tampilan: titik pemisah ribuan,
 * koma desimal. Contoh: Rp1.500.000, 58,3%.
 *
 * DecimalFormat tidak thread-safe, jadi setiap pemanggilan membuat
 * objek baru (murah, dan aman dipakai dari thread mana pun).
 */
public final class FormatAngka {

    public static final Locale INDONESIA = Locale.forLanguageTag("id-ID");

    private FormatAngka() {
    }

    private static DecimalFormat pola(String pola) {
        return new DecimalFormat(pola, DecimalFormatSymbols.getInstance(INDONESIA));
    }

    /** 1500000 -> "Rp1.500.000" (dibulatkan ke rupiah terdekat). */
    public static String rupiah(BigDecimal nilai) {
        if (nilai == null) {
            return "Rp0";
        }
        BigDecimal bulat = nilai.setScale(0, RoundingMode.HALF_UP);
        String angka = pola("#,##0").format(bulat.abs());
        return (bulat.signum() < 0 ? "-Rp" : "Rp") + angka;
    }

    public static String rupiah(double nilai) {
        return rupiah(BigDecimal.valueOf(nilai));
    }

    /** Versi pendek untuk sumbu grafik: "Rp8,4 jt", "Rp500 rb", "Rp1,2 M". */
    public static String rupiahSingkat(double nilai) {
        double a = Math.abs(nilai);
        String tanda = nilai < 0 ? "-" : "";
        if (a >= 1_000_000_000d) {
            return tanda + "Rp" + pola("#,##0.#").format(a / 1_000_000_000d) + " M";
        }
        if (a >= 1_000_000d) {
            return tanda + "Rp" + pola("#,##0.#").format(a / 1_000_000d) + " jt";
        }
        if (a >= 1_000d) {
            return tanda + "Rp" + pola("#,##0").format(a / 1_000d) + " rb";
        }
        return tanda + "Rp" + pola("#,##0").format(a);
    }

    /** 58.333 -> "58,3%" (satu desimal). */
    public static String persen(double nilai) {
        return pola("0.0").format(nilai) + "%";
    }

    /** 1234 -> "1.234"; 2.5 -> "2,5". */
    public static String angka(double nilai) {
        return pola("#,##0.#").format(nilai);
    }
}
