package kos.view;

import java.awt.Component;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;

import javax.swing.JOptionPane;

import kos.controller.ValidasiException;

/** Helper untuk menampilkan pesan/kesalahan secara seragam di semua form. */
public final class Pesan {

    private Pesan() {
    }

    public static void info(Component induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void peringatan(Component induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    /**
     * Menampilkan kesalahan dari SwingWorker. Error dari doInBackground()
     * dibungkus ExecutionException, jadi penyebab aslinya dibuka dulu.
     */
    public static void kesalahan(Component induk, Throwable t) {
        Throwable asli = (t instanceof ExecutionException && t.getCause() != null) ? t.getCause() : t;
        if (asli instanceof ValidasiException || asli instanceof IllegalArgumentException) {
            JOptionPane.showMessageDialog(induk, asli.getMessage(), "Periksa Input", JOptionPane.WARNING_MESSAGE);
        } else if (asli instanceof SQLException) {
            JOptionPane.showMessageDialog(induk, asli.getMessage(), "Kesalahan Database", JOptionPane.ERROR_MESSAGE);
        } else {
            asli.printStackTrace();
            JOptionPane.showMessageDialog(induk, "Terjadi kesalahan tak terduga:\n" + asli,
                    "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }
}
