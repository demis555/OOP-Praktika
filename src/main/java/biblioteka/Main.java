package biblioteka;

import biblioteka.dao.NaudotojasDao;
import biblioteka.db.Db;
import biblioteka.model.Naudotojas;
import biblioteka.model.Role;
import biblioteka.service.Biblioteka;
import biblioteka.ui.PrisijungimoLangas;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {

    public static void main(String[] args) {
        try {
            Db.init();

            // Jei DB dar nėra nė vieno naudotojo, sukuriame pirmąjį administratorių
            NaudotojasDao naudotojasDao = new NaudotojasDao();
            if (naudotojasDao.visi().isEmpty()) {
                naudotojasDao.issaugoti(Naudotojas.naujas(
                        "Jonas", "Jonaitis", "jonas@biblioteka.lt", "admin", "slaptazodis123", Role.ADMIN));
            }

            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            Biblioteka biblioteka = new Biblioteka();

            // Swing langai kuriami specialioje gijoje (Event Dispatch Thread)
            SwingUtilities.invokeLater(() -> new PrisijungimoLangas(biblioteka).setVisible(true));
        } catch (Exception e) {
            System.err.println("Klaida paleidžiant programą: " + e.getMessage());
            e.printStackTrace();
        }
    }
}