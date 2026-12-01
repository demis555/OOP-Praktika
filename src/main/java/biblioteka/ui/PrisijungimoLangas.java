package biblioteka.ui;

import biblioteka.exception.NetinkamaIvestisException;
import biblioteka.model.Naudotojas;
import biblioteka.service.Biblioteka;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.sql.SQLException;

/** Prisijungimo langas: vartotojo vardas, slaptažodis ir mygtukas. */
public class PrisijungimoLangas extends JFrame {

    private final Biblioteka biblioteka;

    private final JTextField vardasLaukas = new JTextField(15);
    private final JPasswordField slaptazodisLaukas = new JPasswordField(15);
    private final JLabel zinute = new JLabel(" ");
    private final JButton prisijungtiMygtukas = new JButton("Prisijungti");

    public PrisijungimoLangas(Biblioteka biblioteka) {
        super("Bibliotekos sistema – prisijungimas");
        this.biblioteka = biblioteka;
        sukurtiSaja();
    }

    private void sukurtiSaja() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Forma: 2 eilutės x 2 stulpeliai (užrašas ir laukas)
        JPanel forma = new JPanel(new GridLayout(2, 2, 8, 8));
        forma.add(new JLabel("Prisijungimo vardas:"));
        forma.add(vardasLaukas);
        forma.add(new JLabel("Slaptažodis:"));
        forma.add(slaptazodisLaukas);

        // Apačia: pranešimas apie klaidą ir mygtukas
        zinute.setForeground(Color.RED);
        JPanel apacia = new JPanel(new GridLayout(2, 1, 0, 6));
        apacia.add(zinute);
        apacia.add(prisijungtiMygtukas);

        JPanel turinys = new JPanel(new BorderLayout(0, 10));
        turinys.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        turinys.add(forma, BorderLayout.CENTER);
        turinys.add(apacia, BorderLayout.SOUTH);
        setContentPane(turinys);

        // Mygtuko paspaudimas ir Enter kviečia tą patį metodą
        prisijungtiMygtukas.addActionListener(e -> prisijungti());
        getRootPane().setDefaultButton(prisijungtiMygtukas);

        pack();
        setResizable(false);
        setLocationRelativeTo(null); // centre ekrano
    }

    private void prisijungti() {
        String vardas = vardasLaukas.getText().trim();
        String slaptazodis = new String(slaptazodisLaukas.getPassword());

        try {
            Naudotojas naudotojas = biblioteka.prisijungti(vardas, slaptazodis);
            new PagrindinisLangas(biblioteka, naudotojas).setVisible(true);
            dispose(); // uždaro prisijungimo langą
        } catch (NetinkamaIvestisException e) {
            zinute.setText(e.getMessage());
            slaptazodisLaukas.setText("");
        } catch (SQLException e) {
            zinute.setText("Klaida jungiantis prie duomenų bazės.");
            e.printStackTrace();
        }
    }
}