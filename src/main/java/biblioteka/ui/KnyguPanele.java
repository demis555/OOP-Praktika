package biblioteka.ui;

import biblioteka.exception.KnygaNeprieinamaException;
import biblioteka.exception.NeturiTeisesException;
import biblioteka.model.Knyga;
import biblioteka.model.Leidinys;
import biblioteka.model.Naudotojas;
import biblioteka.model.Paskola;
import biblioteka.model.Veiksmas;
import biblioteka.model.Zurnalas;
import biblioteka.service.Biblioteka;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Skirtukas "Knygos": leidinių paieška, lentelė ir (jei leidžia rolė) rezervavimas. */
public class KnyguPanele extends JPanel implements Atnaujinama {

    private final Biblioteka biblioteka;
    private final Naudotojas naudotojas;

    private final JTextField paieskosLaukas = new JTextField(20);
    private final JButton ieskotiMygtukas = new JButton("Ieškoti");
    private final JButton rezervuotiMygtukas = new JButton("Rezervuoti pažymėtą");
    private final JButton isduotiMygtukas = new JButton("Išduoti pažymėtą skaitytojui");
    private final JLabel zinute = new JLabel(" ");

    // Lentelės modelis: neleidžiame redaguoti langelių, todėl perrašome isCellEditable
    private final DefaultTableModel lenteleModelis = new DefaultTableModel(
            new String[]{"ID", "Tipas", "Pavadinimas", "Autorius / Nr.", "Žanras", "Metai", "Laisvi egz."}, 0) {
        @Override
        public boolean isCellEditable(int eilute, int stulpelis) {
            return false;
        }
    };
    private final JTable lentele = new JTable(lenteleModelis);

    // Leidiniai tokia pačia tvarka, kaip lentelės eilutės (pagal pažymėtą eilutę randame objektą)
    private List<Leidinys> rodomiLeidiniai = new ArrayList<>();

    public KnyguPanele(Biblioteka biblioteka, Naudotojas naudotojas) {
        this.biblioteka = biblioteka;
        this.naudotojas = naudotojas;
        sukurtiSaja();
        ikelti();
    }

    private void sukurtiSaja() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Viršus: paieškos eilutė
        JPanel virsus = new JPanel(new FlowLayout(FlowLayout.LEFT));
        virsus.add(new JLabel("Paieška (pavadinimas arba autorius):"));
        virsus.add(paieskosLaukas);
        virsus.add(ieskotiMygtukas);
        add(virsus, BorderLayout.NORTH);

        // Centras: lentelė
        lentele.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lentele.setRowHeight(24);
        add(new JScrollPane(lentele), BorderLayout.CENTER);

        // Apačia: pranešimas ir rezervavimo mygtukas (tik tiems, kam rolė leidžia)
        JPanel mygtukai = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        if (naudotojas.turiTeise(Veiksmas.SKOLINTI)) {
            mygtukai.add(isduotiMygtukas);
        }
        if (naudotojas.turiTeise(Veiksmas.REZERVUOTI_KNYGA)) {
            mygtukai.add(rezervuotiMygtukas);
        }
        JPanel apacia = new JPanel(new BorderLayout(10, 0));
        apacia.add(zinute, BorderLayout.CENTER);
        apacia.add(mygtukai, BorderLayout.EAST);
        add(apacia, BorderLayout.SOUTH);

        // Įvykiai
        ieskotiMygtukas.addActionListener(e -> ieskoti());
        paieskosLaukas.addActionListener(e -> ieskoti()); // Enter paieškos lauke
        rezervuotiMygtukas.addActionListener(e -> rezervuoti());
        isduotiMygtukas.addActionListener(e -> isduoti());
    }

    private void ieskoti() {
        pranesti(" ", false);
        ikelti();
    }

    /** Paima leidinius pagal paieškos tekstą ir užpildo lentelę. */
    private void ikelti() {
        try {
            rodomiLeidiniai = biblioteka.ieskoti(naudotojas, paieskosLaukas.getText());
            lenteleModelis.setRowCount(0);
            for (Leidinys l : rodomiLeidiniai) {
                lenteleModelis.addRow(new Object[]{
                        l.getId(), l.getTipas(), l.getPavadinimas(),
                        apibudinimas(l), zanras(l), l.getMetai(), l.getEgzemplioriai()});
            }
        } catch (SQLException e) {
            pranesti("Klaida skaitant duomenų bazę.", true);
            e.printStackTrace();
        }
    }

    private void rezervuoti() {
        int eilute = lentele.getSelectedRow();
        if (eilute < 0) {
            pranesti("Pirmiausia pažymėkite leidinį lentelėje.", true);
            return;
        }
        Leidinys leidinys = rodomiLeidiniai.get(eilute);
        try {
            biblioteka.rezervuoti(naudotojas, leidinys);
            ikelti(); // atnaujiname lentelę, kad matytųsi sumažėjęs egzempliorių skaičius
            pranesti("Rezervuota: " + leidinys.getPavadinimas(), false);
        } catch (KnygaNeprieinamaException | NeturiTeisesException e) {
            pranesti(e.getMessage(), true);
        } catch (SQLException e) {
            pranesti("Klaida jungiantis prie duomenų bazės.", true);
            e.printStackTrace();
        }
    }

    @Override
    public void atnaujinti() {
        ikelti();
    }

    /** Darbuotojas išduoda pažymėtą leidinį pasirinktam naudotojui (be rezervacijos). */
    private void isduoti() {
        int eilute = lentele.getSelectedRow();
        if (eilute < 0) {
            pranesti("Pirmiausia pažymėkite leidinį lentelėje.", true);
            return;
        }
        Leidinys leidinys = rodomiLeidiniai.get(eilute);
        try {
            List<Naudotojas> naudotojai = biblioteka.naudotojai(naudotojas);
            Naudotojas pasirinktas = (Naudotojas) JOptionPane.showInputDialog(
                    this, "Kam išduoti „" + leidinys.getPavadinimas() + "“?", "Išduoti leidinį",
                    JOptionPane.PLAIN_MESSAGE, null, naudotojai.toArray(), null);
            if (pasirinktas == null) {
                return; // paspaustas Cancel
            }
            Paskola paskola = biblioteka.skolinti(naudotojas, pasirinktas, leidinys);
            ikelti();
            pranesti("Išduota: " + pasirinktas.getVisasVardas() + ", terminas " + paskola.getTerminas(), false);
        } catch (KnygaNeprieinamaException | NeturiTeisesException e) {
            pranesti(e.getMessage(), true);
        } catch (SQLException e) {
            pranesti("Klaida jungiantis prie duomenų bazės.", true);
            e.printStackTrace();
        }
    }

    /** Knygos žanras (žurnalams ir knygoms be žanro tuščia eilutė). */
    private String zanras(Leidinys l) {
        if (l instanceof Knyga k && k.getZanras() != null) {
            return k.getZanras();
        }
        return "";
    }

    /** Knygai rodo autorių, žurnalui numerį. */
    private String apibudinimas(Leidinys l) {
        if (l instanceof Knyga k) {
            return k.getAutorius();
        }
        if (l instanceof Zurnalas z) {
            return "Nr. " + z.getNumeris();
        }
        return "";
    }

    private void pranesti(String tekstas, boolean klaida) {
        zinute.setForeground(klaida ? Color.RED : new Color(0, 120, 0));
        zinute.setText(tekstas);
    }
}