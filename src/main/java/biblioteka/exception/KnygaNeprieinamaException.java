package biblioteka.exception;

/** Metama, kai leidinio nebėra laisvų egzempliorių. */
public class KnygaNeprieinamaException extends RuntimeException {

    public KnygaNeprieinamaException(String zinute) {
        super(zinute);
    }
}