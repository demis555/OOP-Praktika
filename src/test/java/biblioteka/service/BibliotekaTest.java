package biblioteka.service;

import biblioteka.dao.LeidinysDao;
import biblioteka.dao.NaudotojasDao;
import biblioteka.dao.PaskolaDao;
import biblioteka.db.Db;
import biblioteka.exception.KnygaNeprieinamaException;
import biblioteka.exception.NetinkamaIvestisException;
import biblioteka.exception.NeturiTeisesException;
import biblioteka.model.Knyga;
import biblioteka.model.Naudotojas;
import biblioteka.model.Paskola;
import biblioteka.model.PaskolosBusena;
import biblioteka.model.Role;
import biblioteka.model.Zurnalas;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Verslo taisyklių testai. Kiekvienas testas dirba su NAUJA laikina duomenų baze,
 * todėl tikras biblioteka.db failas neliečiamas.
 */
class BibliotekaTest {

    private final NaudotojasDao naudotojasDao = new NaudotojasDao();
    private final LeidinysDao leidinysDao = new LeidinysDao();
    private final PaskolaDao paskolaDao = new PaskolaDao();
    private final Biblioteka biblioteka = new Biblioteka();

    private Naudotojas admin;
    private Naudotojas biblio;
    private Naudotojas ona;
    private Naudotojas rasa;
    private Knyga knyga; // pradžioje 2 egzemplioriai

    @BeforeEach
    void paruosti(@TempDir Path katalogas) throws Exception {
        // Nukreipiame programą į laikiną DB failą ir sukuriame lenteles
        System.setProperty("biblioteka.db", katalogas.resolve("testas.db").toString());
        Db.init();

        admin = issaugoti("Jonas", "Jonaitis", "jonas@biblioteka.lt", "admin", Role.ADMIN);
        biblio = issaugoti("Petras", "Petraitis", "petras@biblioteka.lt", "biblio", Role.BIBLIOTEKININKAS);
        ona = issaugoti("Ona", "Onaitė", "ona@pastas.lt", "ona", Role.SKAITYTOJAS);
        rasa = issaugoti("Rasa", "Rasaitė", "rasa@pastas.lt", "rasa", Role.SKAITYTOJAS);

        knyga = new Knyga("Silva rerum", 2019, 2, "Kristina Sabaliauskaitė", "978-609-01-3456-7", "Romanas");
        leidinysDao.issaugoti(knyga);
    }

    @AfterEach
    void sutvarkyti() {
        System.clearProperty("biblioteka.db");
    }

    // ---------- pagalbiniai metodai ----------

    private Naudotojas issaugoti(String vardas, String pavarde, String elPastas, String prisijungimoVardas, Role role)
            throws SQLException {
        Naudotojas n = Naudotojas.naujas(vardas, pavarde, elPastas, prisijungimoVardas, "slaptazodis1", role);
        naudotojasDao.issaugoti(n);
        return n;
    }

    /** Pirma naudotojo paskola iš duomenų bazės (šviežias objektas). */
    private Paskola paskola(Naudotojas n) throws SQLException {
        return paskolaDao.rastiPagalNaudotoja(n.getId()).get(0);
    }

    /** Dabartinis knygos egzempliorių skaičius duomenų bazėje. */
    private int egzemplioriai() throws SQLException {
        return leidinysDao.rastiPagalId(knyga.getId()).getEgzemplioriai();
    }

    // ---------- prisijungimas ----------

    @Test
    @DisplayName("Prisijungimas su teisingais duomenimis grąžina naudotoją")
    void prisijungti_teisingi() throws Exception {
        Naudotojas n = biblioteka.prisijungti("ona", "slaptazodis1");
        assertEquals("ona", n.getPrisijungimoVardas());
        assertEquals(Role.SKAITYTOJAS, n.getRole());
    }

    @Test
    @DisplayName("Blogas slaptažodis ir nežinomas vardas duoda tą patį pranešimą")
    void prisijungti_neteisingi() {
        NetinkamaIvestisException blogasSlaptazodis = assertThrows(NetinkamaIvestisException.class,
                () -> biblioteka.prisijungti("ona", "klaida"));
        NetinkamaIvestisException nezinomasVardas = assertThrows(NetinkamaIvestisException.class,
                () -> biblioteka.prisijungti("nera", "slaptazodis1"));
        assertEquals(blogasSlaptazodis.getMessage(), nezinomasVardas.getMessage());
    }

    // ---------- rezervavimas ----------

    @Test
    @DisplayName("Rezervavimas sumažina laisvų egzempliorių skaičių ir sukuria rezervaciją")
    void rezervuoti_sumazinaEgzempliorius() throws Exception {
        biblioteka.rezervuoti(ona, knyga);

        assertEquals(1, egzemplioriai());
        Paskola p = paskola(ona);
        assertEquals(PaskolosBusena.REZERVUOTA, p.getBusena());
        assertEquals("Silva rerum", p.getLeidinys().getPavadinimas());
    }

