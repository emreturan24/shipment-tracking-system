package kargo.istisna;

/** Ağırlık, desi, şehir gibi alanlar geçersiz olduğunda fırlatılır. */
public class GecersizKargoException extends KargoException {
    public GecersizKargoException(String mesaj) {
        super(mesaj);
    }
}
