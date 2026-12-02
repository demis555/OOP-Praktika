package biblioteka.ui;

import biblioteka.model.Naudotojas;
import biblioteka.model.Veiksmas;
import biblioteka.service.Biblioteka;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Dimension;

/** Pagrindinis langas: skirtukai, kurie rodomi pagal prisijungusio naudotojo rolę. */
public class PagrindinisLangas extends JFrame {

    private final Biblioteka biblioteka;
    private final Naudotojas naudotojas;

    public PagrindinisLangas(Biblioteka biblioteka, Naudotojas naudotojas) {
        super("Bibliotekos sistema");
        this.biblioteka = biblioteka;
        this.naudotojas = naudotojas;
        sukurtiSaja();
    }

    private void sukurtiSaja() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JLabel pasveikinimas = new JLabel(
                "Prisijungęs: " + naudotojas.getVisasVardas() + " (" + naudotojas.getRole() + ")");
        pasveikinimas.setBorder(BorderFactory.createEmptyBorder(8, 12, 0, 12));

        // Kiekvienas skirtukas pridedamas tik jei rolė turi atitinkamą teisę
        JTabbedPane skirtukai = new JTabbedPane();
        if (naudotojas.turiTeise(Veiksmas.PERZIURETI_KNYGAS)) {
            skirtukai.addTab("Knygos", new KnyguPanele(biblioteka, naudotojas));
        }
        if (naudotojas.turiTeise(Veiksmas.PERZIURETI_SAVO_PASKOLAS)) {
            skirtukai.addTab("Mano paskolos", new ManoPaskoluPanele(biblioteka, naudotojas));
        }
        if (naudotojas.turiTeise(Veiksmas.SKOLINTI)) {
            skirtukai.addTab("Paskolų valdymas", new PaskoluValdymoPanele(biblioteka, naudotojas));
        }
        if (naudotojas.turiTeise(Veiksmas.VALDYTI_KNYGAS)) {
            skirtukai.addTab("Knygų valdymas", new KnyguValdymoPanele(biblioteka, naudotojas));
        }
        if (naudotojas.turiTeise(Veiksmas.VALDYTI_SKAITYTOJUS)) {
            skirtukai.addTab("Naudotojai", new NaudotojuPanele(biblioteka, naudotojas));
        }

        // Pasirinkus skirtuką, jo duomenys perskaitomi iš naujo
        // (kitaip nematytume pakeitimų, padarytų kitame skirtuke)
        skirtukai.addChangeListener(e -> {
            if (skirtukai.getSelectedComponent() instanceof Atnaujinama panele) {
                panele.atnaujinti();
            }
        });

        JPanel turinys = new JPanel(new BorderLayout());
        turinys.add(pasveikinimas, BorderLayout.NORTH);
        turinys.add(skirtukai, BorderLayout.CENTER);
        setContentPane(turinys);

        setPreferredSize(new Dimension(820, 520));
        pack();
        setLocationRelativeTo(null);
    }
}