    @Test
    @DisplayName("Kai laisvų egzempliorių nebėra, rezervuoti negalima")
    void rezervuoti_kaiNeraEgzemplioriu() throws Exception {
        biblioteka.rezervuoti(ona, knyga);
        biblioteka.rezervuoti(rasa, knyga);

        assertThrows(KnygaNeprieinamaException.class, () -> biblioteka.rezervuoti(ona, knyga));
        assertEquals(0, egzemplioriai());
    }

    @Test
    @DisplayName("Bibliotekininkas neturi teisės rezervuoti")
    void rezervuoti_bibliotekininkas() throws Exception {
        assertThrows(NeturiTeisesException.class, () -> biblioteka.rezervuoti(biblio, knyga));
        assertEquals(2, egzemplioriai());
    }

    // ---------- skolinimas ----------

    @Test
    @DisplayName("Skaitytojas negali skolinti, o egzempliorių skaičius nepasikeičia")
    void skolinti_skaitytojas() throws Exception {
        assertThrows(NeturiTeisesException.class, () -> biblioteka.skolinti(ona, rasa, knyga));
        assertEquals(2, egzemplioriai());
    }

    @Test
    @DisplayName("Darbuotojas negali išduoti knygos pats sau, o egzempliorių skaičius nepasikeičia")
    void skolinti_sau() throws Exception {
        assertThrows(NeturiTeisesException.class, () -> biblioteka.skolinti(biblio, biblio, knyga));
        assertEquals(2, egzemplioriai());
    }

    @Test
    @DisplayName("Bibliotekininkas išduoda knygą skaitytojui")
    void skolinti_skaitytojui() throws Exception {
        Paskola p = biblioteka.skolinti(biblio, ona, knyga);

        assertEquals(PaskolosBusena.PASKOLINTA, p.getBusena());
        assertEquals(LocalDate.now().plusDays(30), p.getTerminas());
        assertEquals(1, egzemplioriai());
        assertEquals(PaskolosBusena.PASKOLINTA, paskola(ona).getBusena());
    }

    // ---------- patvirtinimas, atšaukimas, grąžinimas ----------

    @Test
    @DisplayName("Bibliotekininkas patvirtina rezervaciją, ir ji tampa paskola")
    void patvirtinti() throws Exception {
        biblioteka.rezervuoti(ona, knyga);
        biblioteka.patvirtinti(biblio, paskola(ona));

        Paskola p = paskola(ona);
        assertEquals(PaskolosBusena.PASKOLINTA, p.getBusena());
        assertEquals(LocalDate.now().plusDays(30), p.getTerminas());
        assertEquals(1, egzemplioriai()); // egzempliorius buvo atimtas rezervuojant, antrą kartą neatimamas
    }

    @Test
    @DisplayName("Administratorius negali patvirtinti savo paties rezervacijos")
    void patvirtinti_savo() throws Exception {
        biblioteka.rezervuoti(admin, knyga);

        assertThrows(NeturiTeisesException.class, () -> biblioteka.patvirtinti(admin, paskola(admin)));
        assertEquals(PaskolosBusena.REZERVUOTA, paskola(admin).getBusena());
    }

    @Test
    @DisplayName("Skaitytojas negali patvirtinti rezervacijos")
    void patvirtinti_skaitytojas() throws Exception {
        biblioteka.rezervuoti(ona, knyga);
        assertThrows(NeturiTeisesException.class, () -> biblioteka.patvirtinti(rasa, paskola(ona)));
    }

    @Test
    @DisplayName("Savo rezervaciją atšaukti galima, egzempliorius grįžta")
    void atsaukti_savo() throws Exception {
        biblioteka.rezervuoti(ona, knyga);
        biblioteka.atsaukti(ona, paskola(ona));

        assertEquals(PaskolosBusena.ATSAUKTA, paskola(ona).getBusena());
        assertEquals(2, egzemplioriai());
    }

    @Test
    @DisplayName("Kito skaitytojo rezervacijos atšaukti negalima, bibliotekininkas gali")
    void atsaukti_kito() throws Exception {
        biblioteka.rezervuoti(ona, knyga);

        assertThrows(NeturiTeisesException.class, () -> biblioteka.atsaukti(rasa, paskola(ona)));
        assertEquals(PaskolosBusena.REZERVUOTA, paskola(ona).getBusena());

        biblioteka.atsaukti(biblio, paskola(ona));
        assertEquals(PaskolosBusena.ATSAUKTA, paskola(ona).getBusena());
    }

    @Test
    @DisplayName("Grąžinimas priimamas, egzempliorius grįžta")
    void grazinti() throws Exception {
        biblioteka.skolinti(biblio, ona, knyga);
        biblioteka.grazinti(biblio, paskola(ona));

        assertEquals(PaskolosBusena.GRAZINTA, paskola(ona).getBusena());
        assertNotNull(paskola(ona).getGrazinimoData());
        assertEquals(2, egzemplioriai());
    }

