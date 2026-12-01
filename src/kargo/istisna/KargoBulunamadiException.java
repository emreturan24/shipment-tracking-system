package kargo.istisna;

public class KargoBulunamadiException extends KargoException {
    public KargoBulunamadiException(String takipNo) {
        super("Kargo bulunamadı: " + takipNo);
    }
}
