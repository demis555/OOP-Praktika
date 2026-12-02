package biblioteka.util;

import biblioteka.exception.NetinkamaIvestisException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidatoriusTest {

    @Test
    @DisplayName("Tekstas be tarpų pradžioje ir gale grąžinamas apkarpytas")
    void neTuscia_apkarpoTarpus() {
        assertEquals("Jonas", Validatorius.tikrintiNeTuscia("Vardas", "  Jonas  "));
    }

    @Test
    @DisplayName("Tuščias, tarpų ir null tekstas atmetamas")
    void neTuscia_atmetaTuscius() {
        assertThrows(NetinkamaIvestisException.class, () -> Validatorius.tikrintiNeTuscia("Vardas", ""));
        assertThrows(NetinkamaIvestisException.class, () -> Validatorius.tikrintiNeTuscia("Vardas", "   "));
        assertThrows(NetinkamaIvestisException.class, () -> Validatorius.tikrintiNeTuscia("Vardas", null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ona@pastas.lt", "jonas.jonaitis@biblioteka.lt", "a+b@mail.example.com"})
    @DisplayName("Teisingi el. paštai priimami")
    void elPastas_teisingi(String elPastas) {
        assertEquals(elPastas, Validatorius.tikrintiElPasta(elPastas));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "a@b", "a@@b.lt", "@pastas.lt", "ona@pastas."})
    @DisplayName("Neteisingi el. paštai atmetami")
    void elPastas_neteisingi(String elPastas) {
        assertThrows(NetinkamaIvestisException.class, () -> Validatorius.tikrintiElPasta(elPastas));
    }

    @Test
    @DisplayName("ISBN: brūkšneliai pašalinami, priimami 13 ir 10 simbolių")
    void isbn_teisingi() {
        assertEquals("9786090134567", Validatorius.tikrintiIsbn("978-609-01-3456-7"));
        assertEquals("0306406152", Validatorius.tikrintiIsbn("0-306-40615-2"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"123", "abcdefghijklm", "978-609-01-3456", ""})
    @DisplayName("Neteisingi ISBN atmetami")
    void isbn_neteisingi(String isbn) {
        assertThrows(NetinkamaIvestisException.class, () -> Validatorius.tikrintiIsbn(isbn));
    }

    @Test
    @DisplayName("Slaptažodis turi būti bent 6 simbolių")
    void slaptazodis_ilgis() {
        assertThrows(NetinkamaIvestisException.class, () -> Validatorius.tikrintiSlaptazodi("12345"));
        assertThrows(NetinkamaIvestisException.class, () -> Validatorius.tikrintiSlaptazodi(null));
        assertEquals("123456", Validatorius.tikrintiSlaptazodi("123456"));
    }

    @Test
    @DisplayName("Leidimo metai: ne ankstesni nei 1400 ir ne ateityje")
    void metai_ribos() {
        assertEquals(2000, Validatorius.tikrintiMetus(2000));
        assertThrows(NetinkamaIvestisException.class, () -> Validatorius.tikrintiMetus(1399));
        assertThrows(NetinkamaIvestisException.class,
                () -> Validatorius.tikrintiMetus(Year.now().getValue() + 1));
    }

    @Test
    @DisplayName("Skaičių tikrinimas: teigiamas ir neneigiamas")
    void skaiciai() {
        assertEquals(5, Validatorius.tikrintiTeigiama("Numeris", 5));
        assertThrows(NetinkamaIvestisException.class, () -> Validatorius.tikrintiTeigiama("Numeris", 0));
        assertEquals(0, Validatorius.tikrintiNeNeigiama("Egzemplioriai", 0));
        assertThrows(NetinkamaIvestisException.class, () -> Validatorius.tikrintiNeNeigiama("Egzemplioriai", -1));
    }
}