    @Test
    @DisplayName("Darbuotojas negali priimti savo paties grąžinimo")
    void grazinti_savo() throws Exception {
        biblioteka.skolinti(biblio, admin, knyga);

        assertThrows(NeturiTeisesException.class, () -> biblioteka.grazinti(admin, paskola(admin)));
        assertEquals(PaskolosBusena.PASKOLINTA, paskola(admin).getBusena());
        assertEquals(1, egzemplioriai());
    }

    // ---------- naudotojai ----------

    @Test
    @DisplayName("Bibliotekininkas registruoja tik skaitytojus, administratorius bet kokią rolę")
    void registruoti_teises() throws Exception {
        assertThrows(NeturiTeisesException.class, () -> biblioteka.registruoti(
                biblio, "Nauja", "Naujaitė", "nauja@pastas.lt", "nauja", "slaptazodis1", Role.BIBLIOTEKININKAS));
        assertDoesNotThrow(() -> biblioteka.registruoti(
                biblio, "Nauja", "Naujaitė", "nauja@pastas.lt", "nauja", "slaptazodis1", Role.SKAITYTOJAS));
        assertDoesNotThrow(() -> biblioteka.registruoti(
                admin, "Darb", "Darbaitis", "darb@pastas.lt", "darb", "slaptazodis1", Role.BIBLIOTEKININKAS));
    }

    @Test
    @DisplayName("Prisijungimo vardas ir el. paštas turi būti unikalūs")
    void registruoti_unikalumas() {
        assertThrows(NetinkamaIvestisException.class, () -> biblioteka.registruoti(
                admin, "Kita", "Kitaitė", "kita@pastas.lt", "ona", "slaptazodis1", Role.SKAITYTOJAS));
        assertThrows(NetinkamaIvestisException.class, () -> biblioteka.registruoti(
                admin, "Kita", "Kitaitė", "ona@pastas.lt", "kita", "slaptazodis1", Role.SKAITYTOJAS));
    }

    @Test
    @DisplayName("Administratorius keičia roles, bet ne savo")
    void keistiRole() throws Exception {
        biblioteka.keistiRole(admin, ona, Role.BIBLIOTEKININKAS);
        assertEquals(Role.BIBLIOTEKININKAS, naudotojasDao.rastiPagalId(ona.getId()).getRole());

        assertThrows(NetinkamaIvestisException.class, () -> biblioteka.keistiRole(admin, admin, Role.SKAITYTOJAS));
        assertThrows(NeturiTeisesException.class, () -> biblioteka.keistiRole(biblio, rasa, Role.ADMIN));
    }

    // ---------- leidiniai ----------

    @Test
    @DisplayName("Dvi knygos negali turėti to paties ISBN, bet pati knyga gali būti redaguojama")
    void isbnUnikalumas() {
        Knyga dublis = new Knyga("Kita knyga", 2020, 1, "Autorius", "978-609-01-3456-7", null);
        assertThrows(NetinkamaIvestisException.class, () -> biblioteka.pridetiLeidini(biblio, dublis));

        Knyga pakeista = new Knyga(knyga.getId(), "Silva rerum (2 leidimas)", 2020, 2,
                "Kristina Sabaliauskaitė", "978-609-01-3456-7", "Romanas");
        assertDoesNotThrow(() -> biblioteka.redaguotiLeidini(biblio, pakeista));
    }

    @Test
    @DisplayName("Šalinti leidinius gali tik administratorius, ir tik tuos, kurie neturi paskolų istorijos")
    void salintiLeidini() throws Exception {
        Zurnalas zurnalas = new Zurnalas("Žmonės", 2026, 3, 48);
        leidinysDao.issaugoti(zurnalas);

        assertThrows(NeturiTeisesException.class, () -> biblioteka.salintiLeidini(biblio, zurnalas));

        biblioteka.salintiLeidini(admin, zurnalas);
        assertNull(leidinysDao.rastiPagalId(zurnalas.getId()));

        biblioteka.rezervuoti(ona, knyga);
        assertThrows(NetinkamaIvestisException.class, () -> biblioteka.salintiLeidini(admin, knyga));
        assertNotNull(leidinysDao.rastiPagalId(knyga.getId()));
    }

    // ---------- vėluojančios paskolos ----------

    @Test
    @DisplayName("Vėluojančias paskolas mato darbuotojas, o skaitytojas ne")
    void veluojancios() throws Exception {
        Paskola veluojanti = new Paskola(0, knyga, ona, PaskolosBusena.PASKOLINTA,
                LocalDate.now().minusDays(40), LocalDate.now().minusDays(10), null);
        paskolaDao.issaugoti(veluojanti);
        assertEquals(1, biblioteka.veluojancios(biblio).size());
        assertThrows(NeturiTeisesException.class, () -> biblioteka.veluojancios(ona));
    }
}