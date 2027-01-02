package kos.view.komponen;

import java.awt.Color;
import java.util.function.Function;

import javax.swing.SwingConstants;

/**
 * Definisi satu kolom {@link TabelData}.
 *
 * @param judul     judul kolom
 * @param lebar     lebar relatif
 * @param perataan  SwingConstants.LEFT / CENTER / RIGHT
 * @param nilai     cara mengambil teks dari objek baris
 * @param warna     warna teks per baris, atau null untuk warna biasa
 */
public record Kolom<T>(String judul, int lebar, int perataan, Function<T, Object> nilai, Function<T, Color> warna) {

    public static <T> Kolom<T> teks(String judul, int lebar, Function<T, Object> nilai) {
        return new Kolom<>(judul, lebar, SwingConstants.LEFT, nilai, null);
    }

    public static <T> Kolom<T> tengah(String judul, int lebar, Function<T, Object> nilai) {
        return new Kolom<>(judul, lebar, SwingConstants.CENTER, nilai, null);
    }

    public static <T> Kolom<T> kanan(String judul, int lebar, Function<T, Object> nilai) {
        return new Kolom<>(judul, lebar, SwingConstants.RIGHT, nilai, null);
    }

    /** Kolom status: teks tebal berwarna, memakai palet yang sama dengan Dashboard. */
    public static <T> Kolom<T> status(String judul, int lebar, Function<T, Object> nilai, Function<T, Color> warna) {
        return new Kolom<>(judul, lebar, SwingConstants.LEFT, nilai, warna);
    }
}
