package biblioteka.model;

import biblioteka.exception.NetinkamaIvestisException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NaudotojasTest {

    private Naudotojas ona;

    @BeforeEach
    void paruosti() {
        ona = Naudotojas.naujas("Ona", "Onaitė", "ona@pastas.lt", "ona", "labas123", Role.SKAITYTOJAS);
    }

    @Test
    @DisplayName("Teisingas slaptažodis tinka, neteisingas ne")
    void slaptazodzioTikrinimas() {
        assertTrue(ona.patikrintiSlaptazodi("labas123"));
        assertFalse(ona.patikrintiSlaptazodi("labas124"));
        assertFalse(ona.patikrintiSlaptazodi(""));
        assertFalse(ona.patikrintiSlaptazodi(null));
    }

    @Test
    @DisplayName("Slaptažodis nesaugomas atviru tekstu")
    void slaptazodisNeatviras() {
        assertNotEquals("labas123", ona.getSlaptazodzioHash());
    }

    @Test
    @DisplayName("Du naudotojai su tuo pačiu slaptažodžiu turi skirtingus hash'us")
    void skirtingiHashai() {
        Naudotojas kita = Naudotojas.naujas("Rasa", "Rasaitė", "rasa@pastas.lt", "rasa", "labas123", Role.SKAITYTOJAS);
        assertNotEquals(ona.getSlaptazodzioHash(), kita.getSlaptazodzioHash());
        assertNotEquals(ona.getDruska(), kita.getDruska());
    }

    @Test
    @DisplayName("Teisės perduodamos rolei")
    void teises() {
        assertTrue(ona.turiTeise(Veiksmas.REZERVUOTI_KNYGA));
        assertFalse(ona.turiTeise(Veiksmas.SKOLINTI));

        ona.setRole(Role.BIBLIOTEKININKAS);
        assertTrue(ona.turiTeise(Veiksmas.SKOLINTI));
    }

    @Test
    @DisplayName("Paveldėtas getVisasVardas() veikia")
    void visasVardas() {
        assertEquals("Ona Onaitė", ona.getVisasVardas());
    }

    @Test
    @DisplayName("Per trumpas slaptažodis, tuščias vardas ir blogas el. paštas atmetami")
    void neteisingiDuomenys() {
        assertThrows(NetinkamaIvestisException.class,
                () -> Naudotojas.naujas("Ona", "Onaitė", "ona@pastas.lt", "ona", "123", Role.SKAITYTOJAS));
        assertThrows(NetinkamaIvestisException.class,
                () -> Naudotojas.naujas("", "Onaitė", "ona@pastas.lt", "ona", "labas123", Role.SKAITYTOJAS));
        assertThrows(NetinkamaIvestisException.class,
                () -> Naudotojas.naujas("Ona", "Onaitė", "blogas-pastas", "ona", "labas123", Role.SKAITYTOJAS));
    }
}