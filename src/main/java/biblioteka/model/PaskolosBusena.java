package biblioteka.model;

/** Paskolos gyvavimo etapai: rezervacija -> paskola -> grąžinimas (arba rezervacijos atšaukimas). */
public enum PaskolosBusena {
    REZERVUOTA,
    PASKOLINTA,
    GRAZINTA,
    ATSAUKTA
}
