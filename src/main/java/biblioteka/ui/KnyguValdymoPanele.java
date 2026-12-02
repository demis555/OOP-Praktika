package biblioteka.ui;

import biblioteka.exception.NetinkamaIvestisException;
import biblioteka.exception.NeturiTeisesException;
import biblioteka.model.Knyga;
import biblioteka.model.Leidinys;
import biblioteka.model.Naudotojas;
import biblioteka.model.Veiksmas;
import biblioteka.model.Zurnalas;
import biblioteka.service.Biblioteka;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Skirtukas "Knygų valdymas": leidinių pridėjimas, redagavimas ir (adminui) šalinimas. */
public class KnyguValdymoPanele extends JPanel implements Atnaujinama {

    private static final String KNYGA = "KNYGA";
    private static final String ZURNALAS = "ZURNALAS";

    private final Biblioteka biblioteka;
    private final Naudotojas naudotojas;

    private final JComboBox<String> tipasPasirinkimas = new JComboBox<>(new String[]{KNYGA, ZURNALAS});
    private final JTextField pavadinimasLaukas = new JTextField(15);
    private final JTextField metaiLaukas = new JTextField(6);
    private final JTextField egzemplioriaiLaukas = new JTextField(6);
    private final JTextField autoriusLaukas = new JTextField(15);
    private final JTextField isbnLaukas = new JTextField(15);
    private final JTextField zanrasLaukas = new JTextField(15);
    private final JTextField numerisLaukas = new JTextField(6);

    private final JButton pridetiMygtukas = new JButton("Pridėti naują");
    private final JButton issaugotiMygtukas = new JButton("Išsaugoti pakeitimus");
    private final JButton salintiMygtukas = new JButton("Šalinti pažymėtą");
    private final JButton valytiMygtukas = new JButton("Išvalyti formą");
    private final JLabel zinute = new JLabel(" ");

    private final DefaultTableModel lenteleModelis = new DefaultTableModel(
            new String[]{"ID", "Tipas", "Pavadinimas", "Autorius / Nr.", "ISBN", "Žanras", "Metai", "Laisvi egz."}, 0) {
        @Override
        public boolean isCellEditable(int eilute, int stulpelis) {
            return false;
        }
    };
    private final JTable lentele = new JTable(lenteleModelis);

    private List<Leidinys> rodomiLeidiniai = new ArrayList<>();

    public KnyguValdymoPanele(Biblioteka biblioteka, Naudotojas naudotojas) {
        this.biblioteka = biblioteka;
        this.naudotojas = naudotojas;
        sukurtiSaja();
        atnaujintiLaukus();
        atnaujinti();
    }

    private void sukurtiSaja() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lentele.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lentele.setRowHeight(24);
        add(new JScrollPane(lentele), BorderLayout.CENTER);

        // Forma: 4 eilutės po 4 elementus (užrašas, laukas, užrašas, laukas)
        JPanel forma = new JPanel(new GridLayout(4, 4, 8, 8));
        forma.add(new JLabel("Tipas:"));
        forma.add(tipasPasirinkimas);
        forma.add(new JLabel("Pavadinimas:"));
        forma.add(pavadinimasLaukas);
        forma.add(new JLabel("Metai:"));
        forma.add(metaiLaukas);
        forma.add(new JLabel("Laisvi egzemplioriai:"));
        forma.add(egzemplioriaiLaukas);
        forma.add(new JLabel("Autorius:"));
        forma.add(autoriusLaukas);
        forma.add(new JLabel("ISBN:"));
        forma.add(isbnLaukas);
        forma.add(new JLabel("Žanras:"));
        forma.add(zanrasLaukas);
        forma.add(new JLabel("Žurnalo numeris:"));
        forma.add(numerisLaukas);

        JPanel mygtukai = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        mygtukai.add(valytiMygtukas);
        mygtukai.add(pridetiMygtukas);
        mygtukai.add(issaugotiMygtukas);
        if (naudotojas.turiTeise(Veiksmas.SALINTI_KNYGAS)) {
            mygtukai.add(salintiMygtukas);
        }
        JPanel eilute = new JPanel(new BorderLayout(10, 0));
        eilute.add(zinute, BorderLayout.CENTER);
        eilute.add(mygtukai, BorderLayout.EAST);

