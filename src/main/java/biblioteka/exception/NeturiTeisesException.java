package biblioteka.exception;

/** Metama, kai naudotojas bando atlikti veiksmą, kurio jo rolė neleidžia. */
public class NeturiTeisesException extends RuntimeException {

    public NeturiTeisesException(String zinute) {
        super(zinute);
    }
}