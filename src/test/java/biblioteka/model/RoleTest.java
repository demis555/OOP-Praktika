package biblioteka.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleTest {

    @Test
    @DisplayName("Administratorius turi visas teises")
    void admin_turiVisas() {
        for (Veiksmas veiksmas : Veiksmas.values()) {
            assertTrue(Role.ADMIN.turiTeise(veiksmas), "ADMIN turi turėti teisę: " + veiksmas);
        }
    }

    @Test
    @DisplayName("Skaitytojas gali žiūrėti knygas, savo paskolas ir rezervuoti, bet ne skolinti")
    void skaitytojas_teises() {
        assertTrue(Role.SKAITYTOJAS.turiTeise(Veiksmas.PERZIURETI_KNYGAS));
        assertTrue(Role.SKAITYTOJAS.turiTeise(Veiksmas.PERZIURETI_SAVO_PASKOLAS));
        assertTrue(Role.SKAITYTOJAS.turiTeise(Veiksmas.REZERVUOTI_KNYGA));
        assertFalse(Role.SKAITYTOJAS.turiTeise(Veiksmas.SKOLINTI));
        assertFalse(Role.SKAITYTOJAS.turiTeise(Veiksmas.PRIIMTI_GRAZINIMA));
        assertFalse(Role.SKAITYTOJAS.turiTeise(Veiksmas.VALDYTI_PASKYRAS));
    }

    @Test
    @DisplayName("Bibliotekininkas skolina ir valdo knygas, bet nevaldo paskyrų")
    void bibliotekininkas_teises() {
        assertTrue(Role.BIBLIOTEKININKAS.turiTeise(Veiksmas.SKOLINTI));
        assertTrue(Role.BIBLIOTEKININKAS.turiTeise(Veiksmas.PRIIMTI_GRAZINIMA));
        assertTrue(Role.BIBLIOTEKININKAS.turiTeise(Veiksmas.VALDYTI_KNYGAS));
        assertFalse(Role.BIBLIOTEKININKAS.turiTeise(Veiksmas.VALDYTI_PASKYRAS));
        assertFalse(Role.BIBLIOTEKININKAS.turiTeise(Veiksmas.SALINTI_KNYGAS));
    }
}