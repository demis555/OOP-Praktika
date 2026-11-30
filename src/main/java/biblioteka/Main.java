package biblioteka;

import biblioteka.dao.LeidinysDao;
import biblioteka.dao.NaudotojasDao;
import biblioteka.dao.PaskolaDao;
import biblioteka.db.Db;
import biblioteka.model.Leidinys;
import biblioteka.model.Naudotojas;
import biblioteka.model.Paskola;

public class Main {

    public static void main(String[] args) {
        try {
            Db.init();
            NaudotojasDao naudotojasDao = new NaudotojasDao();
            LeidinysDao leidinysDao = new LeidinysDao();
            PaskolaDao paskolaDao = new PaskolaDao();

            // Šiam testui reikia, kad DB jau būtų naudotojas "admin" ir bent vienas leidinys
            Naudotojas admin = naudotojasDao.rastiPagalPrisijungimoVarda("admin");
            Leidinys leidinys = leidinysDao.rastiPagalId(1);
            if (admin == null || leidinys == null) {
                System.out.println("Pirma sukurk admin ir bent vieną leidinį (ankstesni testai).");
                return;
            }

            Paskola p = Paskola.rezervuoti(leidinys, admin);
            paskolaDao.issaugoti(p);
            System.out.println("Rezervacija išsaugota, id = " + p.getId());

            p.patvirtinti();
            paskolaDao.atnaujinti(p);

            Paskola is = paskolaDao.rastiPagalId(p.getId());
            System.out.println("Iš DB: " + is);
            System.out.println("Vėluojančios paskolos: " + paskolaDao.rastiVeluojancias());
        } catch (Exception e) {
            System.err.println("Klaida: " + e.getMessage());
            e.printStackTrace();
        }
    }
}