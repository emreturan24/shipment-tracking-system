package kargo.istisna;

/** Ayrıştırma hattı kapasitesi dolduğunda fırlatılır. */
public class HatDoluException extends KargoException {
    public HatDoluException(String hatKodu, int kapasite) {
        super(hatKodu + " hattı dolu (kapasite: " + kapasite + ")");
    }
}
