package biblioteka.service;

import biblioteka.dao.LeidinysDao;
import biblioteka.dao.NaudotojasDao;
import biblioteka.dao.PaskolaDao;
import biblioteka.exception.KnygaNeprieinamaException;
import biblioteka.exception.NetinkamaIvestisException;
import biblioteka.exception.NeturiTeisesException;
import biblioteka.model.Leidinys;
import biblioteka.model.Naudotojas;
import biblioteka.model.Paskola;
import biblioteka.model.Veiksmas;

import java.sql.SQLException;
import java.util.List;

/**
 * Bibliotekos taisyklės: kas ką gali daryti ir kas nutinka su leidiniais bei paskolomis.
 * Duomenų bazę pasiekia tik per DAO klases.
 */
public class Biblioteka {

    private final NaudotojasDao naudotojasDao = new NaudotojasDao();
    private final LeidinysDao leidinysDao = new LeidinysDao();
    private final PaskolaDao paskolaDao = new PaskolaDao();

    /** Patikrina prisijungimo duomenis ir grąžina naudotoją. */
    public Naudotojas prisijungti(String prisijungimoVardas, String slaptazodis) throws SQLException {
        Naudotojas n = naudotojasDao.rastiPagalPrisijungimoVarda(prisijungimoVardas);
        if (n == null || !n.patikrintiSlaptazodi(slaptazodis)) {
            // tas pats pranešimas abiem atvejais, kad neišduotume, ar toks vardas egzistuoja
            throw new NetinkamaIvestisException("Neteisingas prisijungimo vardas arba slaptažodis.");
        }
        return n;
    }

    public List<Leidinys> ieskoti(Naudotojas kas, String tekstas) throws SQLException {
        tikrintiTeise(kas, Veiksmas.PERZIURETI_KNYGAS);
        return leidinysDao.ieskoti(tekstas);
    }

    /** Skaitytojas rezervuoja leidinį sau. Rezervuotas egzempliorius laikinai nebelaisvas. */
    public Paskola rezervuoti(Naudotojas kas, Leidinys leidinys) throws SQLException {
        tikrintiTeise(kas, Veiksmas.REZERVUOTI_KNYGA);
        paimtiEgzemplioriu(leidinys);
        Paskola p = Paskola.rezervuoti(leidinys, kas);
        paskolaDao.issaugoti(p);
        return p;
    }

    /** Bibliotekininkas išduoda leidinį iš karto (be rezervacijos). */
    public Paskola skolinti(Naudotojas darbuotojas, Naudotojas skaitytojas, Leidinys leidinys)
            throws SQLException {
        tikrintiTeise(darbuotojas, Veiksmas.SKOLINTI);
        paimtiEgzemplioriu(leidinys);
        Paskola p = new Paskola(leidinys, skaitytojas);
        paskolaDao.issaugoti(p);
        return p;
    }

    /** Bibliotekininkas patvirtina rezervaciją: leidinys išduodamas. */
    public void patvirtinti(Naudotojas darbuotojas, Paskola paskola) throws SQLException {
        tikrintiTeise(darbuotojas, Veiksmas.SKOLINTI);
        paskola.patvirtinti();
        paskolaDao.atnaujinti(paskola);
    }

    /** Rezervaciją gali atšaukti pats skaitytojas (tik savo) arba bibliotekininkas. */
    public void atsaukti(Naudotojas kas, Paskola paskola) throws SQLException {
        boolean savo = paskola.getNaudotojas().getId() == kas.getId();
        if (!savo && !kas.turiTeise(Veiksmas.SKOLINTI)) {
            throw new NeturiTeisesException("Galite atšaukti tik savo rezervaciją.");
        }
        paskola.atsaukti();
        grazintiEgzemplioriu(paskola.getLeidinys());
        paskolaDao.atnaujinti(paskola);
    }

    public void grazinti(Naudotojas darbuotojas, Paskola paskola) throws SQLException {
        tikrintiTeise(darbuotojas, Veiksmas.PRIIMTI_GRAZINIMA);
        paskola.grazinti();
        grazintiEgzemplioriu(paskola.getLeidinys());
        paskolaDao.atnaujinti(paskola);
    }

    public List<Paskola> veluojancios(Naudotojas kas) throws SQLException {
        tikrintiTeise(kas, Veiksmas.PERZIURETI_VELUOJANCIAS);
        return paskolaDao.rastiVeluojancias();
    }

    public List<Paskola> manoPaskolos(Naudotojas kas) throws SQLException {
        tikrintiTeise(kas, Veiksmas.PERZIURETI_SAVO_PASKOLAS);
        return paskolaDao.rastiPagalNaudotoja(kas.getId());
    }

    // ---------- pagalbiniai metodai ----------

    private void tikrintiTeise(Naudotojas kas, Veiksmas veiksmas) {
        if (!kas.turiTeise(veiksmas)) {
            throw new NeturiTeisesException(
                    kas.getVisasVardas() + " (" + kas.getRole() + ") neturi teisės atlikti veiksmo " + veiksmas);
        }
    }

    private void paimtiEgzemplioriu(Leidinys leidinys) throws SQLException {
        if (!leidinys.arLaisvas()) {
            throw new KnygaNeprieinamaException("Nėra laisvų egzempliorių: " + leidinys);
        }
        leidinys.setEgzemplioriai(leidinys.getEgzemplioriai() - 1);
        leidinysDao.atnaujintiEgzemplioriai(leidinys);
    }

    private void grazintiEgzemplioriu(Leidinys leidinys) throws SQLException {
        leidinys.setEgzemplioriai(leidinys.getEgzemplioriai() + 1);
        leidinysDao.atnaujintiEgzemplioriai(leidinys);
    }


}