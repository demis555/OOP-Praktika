package biblioteka.ui;

import biblioteka.exception.NeturiTeisesException;
import biblioteka.model.Naudotojas;
import biblioteka.model.Paskola;
import biblioteka.model.PaskolosBusena;
import biblioteka.service.Biblioteka;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Skirtukas "Mano paskolos": prisijungusio naudotojo rezervacijos ir paskolos. */
public class ManoPaskoluPanele extends JPanel implements Atnaujinama {

    private final Biblioteka biblioteka;
    private final Naudotojas naudotojas;

    private final JButton atsauktiMygtukas = new JButton("Atšaukti rezervaciją");
    private final JLabel zinute = new JLabel(" ");

    private final DefaultTableModel lenteleModelis = new DefaultTableModel(
            new String[]{"Leidinys", "Būsena", "Paimta", "Terminas", "Grąžinta"}, 0) {
        @Override
        public boolean isCellEditable(int eilute, int stulpelis) {
            return false;
        }
    };
    private final JTable lentele = new JTable(lenteleModelis);

    // Paskolos tokia pačia tvarka, kaip lentelės eilutės
    private List<Paskola> rodomosPaskolos = new ArrayList<>();

    public ManoPaskoluPanele(Biblioteka biblioteka, Naudotojas naudotojas) {
        this.biblioteka = biblioteka;
        this.naudotojas = naudotojas;
        sukurtiSaja();
        atnaujinti();
    }

    private void sukurtiSaja() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lentele.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lentele.setRowHeight(24);
        add(new JScrollPane(lentele), BorderLayout.CENTER);

        JPanel apacia = new JPanel(new BorderLayout(10, 0));
        apacia.add(zinute, BorderLayout.CENTER);
        apacia.add(atsauktiMygtukas, BorderLayout.EAST);
        add(apacia, BorderLayout.SOUTH);

        atsauktiMygtukas.addActionListener(e -> atsaukti());
    }

    /** Iš naujo nuskaito paskolas iš DB. */
    @Override
    public void atnaujinti() {
        try {
            rodomosPaskolos = biblioteka.manoPaskolos(naudotojas);
            lenteleModelis.setRowCount(0);
            for (Paskola p : rodomosPaskolos) {
                lenteleModelis.addRow(new Object[]{
                        p.getLeidinys().getPavadinimas(),
                        busenosTekstas(p),
                        tekstas(p.getPaemimoData()),
                        tekstas(p.getTerminas()),
                        tekstas(p.getGrazinimoData())});
            }
        } catch (SQLException e) {
            pranesti("Klaida skaitant duomenų bazę.", true);
            e.printStackTrace();
        }
    }

    private void atsaukti() {
        int eilute = lentele.getSelectedRow();
        if (eilute < 0) {
            pranesti("Pirmiausia pažymėkite rezervaciją.", true);
            return;
        }
        Paskola paskola = rodomosPaskolos.get(eilute);
        if (paskola.getBusena() != PaskolosBusena.REZERVUOTA) {
            pranesti("Atšaukti galima tik rezervaciją.", true);
            return;
        }
        try {
            biblioteka.atsaukti(naudotojas, paskola);
            atnaujinti();
            pranesti("Rezervacija atšaukta.", false);
        } catch (NeturiTeisesException | IllegalStateException e) {
            pranesti(e.getMessage(), true);
        } catch (SQLException e) {
            pranesti("Klaida jungiantis prie duomenų bazės.", true);
            e.printStackTrace();
        }
    }

    /** Vėluojančiai paskolai prie būsenos parašo, kiek dienų vėluojama. */
    private String busenosTekstas(Paskola p) {
        if (p.arVeluoja()) {
            return p.getBusena() + " – vėluoja " + p.veluojaDienu() + " d.";
        }
        return p.getBusena().name();
    }

    /** Data tekstu; jei datos nėra (pvz., rezervacijai), tuščia eilutė. */
    private String tekstas(LocalDate data) {
        return data == null ? "" : data.toString();
    }

    private void pranesti(String tekstas, boolean klaida) {
        zinute.setForeground(klaida ? Color.RED : new Color(0, 120, 0));
        zinute.setText(tekstas);
    }
}