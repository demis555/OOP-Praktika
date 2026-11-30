package biblioteka.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Leidinio rezervacija arba paskolinimas vienam naudotojui. */
public class Paskola {

    private int id;
    private final Leidinys leidinys;
    private final Naudotojas naudotojas;
    private PaskolosBusena busena;
    private LocalDate paemimoData;   // null, kol tik rezervuota
    private LocalDate terminas;      // null, kol tik rezervuota
    private LocalDate grazinimoData; // null, kol leidinys negrąžintas

    /** Leidinys paskolinamas iš karto (pvz., skaitytojas atėjo prie bibliotekininko stalo). */
    public Paskola(Leidinys leidinys, Naudotojas naudotojas) {
        this.leidinys = leidinys;
        this.naudotojas = naudotojas;
        this.busena = PaskolosBusena.PASKOLINTA;
        this.paemimoData = LocalDate.now();
        this.terminas = paemimoData.plusDays(leidinys.getSkolinimoDienos());
    }

    /** Nauja rezervacija: dar nėra nei paėmimo datos, nei termino. */
    public static Paskola rezervuoti(Leidinys leidinys, Naudotojas naudotojas) {
        return new Paskola(0, leidinys, naudotojas, PaskolosBusena.REZERVUOTA, null, null, null);
    }

    /** Pilnas konstruktorius skaitant iš duomenų bazės. */
    public Paskola(int id, Leidinys leidinys, Naudotojas naudotojas, PaskolosBusena busena,
                   LocalDate paemimoData, LocalDate terminas, LocalDate grazinimoData) {
        this.id = id;
        this.leidinys = leidinys;
        this.naudotojas = naudotojas;
        this.busena = busena;
        this.paemimoData = paemimoData;
        this.terminas = terminas;
        this.grazinimoData = grazinimoData;
    }

    /** Sutrumpintas konstruktorius be būsenos: ją nustato pagal tai, ar yra grąžinimo data. */
    public Paskola(int id, Leidinys leidinys, Naudotojas naudotojas,
                   LocalDate paemimoData, LocalDate terminas, LocalDate grazinimoData) {
        this(id, leidinys, naudotojas,
                grazinimoData != null ? PaskolosBusena.GRAZINTA : PaskolosBusena.PASKOLINTA,
                paemimoData, terminas, grazinimoData);
    }

    /** Bibliotekininkas patvirtina rezervaciją: leidinys išduodamas, nustatomas terminas. */
    public void patvirtinti() {
        if (busena != PaskolosBusena.REZERVUOTA) {
            throw new IllegalStateException("Patvirtinti galima tik rezervaciją.");
        }
        busena = PaskolosBusena.PASKOLINTA;
        paemimoData = LocalDate.now();
        terminas = paemimoData.plusDays(leidinys.getSkolinimoDienos());
    }

    public void atsaukti() {
        if (busena != PaskolosBusena.REZERVUOTA) {
            throw new IllegalStateException("Atšaukti galima tik rezervaciją.");
        }
        busena = PaskolosBusena.ATSAUKTA;
    }

    public void grazinti() {
        if (busena != PaskolosBusena.PASKOLINTA) {
            throw new IllegalStateException("Grąžinti galima tik paskolintą leidinį.");
        }
        busena = PaskolosBusena.GRAZINTA;
        grazinimoData = LocalDate.now();
    }

    public boolean arGrazinta() {
        return busena == PaskolosBusena.GRAZINTA;
    }

    /** Vėluoja, jei leidinys paskolintas ir terminas jau praėjo. */
    public boolean arVeluoja() {
        return busena == PaskolosBusena.PASKOLINTA && LocalDate.now().isAfter(terminas);
    }

    public long veluojaDienu() {
        return arVeluoja() ? ChronoUnit.DAYS.between(terminas, LocalDate.now()) : 0;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Leidinys getLeidinys() {
        return leidinys;
    }

    public Naudotojas getNaudotojas() {
        return naudotojas;
    }

    public PaskolosBusena getBusena() {
        return busena;
    }

    public LocalDate getPaemimoData() {
        return paemimoData;
    }

    public LocalDate getTerminas() {
        return terminas;
    }

    public LocalDate getGrazinimoData() {
        return grazinimoData;
    }

    @Override
    public String toString() {
        return leidinys + " -> " + naudotojas.getVisasVardas() + ", " + busena
                + (terminas != null ? ", terminas " + terminas : "");
    }
}
