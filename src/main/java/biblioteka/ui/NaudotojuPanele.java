package biblioteka.ui;

import biblioteka.exception.NetinkamaIvestisException;
import biblioteka.exception.NeturiTeisesException;
import biblioteka.model.Naudotojas;
import biblioteka.model.Role;
import biblioteka.model.Veiksmas;
import biblioteka.service.Biblioteka;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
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

/** Skirtukas "Naudotojai": naudotojų sąrašas, naujų registravimas ir (adminui) rolių keitimas. */
public class NaudotojuPanele extends JPanel implements Atnaujinama {

    private final Biblioteka biblioteka;
    private final Naudotojas naudotojas;

    private final JTextField vardasLaukas = new JTextField(12);
    private final JTextField pavardeLaukas = new JTextField(12);
    private final JTextField elPastasLaukas = new JTextField(12);
    private final JTextField prisijungimoVardasLaukas = new JTextField(12);
    private final JPasswordField slaptazodisLaukas = new JPasswordField(12);
    private final JComboBox<Role> rolePasirinkimas;

    private final JButton sukurtiMygtukas = new JButton("Sukurti naudotoją");
    private final JButton keistiRoleMygtukas = new JButton("Pakeisti pažymėto rolę į pasirinktą");
    private final JLabel zinute = new JLabel(" ");

    private final DefaultTableModel lenteleModelis = new DefaultTableModel(
            new String[]{"ID", "Vardas, pavardė", "Prisijungimo vardas", "El. paštas", "Rolė"}, 0) {
        @Override
        public boolean isCellEditable(int eilute, int stulpelis) {
            return false;
        }
    };
    private final JTable lentele = new JTable(lenteleModelis);

    private List<Naudotojas> rodomiNaudotojai = new ArrayList<>();

    public NaudotojuPanele(Biblioteka biblioteka, Naudotojas naudotojas) {
        this.biblioteka = biblioteka;
        this.naudotojas = naudotojas;

        // Admin gali kurti bet kokią rolę, bibliotekininkas tik skaitytoją
        Role[] leidziamos = naudotojas.turiTeise(Veiksmas.VALDYTI_PASKYRAS)
                ? Role.values()
                : new Role[]{Role.SKAITYTOJAS};
        this.rolePasirinkimas = new JComboBox<>(leidziamos);

        sukurtiSaja();
        atnaujinti();
    }

    private void sukurtiSaja() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        lentele.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lentele.setRowHeight(24);
        add(new JScrollPane(lentele), BorderLayout.CENTER);

        // Naujo naudotojo forma: 3 eilutės po 4 elementus (užrašas, laukas, užrašas, laukas)
        JPanel forma = new JPanel(new GridLayout(3, 4, 8, 8));
        forma.add(new JLabel("Vardas:"));
        forma.add(vardasLaukas);
        forma.add(new JLabel("Pavardė:"));
        forma.add(pavardeLaukas);
        forma.add(new JLabel("El. paštas:"));
        forma.add(elPastasLaukas);
        forma.add(new JLabel("Prisijungimo vardas:"));
        forma.add(prisijungimoVardasLaukas);
        forma.add(new JLabel("Slaptažodis:"));
        forma.add(slaptazodisLaukas);
        forma.add(new JLabel("Rolė:"));
        forma.add(rolePasirinkimas);

        JPanel mygtukai = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        mygtukai.add(sukurtiMygtukas);
        if (naudotojas.turiTeise(Veiksmas.VALDYTI_PASKYRAS)) {
            mygtukai.add(keistiRoleMygtukas);
        }
        JPanel eilute = new JPanel(new BorderLayout(10, 0));
        eilute.add(zinute, BorderLayout.CENTER);
        eilute.add(mygtukai, BorderLayout.EAST);

        JPanel apacia = new JPanel(new BorderLayout(0, 8));
        apacia.add(forma, BorderLayout.NORTH);
        apacia.add(eilute, BorderLayout.SOUTH);
        add(apacia, BorderLayout.SOUTH);

        sukurtiMygtukas.addActionListener(e -> sukurti());
        keistiRoleMygtukas.addActionListener(e -> keistiRole());
    }

    @Override
    public void atnaujinti() {
        try {
            rodomiNaudotojai = biblioteka.naudotojai(naudotojas);
            lenteleModelis.setRowCount(0);
            for (Naudotojas n : rodomiNaudotojai) {
                lenteleModelis.addRow(new Object[]{
                        n.getId(), n.getVisasVardas(), n.getPrisijungimoVardas(),
                        n.getElPastas(), n.getRole()});
            }
        } catch (SQLException e) {
            pranesti("Klaida skaitant duomenų bazę.", true);
            e.printStackTrace();
        }
    }

    private void sukurti() {
        try {
            Role role = (Role) rolePasirinkimas.getSelectedItem();
            biblioteka.registruoti(naudotojas,
                    vardasLaukas.getText(),
                    pavardeLaukas.getText(),
                    elPastasLaukas.getText(),
                    prisijungimoVardasLaukas.getText(),
                    new String(slaptazodisLaukas.getPassword()),
                    role);
            isvalytiForma();
            atnaujinti();
            pranesti("Naudotojas sukurtas.", false);
        } catch (NetinkamaIvestisException | NeturiTeisesException e) {
            pranesti(e.getMessage(), true);
        } catch (SQLException e) {
            pranesti("Klaida jungiantis prie duomenų bazės.", true);
            e.printStackTrace();
        }
    }

    private void keistiRole() {
        int eilute = lentele.getSelectedRow();
        if (eilute < 0) {
            pranesti("Pirmiausia pažymėkite naudotoją lentelėje.", true);
            return;
        }
        Naudotojas pasirinktas = rodomiNaudotojai.get(eilute);
        Role nauja = (Role) rolePasirinkimas.getSelectedItem();
        try {
            biblioteka.keistiRole(naudotojas, pasirinktas, nauja);
            atnaujinti();
            pranesti(pasirinktas.getVisasVardas() + " dabar yra " + nauja, false);
        } catch (NetinkamaIvestisException | NeturiTeisesException e) {
            pranesti(e.getMessage(), true);
        } catch (SQLException e) {
            pranesti("Klaida jungiantis prie duomenų bazės.", true);
            e.printStackTrace();
        }
    }

    private void isvalytiForma() {
        vardasLaukas.setText("");
        pavardeLaukas.setText("");
        elPastasLaukas.setText("");
        prisijungimoVardasLaukas.setText("");
        slaptazodisLaukas.setText("");
    }

    private void pranesti(String tekstas, boolean klaida) {
        zinute.setForeground(klaida ? Color.RED : new Color(0, 120, 0));
        zinute.setText(tekstas);
    }
}