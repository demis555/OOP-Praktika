package biblioteka.service;

import biblioteka.dao.LeidinysDao;
import biblioteka.dao.NaudotojasDao;
import biblioteka.dao.PaskolaDao;
import biblioteka.exception.KnygaNeprieinamaException;
import biblioteka.exception.NetinkamaIvestisException;
import biblioteka.exception.NeturiTeisesException;
import biblioteka.model.Knyga;
import biblioteka.model.Leidinys;
import biblioteka.model.Naudotojas;
import biblioteka.model.Paskola;
import biblioteka.model.Role;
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
    public void rezervuoti(Naudotojas kas, Leidinys leidinys) throws SQLException {
        tikrintiTeise(kas, Veiksmas.REZERVUOTI_KNYGA);
        paimtiEgzemplioriu(leidinys);
        paskolaDao.issaugoti(Paskola.rezervuoti(leidinys, kas));
    }

    /** Bibliotekininkas išduoda leidinį iš karto (be rezervacijos). */
    public Paskola skolinti(Naudotojas darbuotojas, Naudotojas skaitytojas, Leidinys leidinys)
            throws SQLException {
        tikrintiTeise(darbuotojas, Veiksmas.SKOLINTI);
        tikrintiNeSavo(darbuotojas, skaitytojas, "Negalima išduoti knygos pačiam sau.");
        paimtiEgzemplioriu(leidinys);
        Paskola p = new Paskola(leidinys, skaitytojas);
        paskolaDao.issaugoti(p);
        return p;
    }

    /** Bibliotekininkas patvirtina rezervaciją: leidinys išduodamas. */
    public void patvirtinti(Naudotojas darbuotojas, Paskola paskola) throws SQLException {
        tikrintiTeise(darbuotojas, Veiksmas.SKOLINTI);
        tikrintiNeSavo(darbuotojas, paskola.getNaudotojas(), "Negalima patvirtinti savo paties rezervacijos.");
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
        tikrintiNeSavo(darbuotojas, paskola.getNaudotojas(), "Negalima priimti savo paties grąžinimo.");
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

    /** Visos rezervacijos ir išduotos knygos: mato tie, kas gali skolinti. */
    public List<Paskola> aktyvios(Naudotojas kas) throws SQLException {
        tikrintiTeise(kas, Veiksmas.SKOLINTI);
        return paskolaDao.rastiAktyvias();
    }

    /** Naudotojų sąrašas: mato tie, kas gali valdyti skaitytojus. */
    public List<Naudotojas> naudotojai(Naudotojas kas) throws SQLException {
        tikrintiTeise(kas, Veiksmas.VALDYTI_SKAITYTOJUS);
        return naudotojasDao.visi();
    }

    /**
     * Sukuria naują naudotoją. Skaitytoją gali užregistruoti bibliotekininkas,
     * o darbuotojo ar administratoriaus paskyrą tik tas, kas turi teisę valdyti paskyras.
     */
    public Naudotojas registruoti(Naudotojas kas, String vardas, String pavarde, String elPastas,
                                  String prisijungimoVardas, String slaptazodis, Role role)
            throws SQLException {
        Veiksmas reikalinga = (role == Role.SKAITYTOJAS)
                ? Veiksmas.VALDYTI_SKAITYTOJUS
                : Veiksmas.VALDYTI_PASKYRAS;
        tikrintiTeise(kas, reikalinga);

        // Naujas objektas tikrina laukus (meta NetinkamaIvestisException) ir hash'ina slaptažodį
        Naudotojas n = Naudotojas.naujas(vardas, pavarde, elPastas, prisijungimoVardas, slaptazodis, role);

        if (naudotojasDao.rastiPagalPrisijungimoVarda(n.getPrisijungimoVardas()) != null) {
            throw new NetinkamaIvestisException("Toks prisijungimo vardas jau užimtas.");
        }
        if (naudotojasDao.rastiPagalElPasta(n.getElPastas()) != null) {
            throw new NetinkamaIvestisException("Šis el. paštas jau naudojamas.");
        }
        naudotojasDao.issaugoti(n);
        return n;
    }

    /** Pakeičia kito naudotojo rolę. Savo rolės keisti negalima, kad administratorius nepasiliktų be teisių. */
    public void keistiRole(Naudotojas kas, Naudotojas kitas, Role nauja) throws SQLException {
        tikrintiTeise(kas, Veiksmas.VALDYTI_PASKYRAS);
        if (kas.getId() == kitas.getId()) {
            throw new NetinkamaIvestisException("Negalima pakeisti savo paties rolės.");
        }
        kitas.setRole(nauja);
        naudotojasDao.atnaujintiRole(kitas);
    }

    public void pridetiLeidini(Naudotojas kas, Leidinys leidinys) throws SQLException {
        tikrintiTeise(kas, Veiksmas.VALDYTI_KNYGAS);
        tikrintiIsbnUnikalumas(leidinys);
        leidinysDao.issaugoti(leidinys);
    }

    public void redaguotiLeidini(Naudotojas kas, Leidinys leidinys) throws SQLException {
        tikrintiTeise(kas, Veiksmas.VALDYTI_KNYGAS);
        tikrintiIsbnUnikalumas(leidinys);
        leidinysDao.atnaujinti(leidinys);
    }

    /** Šalinti galima tik leidinį, kuris niekada nebuvo skolintas ar rezervuotas (kad nedingtų istorija). */
    public void salintiLeidini(Naudotojas kas, Leidinys leidinys) throws SQLException {
        tikrintiTeise(kas, Veiksmas.SALINTI_KNYGAS);
        if (paskolaDao.turiPaskolu(leidinys.getId())) {
            throw new NetinkamaIvestisException(
                    "Negalima šalinti: leidinys turi paskolų ar rezervacijų istoriją. "
                            + "Vietoj to galite nustatyti 0 egzempliorių.");
        }
        leidinysDao.salinti(leidinys.getId());
    }

    // ---------- pagalbiniai metodai ----------

    private void tikrintiTeise(Naudotojas kas, Veiksmas veiksmas) {
        if (!kas.turiTeise(veiksmas)) {
            throw new NeturiTeisesException(
                    kas.getVisasVardas() + " (" + kas.getRole() + ") neturi teisės atlikti veiksmo " + veiksmas);
        }
    }

    private void tikrintiNeSavo(Naudotojas darbuotojas, Naudotojas skaitytojas, String zinute) {
        if (darbuotojas.getId() == skaitytojas.getId()) {
            throw new NeturiTeisesException(zinute);
        }
    }

    /** Dvi skirtingos knygos negali turėti to paties ISBN. */
    private void tikrintiIsbnUnikalumas(Leidinys leidinys) throws SQLException {
        if (leidinys instanceof Knyga k) {
            Leidinys kitas = leidinysDao.rastiPagalIsbn(k.getIsbn());
            if (kitas != null && kitas.getId() != leidinys.getId()) {
                throw new NetinkamaIvestisException("Knyga su tokiu ISBN jau yra.");
            }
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