package biblioteka.model;

import biblioteka.exception.NetinkamaIvestisException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeidinysTest {

    private static Knyga knyga() {
        return new Knyga("Rojus", 2019, 3, "Jonas Petraitis", "978-609-01-3456-7", "Romanas");
    }

    @Test
    @DisplayName("Polimorfizmas: knyga skolinama 30 dienų, žurnalas 7")
    void skolinimoDienos() {
        List<Leidinys> leidiniai = List.of(knyga(), new Zurnalas("Mokslas ir gyvenimas", 2024, 5, 11));
        assertEquals(30, leidiniai.get(0).getSkolinimoDienos());
        assertEquals(7, leidiniai.get(1).getSkolinimoDienos());
    }

    @Test
    @DisplayName("Tipas, kuris saugomas duomenų bazėje")
    void tipas() {
        assertEquals("KNYGA", knyga().getTipas());
        assertEquals("ZURNALAS", new Zurnalas("Žmonės", 2026, 1, 48).getTipas());
    }

    @Test
    @DisplayName("ISBN išsaugomas be brūkšnelių")
    void isbnBeBruksneliu() {
        assertEquals("9786090134567", knyga().getIsbn());
    }

    @Test
    @DisplayName("Perkrautas konstruktorius be id nustato id = 0")
    void perkrautasKonstruktorius() {
        assertEquals(0, knyga().getId());
        Knyga isDb = new Knyga(7, "Rojus", 2019, 3, "Jonas Petraitis", "9786090134567", null);
        assertEquals(7, isDb.getId());
    }

    @Test
    @DisplayName("Leidinys laisvas tik jei yra egzempliorių")
    void arLaisvas() {
        Knyga k = knyga();
        assertTrue(k.arLaisvas());
        k.setEgzemplioriai(0);
        assertFalse(k.arLaisvas());
    }

    @Test
    @DisplayName("Neteisingi duomenys atmetami kuriant leidinį")
    void neteisingiDuomenys() {
        assertThrows(NetinkamaIvestisException.class,
                () -> new Knyga("", 2019, 3, "Autorius", "978-609-01-3456-7", null));
        assertThrows(NetinkamaIvestisException.class,
                () -> new Knyga("Rojus", 2019, -1, "Autorius", "978-609-01-3456-7", null));
        assertThrows(NetinkamaIvestisException.class,
                () -> new Knyga("Rojus", 2019, 3, "Autorius", "123", null));
        assertThrows(NetinkamaIvestisException.class,
                () -> new Zurnalas("Žmonės", 2026, 1, 0));
    }
}