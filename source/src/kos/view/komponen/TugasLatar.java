package kos.view.komponen;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

import javax.swing.SwingWorker;

/**
 * Pembungkus SwingWorker supaya pola "controller di thread latar, tampilan di EDT"
 * ditulis satu kali saja dan sama di semua halaman.
 */
public final class TugasLatar {

    private TugasLatar() {
    }

    /**
     * @param kerja    dijalankan di thread latar (memanggil controller); tidak boleh menyentuh komponen Swing
     * @param berhasil dijalankan di EDT dengan hasil {@code kerja}, hanya jika tidak ada exception
     * @param gagal    dijalankan di EDT jika {@code kerja} melempar exception
     */
    public static <T> void jalankan(Callable<T> kerja, Consumer<T> berhasil, Consumer<Exception> gagal) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return kerja.call();
            }

            @Override
            protected void done() {
                T hasil;
                try {
                    hasil = get();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    gagal.accept(ex);
                    return;
                } catch (Exception ex) {
                    gagal.accept(ex);
                    return;
                }
                berhasil.accept(hasil);
            }
        }.execute();
    }
}
