package biblioteka.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class SlaptazodziaiTest {

    @Test
    @DisplayName("Ta pati druska ir slaptažodis visada duoda tą patį hash'ą")
    void hash_pastovus() {
        assertEquals(Slaptazodziai.hash("druska", "labas123"), Slaptazodziai.hash("druska", "labas123"));
    }

    @Test
    @DisplayName("Skirtinga druska duoda skirtingą hash'ą net su tuo pačiu slaptažodžiu")
    void hash_priklausoNuoDruskos() {
        assertNotEquals(Slaptazodziai.hash("druska1", "labas123"), Slaptazodziai.hash("druska2", "labas123"));
    }

    @Test
    @DisplayName("Skirtingi slaptažodžiai duoda skirtingus hash'us")
    void hash_priklausoNuoSlaptazodzio() {
        assertNotEquals(Slaptazodziai.hash("druska", "labas123"), Slaptazodziai.hash("druska", "labas124"));
    }

    @Test
    @DisplayName("SHA-256 hash'as yra 64 simbolių")
    void hash_ilgis() {
        assertEquals(64, Slaptazodziai.hash("druska", "labas123").length());
    }

    @Test
    @DisplayName("Kiekviena sugeneruota druska skirtinga")
    void druska_skirtinga() {
        assertNotEquals(Slaptazodziai.sukurtiDruska(), Slaptazodziai.sukurtiDruska());
    }
}