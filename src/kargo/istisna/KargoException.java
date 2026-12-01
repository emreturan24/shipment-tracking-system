package kargo.istisna;

/** Projedeki tüm özel hataların ortak atası. */
public class KargoException extends Exception {
    public KargoException(String mesaj) {
        super(mesaj);
    }

    public KargoException(String mesaj, Throwable sebep) {
        super(mesaj, sebep);
    }
}
