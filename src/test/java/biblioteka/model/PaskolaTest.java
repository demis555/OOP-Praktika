package biblioteka.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaskolaTest {

    private Naudotojas ona;
    private Knyga knyga;
    private Zurnalas zurnalas;

    @BeforeEach
    void paruosti() {
        ona = Naudotojas.naujas("Ona", "Onaitė", "ona@pastas.lt", "ona", "labas123", Role.SKAITYTOJAS);
        knyga = new Knyga("Rojus", 2019, 3, "Jonas Petraitis", "978-609-01-3456-7", "Romanas");
        zurnalas = new Zurnalas("Mokslas ir gyvenimas", 2024, 5, 11);
    }

    @Test
    @DisplayName("Nauja paskola: būsena PASKOLINTA, terminas priklauso nuo leidinio tipo")
    void naujaPaskola() {
        Paskola knygosPaskola = new Paskola(knyga, ona);
        Paskola zurnaloPaskola = new Paskola(zurnalas, ona);

        assertEquals(PaskolosBusena.PASKOLINTA, knygosPaskola.getBusena());
        assertEquals(LocalDate.now().plusDays(30), knygosPaskola.getTerminas());
        assertEquals(LocalDate.now().plusDays(7), zurnaloPaskola.getTerminas());
    }

    @Test
    @DisplayName("Rezervacija neturi nei paėmimo datos, nei termino")
    void rezervacija() {
        Paskola p = Paskola.rezervuoti(knyga, ona);

        assertEquals(PaskolosBusena.REZERVUOTA, p.getBusena());
        assertNull(p.getPaemimoData());
        assertNull(p.getTerminas());
        assertFalse(p.arVeluoja());
    }

    @Test
    @DisplayName("Patvirtinus rezervaciją, nustatomi paėmimo data ir terminas")
    void patvirtinimas() {
        Paskola p = Paskola.rezervuoti(knyga, ona);
        p.patvirtinti();

        assertEquals(PaskolosBusena.PASKOLINTA, p.getBusena());
        assertEquals(LocalDate.now(), p.getPaemimoData());
        assertEquals(LocalDate.now().plusDays(30), p.getTerminas());
    }

    @Test
    @DisplayName("Atšaukti galima tik rezervaciją")
    void atsaukimas() {
        Paskola rezervacija = Paskola.rezervuoti(knyga, ona);
        rezervacija.atsaukti();
        assertEquals(PaskolosBusena.ATSAUKTA, rezervacija.getBusena());

        Paskola paskola = new Paskola(knyga, ona);
        assertThrows(IllegalStateException.class, paskola::atsaukti);
    }

    @Test
    @DisplayName("Grąžinus paskolą, būsena GRAZINTA ir yra grąžinimo data")
    void grazinimas() {
        Paskola p = new Paskola(knyga, ona);
        p.grazinti();

        assertTrue(p.arGrazinta());
        assertEquals(PaskolosBusena.GRAZINTA, p.getBusena());
        assertNotNull(p.getGrazinimoData());
    }

    @Test
    @DisplayName("Negalima grąžinti dukart ir negalima grąžinti rezervacijos")
    void neteisingasGrazinimas() {
        Paskola p = new Paskola(knyga, ona);
        p.grazinti();
        assertThrows(IllegalStateException.class, p::grazinti);

        Paskola rezervacija = Paskola.rezervuoti(knyga, ona);
        assertThrows(IllegalStateException.class, rezervacija::grazinti);
    }

    @Test
    @DisplayName("Paskola vėluoja, kai terminas praėjo, ir dienos skaičiuojamos teisingai")
    void veluojanti() {
        LocalDate dabar = LocalDate.now();
        Paskola p = new Paskola(1, knyga, ona, PaskolosBusena.PASKOLINTA,
                dabar.minusDays(40), dabar.minusDays(10), null);

        assertTrue(p.arVeluoja());
        assertEquals(10, p.veluojaDienu());
    }

    @Test
    @DisplayName("Grąžinta paskola nebevėluoja")
    void grazintaNeveluoja() {
        LocalDate dabar = LocalDate.now();
        Paskola p = new Paskola(1, knyga, ona, PaskolosBusena.PASKOLINTA,
                dabar.minusDays(40), dabar.minusDays(10), null);
        p.grazinti();

        assertFalse(p.arVeluoja());
        assertEquals(0, p.veluojaDienu());
    }

    @Test
    @DisplayName("Paskola, kurios terminas dar nepraėjo, nevėluoja")
    void neveluoja() {
        assertFalse(new Paskola(knyga, ona).arVeluoja());
    }
}