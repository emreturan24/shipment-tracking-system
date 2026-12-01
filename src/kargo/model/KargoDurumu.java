package kargo.model;

public enum KargoDurumu {
    KABUL_EDILDI("Kabul Edildi"),
    AYRISTIRILDI("Ayrıştırıldı"),
    SEVK_EDILDI("Sevk Edildi"),
    TESLIM_EDILDI("Teslim Edildi");

    private final String aciklama;

    KargoDurumu(String aciklama) {
        this.aciklama = aciklama;
    }

    public String getAciklama() {
        return aciklama;
    }
}