        JPanel apacia = new JPanel(new BorderLayout(0, 8));
        apacia.add(forma, BorderLayout.NORTH);
        apacia.add(eilute, BorderLayout.SOUTH);
        add(apacia, BorderLayout.SOUTH);

        // Įvykiai
        tipasPasirinkimas.addActionListener(e -> atnaujintiLaukus());
        lentele.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                uzpildytiForma();
            }
        });
        pridetiMygtukas.addActionListener(e -> prideti());
        issaugotiMygtukas.addActionListener(e -> issaugoti());
        salintiMygtukas.addActionListener(e -> salinti());
        valytiMygtukas.addActionListener(e -> isvalytiForma());
    }

    @Override
    public void atnaujinti() {
        try {
            rodomiLeidiniai = biblioteka.ieskoti(naudotojas, "");
            lenteleModelis.setRowCount(0);
            for (Leidinys l : rodomiLeidiniai) {
                lenteleModelis.addRow(new Object[]{
                        l.getId(), l.getTipas(), l.getPavadinimas(),
                        apibudinimas(l), isbn(l), zanras(l), l.getMetai(), l.getEgzemplioriai()});
            }
        } catch (SQLException e) {
            pranesti("Klaida skaitant duomenų bazę.", true);
            e.printStackTrace();
        }
    }

    private void prideti() {
        try {
            Leidinys naujas = sukurtiIsFormos(String.valueOf(tipasPasirinkimas.getSelectedItem()), 0);
            biblioteka.pridetiLeidini(naudotojas, naujas);
            isvalytiForma();
            atnaujinti();
            pranesti("Pridėta: " + naujas.getPavadinimas(), false);
        } catch (NetinkamaIvestisException | NeturiTeisesException e) {
            pranesti(e.getMessage(), true);
        } catch (SQLException e) {
            pranesti("Klaida jungiantis prie duomenų bazės.", true);
            e.printStackTrace();
        }
    }

    private void issaugoti() {
        Leidinys pazymetas = pazymetas();
        if (pazymetas == null) {
            return;
        }
        try {
            // Tipas ir id imami iš pažymėto leidinio, nes tipo keisti negalima
            Leidinys pakeistas = sukurtiIsFormos(pazymetas.getTipas(), pazymetas.getId());
            biblioteka.redaguotiLeidini(naudotojas, pakeistas);
            atnaujinti();
            pranesti("Pakeitimai išsaugoti.", false);
        } catch (NetinkamaIvestisException | NeturiTeisesException e) {
            pranesti(e.getMessage(), true);
        } catch (SQLException e) {
            pranesti("Klaida jungiantis prie duomenų bazės.", true);
            e.printStackTrace();
        }
    }

    private void salinti() {
        Leidinys pazymetas = pazymetas();
        if (pazymetas == null) {
            return;
        }
        try {
            biblioteka.salintiLeidini(naudotojas, pazymetas);
            isvalytiForma();
            atnaujinti();
            pranesti("Pašalinta: " + pazymetas.getPavadinimas(), false);
        } catch (NetinkamaIvestisException | NeturiTeisesException e) {
            pranesti(e.getMessage(), true);
        } catch (SQLException e) {
            pranesti("Klaida jungiantis prie duomenų bazės.", true);
            e.printStackTrace();
        }
    }

    /**
     * Pagal formos laukus sukuria naują Knyga arba Zurnalas objektą. Konstruktoriai patys
     * patikrina duomenis ir meta NetinkamaIvestisException, jei kas neteisinga.
     */
    private Leidinys sukurtiIsFormos(String tipas, int id) {
        String pavadinimas = pavadinimasLaukas.getText();
        int metai = skaicius("Metai", metaiLaukas.getText());
        int egzemplioriai = skaicius("Laisvi egzemplioriai", egzemplioriaiLaukas.getText());

        if (tipas.equals(KNYGA)) {
            String zanras = zanrasLaukas.getText().isBlank() ? null : zanrasLaukas.getText().trim();
            return new Knyga(id, pavadinimas, metai, egzemplioriai,
                    autoriusLaukas.getText(), isbnLaukas.getText(), zanras);
        }
        return new Zurnalas(id, pavadinimas, metai, egzemplioriai,
                skaicius("Žurnalo numeris", numerisLaukas.getText()));
    }

    /** Tekstą paverčia sveikuoju skaičiumi arba meta aiškią klaidą. */
    private int skaicius(String laukas, String tekstas) {
        try {
            return Integer.parseInt(tekstas.trim());
        } catch (NumberFormatException e) {
            throw new NetinkamaIvestisException("Laukas „" + laukas + "“ turi būti sveikas skaičius.");
        }
    }

    /** Pažymėtas leidinys arba null (tada parodo pranešimą). */
    private Leidinys pazymetas() {
        int eilute = lentele.getSelectedRow();
        if (eilute < 0) {
            pranesti("Pirmiausia pažymėkite leidinį lentelėje.", true);
            return null;
        }
        return rodomiLeidiniai.get(eilute);
    }

    /** Pažymėjus eilutę, jos duomenys perkeliami į formą redagavimui. */
    private void uzpildytiForma() {
        int eilute = lentele.getSelectedRow();
        if (eilute < 0) {
            return;
        }
        Leidinys l = rodomiLeidiniai.get(eilute);
        tipasPasirinkimas.setSelectedItem(l.getTipas());
        tipasPasirinkimas.setEnabled(false); // tipo keisti negalima
        pavadinimasLaukas.setText(l.getPavadinimas());
        metaiLaukas.setText(String.valueOf(l.getMetai()));
        egzemplioriaiLaukas.setText(String.valueOf(l.getEgzemplioriai()));
        autoriusLaukas.setText("");
        isbnLaukas.setText("");
        zanrasLaukas.setText("");
        numerisLaukas.setText("");
        if (l instanceof Knyga k) {
            autoriusLaukas.setText(k.getAutorius());
            isbnLaukas.setText(k.getIsbn());
            zanrasLaukas.setText(k.getZanras() == null ? "" : k.getZanras());
        } else if (l instanceof Zurnalas z) {
            numerisLaukas.setText(String.valueOf(z.getNumeris()));
        }
    }

    private void isvalytiForma() {
        lentele.clearSelection();
        tipasPasirinkimas.setEnabled(true);
        pavadinimasLaukas.setText("");
        metaiLaukas.setText("");
        egzemplioriaiLaukas.setText("");
        autoriusLaukas.setText("");
        isbnLaukas.setText("");
        zanrasLaukas.setText("");
        numerisLaukas.setText("");
    }

    /** Knygai leidžia pildyti autorių, ISBN ir žanrą, žurnalui tik numerį. */
    private void atnaujintiLaukus() {
        boolean knyga = KNYGA.equals(tipasPasirinkimas.getSelectedItem());
        autoriusLaukas.setEnabled(knyga);
        isbnLaukas.setEnabled(knyga);
        zanrasLaukas.setEnabled(knyga);
        numerisLaukas.setEnabled(!knyga);
    }

    private String apibudinimas(Leidinys l) {
        if (l instanceof Knyga k) {
            return k.getAutorius();
        }
        if (l instanceof Zurnalas z) {
            return "Nr. " + z.getNumeris();
        }
        return "";
    }

    /** Knygos žanras (žurnalams ir knygoms be žanro tuščia eilutė). */
    private String zanras(Leidinys l) {
        if (l instanceof Knyga k && k.getZanras() != null) {
            return k.getZanras();
        }
        return "";
    }

    private String isbn(Leidinys l) {
        return l instanceof Knyga k ? k.getIsbn() : "";
    }

    private void pranesti(String tekstas, boolean klaida) {
        zinute.setForeground(klaida ? Color.RED : new Color(0, 120, 0));
        zinute.setText(tekstas);
    }
}