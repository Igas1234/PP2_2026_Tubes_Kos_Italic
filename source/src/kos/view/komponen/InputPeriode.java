package kos.view.komponen;

import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;

import javax.swing.JComboBox;
import javax.swing.JPanel;

import kos.util.FormatAngka;

/** Pilihan bulan (combo) + tahun (spinner). Bulan bisa punya pilihan "Semua" untuk filter. */
public class InputPeriode extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy", FormatAngka.INDONESIA);
    private static final DateTimeFormatter FORMAT_SINGKAT = DateTimeFormatter.ofPattern("MMM yyyy", FormatAngka.INDONESIA);

    private final JComboBox<String> cmbBulan = new JComboBox<>();
    private final InputAngka spnTahun;
    private final boolean adaSemua;

    public InputPeriode(LocalDate awal, boolean adaSemua) {
        super(new FlowLayout(FlowLayout.LEFT, 0, 0));
        this.adaSemua = adaSemua;
        setOpaque(false);
        if (adaSemua) {
            cmbBulan.addItem("Semua");
        }
        for (Month m : Month.values()) {
            cmbBulan.addItem(m.getDisplayName(TextStyle.FULL_STANDALONE, FormatAngka.INDONESIA));
        }
        cmbBulan.setMaximumRowCount(13);
        cmbBulan.setPrototypeDisplayValue("September   ");
        spnTahun = new InputAngka(awal.getYear(), 2000, 2100);
        add(cmbBulan);
        add(spnTahun);
        setPeriode(awal);
    }

    /** Tanggal 1 November 2026 menjadi "November 2026". */
    public static String format(LocalDate periode) {
        return FORMAT.format(periode);
    }

    /** Versi pendek untuk kolom tabel: "Nov 2026". */
    public static String formatSingkat(LocalDate periode) {
        return FORMAT_SINGKAT.format(periode);
    }

    public final void setPeriode(LocalDate periode) {
        spnTahun.setValue(periode.getYear());
        cmbBulan.setSelectedIndex(periode.getMonthValue() - (adaSemua ? 0 : 1));
    }

    /** 1-12, atau 0 jika "Semua". */
    public int getBulan() {
        return cmbBulan.getSelectedIndex() + (adaSemua ? 0 : 1);
    }

    /** @throws IllegalArgumentException jika tahun yang diketik tidak benar */
    public int getTahun() {
        return spnTahun.ambil("Tahun");
    }

    /** Tanggal 1 pada bulan terpilih. Hanya untuk input tanpa pilihan "Semua". */
    public LocalDate getPeriode() {
        return LocalDate.of(getTahun(), getBulan(), 1);
    }

    public void saatBerubah(Runnable aksi) {
        cmbBulan.addActionListener(e -> aksi.run());
        spnTahun.addChangeListener(e -> aksi.run());
    }
}
