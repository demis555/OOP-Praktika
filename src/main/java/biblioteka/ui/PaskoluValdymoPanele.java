package biblioteka.ui;

import biblioteka.exception.NeturiTeisesException;
import biblioteka.model.Naudotojas;
import biblioteka.model.Paskola;
import biblioteka.model.PaskolosBusena;
import biblioteka.model.Veiksmas;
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
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Skirtukas darbuotojams: rezervacijų patvirtinimas, išduotų knygų sąrašas ir grąžinimų priėmimas. */
public class PaskoluValdymoPanele extends JPanel implements Atnaujinama {

    private final Biblioteka biblioteka;
    private final Naudotojas naudotojas;

    private final JButton visosMygtukas = new JButton("Visos aktyvios");
    private final JButton veluojanciosMygtukas = new JButton("Tik vėluojančios");
    private final JButton patvirtintiMygtukas = new JButton("Patvirtinti rezervaciją");
    private final JButton grazintiMygtukas = new JButton("Priimti grąžinimą");
    private final JLabel zinute = new JLabel(" ");

    private final DefaultTableModel lenteleModelis = new DefaultTableModel(
            new String[]{"ID", "Skaitytojas", "Leidinys", "Būsena", "Paimta", "Terminas"}, 0) {
        @Override
        public boolean isCellEditable(int eilute, int stulpelis) {
            return false;
        }
    };
    private final JTable lentele = new JTable(lenteleModelis);

    private List<Paskola> rodomosPaskolos = new ArrayList<>();
    private boolean tikVeluojancios = false; // kurį sąrašą šiuo metu rodome

    public PaskoluValdymoPanele(Biblioteka biblioteka, Naudotojas naudotojas) {
        this.biblioteka = biblioteka;
        this.naudotojas = naudotojas;
        sukurtiSaja();
        atnaujinti();
    }

    private void sukurtiSaja() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Viršus: kurį sąrašą rodyti
        JPanel virsus = new JPanel(new FlowLayout(FlowLayout.LEFT));
        virsus.add(visosMygtukas);
        if (naudotojas.turiTeise(Veiksmas.PERZIURETI_VELUOJANCIAS)) {
            virsus.add(veluojanciosMygtukas);
        }
        add(virsus, BorderLayout.NORTH);

        lentele.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lentele.setRowHeight(24);
        add(new JScrollPane(lentele), BorderLayout.CENTER);

        // Apačia: pranešimas ir veiksmų mygtukai (tik tiems, kam rolė leidžia)
        JPanel mygtukai = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        mygtukai.add(patvirtintiMygtukas);
        if (naudotojas.turiTeise(Veiksmas.PRIIMTI_GRAZINIMA)) {
            mygtukai.add(grazintiMygtukas);
        }
        JPanel apacia = new JPanel(new BorderLayout(10, 0));
        apacia.add(zinute, BorderLayout.CENTER);
        apacia.add(mygtukai, BorderLayout.EAST);
        add(apacia, BorderLayout.SOUTH);

        // Įvykiai
        visosMygtukas.addActionListener(e -> {
            tikVeluojancios = false;
            atnaujinti();
        });
        veluojanciosMygtukas.addActionListener(e -> {
            tikVeluojancios = true;
            atnaujinti();
        });
        patvirtintiMygtukas.addActionListener(e -> patvirtinti());
        grazintiMygtukas.addActionListener(e -> grazinti());
    }

    @Override
    public void atnaujinti() {
        try {
            rodomosPaskolos = tikVeluojancios
                    ? biblioteka.veluojancios(naudotojas)
                    : biblioteka.aktyvios(naudotojas);
            lenteleModelis.setRowCount(0);
            for (Paskola p : rodomosPaskolos) {
                lenteleModelis.addRow(new Object[]{
                        p.getId(),
                        p.getNaudotojas().getVisasVardas(),
                        p.getLeidinys().getPavadinimas(),
                        busenosTekstas(p),
                        tekstas(p.getPaemimoData()),
                        tekstas(p.getTerminas())});
            }
        } catch (SQLException e) {
            pranesti("Klaida skaitant duomenų bazę.", true);
            e.printStackTrace();
        }
    }

    private void patvirtinti() {
        Paskola paskola = pazymeta();
        if (paskola == null) {
            return;
        }
        if (paskola.getBusena() != PaskolosBusena.REZERVUOTA) {
            pranesti("Patvirtinti galima tik rezervaciją.", true);
            return;
        }
        try {
            biblioteka.patvirtinti(naudotojas, paskola);
            atnaujinti();
            pranesti("Išduota. Terminas: " + paskola.getTerminas(), false);
        } catch (NeturiTeisesException | IllegalStateException e) {
            pranesti(e.getMessage(), true);
        } catch (SQLException e) {
            pranesti("Klaida jungiantis prie duomenų bazės.", true);
            e.printStackTrace();
        }
    }

    private void grazinti() {
        Paskola paskola = pazymeta();
        if (paskola == null) {
            return;
        }
        if (paskola.getBusena() != PaskolosBusena.PASKOLINTA) {
            pranesti("Grąžinti galima tik išduotą leidinį.", true);
            return;
        }
        try {
            biblioteka.grazinti(naudotojas, paskola);
            atnaujinti();
            pranesti("Grąžinimas priimtas.", false);
        } catch (NeturiTeisesException | IllegalStateException e) {
            pranesti(e.getMessage(), true);
        } catch (SQLException e) {
            pranesti("Klaida jungiantis prie duomenų bazės.", true);
            e.printStackTrace();
        }
    }

    /** Pažymėta paskola arba null (tada parodo pranešimą). */
    private Paskola pazymeta() {
        int eilute = lentele.getSelectedRow();
        if (eilute < 0) {
            pranesti("Pirmiausia pažymėkite eilutę lentelėje.", true);
            return null;
        }
        return rodomosPaskolos.get(eilute);
    }

    private String busenosTekstas(Paskola p) {
        if (p.arVeluoja()) {
            return p.getBusena() + " – vėluoja " + p.veluojaDienu() + " d.";
        }
        return p.getBusena().name();
    }

    private String tekstas(LocalDate data) {
        return data == null ? "" : data.toString();
    }

    private void pranesti(String tekstas, boolean klaida) {
        zinute.setForeground(klaida ? Color.RED : new Color(0, 120, 0));
        zinute.setText(tekstas);
    }
}