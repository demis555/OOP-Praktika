package biblioteka.ui;

import biblioteka.model.Naudotojas;
import biblioteka.model.Veiksmas;
import biblioteka.service.Biblioteka;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;

/**
 * Laikinas pagrindinis langas. Kol kas tik parodo, kokius veiksmus leidžia prisijungusio naudotojo rolė.
 * Vėliau čia atsiras skirtukai su lentelėmis ir mygtukais.
 */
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
                "Sveiki, " + naudotojas.getVisasVardas() + " (" + naudotojas.getRole() + ")");

        // Sąrašas: tik tie veiksmai, kuriuos šiai rolei leidžiama atlikti
        DefaultListModel<String> modelis = new DefaultListModel<>();
        for (Veiksmas veiksmas : Veiksmas.values()) {
            if (naudotojas.turiTeise(veiksmas)) {
                modelis.addElement(veiksmas.name());
            }
        }

        JPanel turinys = new JPanel(new BorderLayout(0, 10));
        turinys.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        turinys.add(pasveikinimas, BorderLayout.NORTH);
        turinys.add(new JLabel("Leidžiami veiksmai:"), BorderLayout.CENTER);
        turinys.add(new JScrollPane(new JList<>(modelis)), BorderLayout.SOUTH);
        setContentPane(turinys);

        setPreferredSize(new Dimension(420, 380));
        pack();
        setLocationRelativeTo(null);
    }
}