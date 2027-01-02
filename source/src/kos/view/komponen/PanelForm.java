package kos.view.komponen;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import kos.util.Tema;

/** Susunan form dua kolom: label di kiri, input di kanan, dengan catatan kecil opsional. */
public class PanelForm extends JPanel {

    private static final long serialVersionUID = 1L;

    private int baris;

    public PanelForm() {
        super(new GridBagLayout());
        setOpaque(false);
    }

    public PanelForm tambahBaris(String label, JComponent input) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(Tema.FONT_BIASA);
        lbl.setForeground(Tema.DASH_TEKS);
        Tema.padding(lbl, 0, 0, 0, 4); // ruang cadangan agar huruf akhir tidak terpotong
        lbl.setLabelFor(input instanceof JScrollPane gulir && gulir.getViewport().getView() instanceof JTextArea area
                ? area : input);
        GridBagConstraints gc = batas(0);
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.insets = new Insets(9, 0, 5, 16);
        add(lbl, gc);

        gc = batas(1);
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(5, 0, 5, 0);
        add(input, gc);
        baris++;
        return this;
    }

    /** Catatan kecil abu-abu di bawah input terakhir. */
    public PanelForm tambahCatatan(String teks) {
        JLabel lbl = new JLabel(teks);
        lbl.setFont(Tema.FONT_DASH_KECIL);
        lbl.setForeground(Tema.DASH_TEKS_REDUP);
        Tema.padding(lbl, 0, 0, 0, 6); // ruang cadangan agar huruf akhir tidak terpotong
        GridBagConstraints gc = batas(1);
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(0, 2, 6, 0);
        add(lbl, gc);
        baris++;
        return this;
    }

    private GridBagConstraints batas(int kolom) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = kolom;
        gc.gridy = baris;
        return gc;
    }
}
