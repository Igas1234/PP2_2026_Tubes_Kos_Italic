package kos.controller;

/**
 * Dilempar controller jika input/aturan bisnis dilanggar (misalnya password
 * salah, nomor kamar dobel). Pesannya aman dan siap ditampilkan ke pengguna.
 */
public class ValidasiException extends Exception {

    private static final long serialVersionUID = 1L;

    public ValidasiException(String pesan) {
        super(pesan);
    }
}
