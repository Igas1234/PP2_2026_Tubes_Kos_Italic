package kos.view;

import java.awt.Component;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

import javax.swing.JOptionPane;

import kos.controller.ValidasiException;
import kos.view.komponen.DialogKonfirmasi;

/** Helper untuk menampilkan pesan/kesalahan secara seragam di semua form. */
public final class Pesan {

    private Pesan() {
    }

    public static void info(Component induk, String pesan) {
        DialogKonfirmasi.pesan(induk, "Informasi", pesan, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void peringatan(Component induk, String pesan) {
        DialogKonfirmasi.pesan(induk, "Peringatan", pesan, JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Menampilkan kesalahan dari SwingWorker. Error dari doInBackground()
     * dibungkus ExecutionException, jadi penyebab aslinya dibuka dulu.
     */
    public static void kesalahan(Component induk, Throwable t) {
        Throwable asli = (t instanceof ExecutionException && t.getCause() != null) ? t.getCause() : t;
        if (asli instanceof ValidasiException || asli instanceof IllegalArgumentException) {
            DialogKonfirmasi.pesan(induk, "Periksa Input", asli.getMessage(), JOptionPane.WARNING_MESSAGE);
        } else if (asli instanceof SQLException) {
            DialogKonfirmasi.pesan(induk, "Kesalahan Database", asli.getMessage(), JOptionPane.ERROR_MESSAGE);
        } else {
            asli.printStackTrace();
            DialogKonfirmasi.pesan(induk, "Kesalahan", "Terjadi kesalahan tak terduga:\n" + asli,
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
