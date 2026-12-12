package kargo.model;

import kargo.istisna.GecersizKargoException;

import java.util.Locale;

/** Kargo türleri; görünen adı ve varsa türe özel ek alanın tanımını taşır. */
public enum KargoTuru {
    STANDART("Standart"),
    EKSPRES("Ekspres"),
    KIRILABILIR("Kırılabilir", "Beyan değeri (TL)", 0),
    SOGUK_ZINCIR("Soğuk Zincir", "Saklama sıcaklığı (°C)", 4);

    private final String gorunenAd;
    private final String ekAlanEtiketi; // ek alanı olmayan türlerde null
    private final double varsayilanEkDeger;

    KargoTuru(String gorunenAd) {
        this(gorunenAd, null, 0);
    }

    KargoTuru(String gorunenAd, String ekAlanEtiketi, double varsayilanEkDeger) {
        this.gorunenAd = gorunenAd;
        this.ekAlanEtiketi = ekAlanEtiketi;
        this.varsayilanEkDeger = varsayilanEkDeger;
    }

    /** Metinden (ör. CSV alanı) türü bulur. */
    public static KargoTuru bul(String metin) throws GecersizKargoException {
        String aranan = metin == null ? "" : metin.trim().toUpperCase(Locale.ROOT);
        for (KargoTuru t : values()) {
            if (t.name().equals(aranan)) {
                return t;
            }
        }
        throw new GecersizKargoException("Geçersiz kargo türü: " + metin);
    }

    public String getGorunenAd() {
        return gorunenAd;
    }

    public boolean ekAlanVar() {
        return ekAlanEtiketi != null;
    }

    public String getEkAlanEtiketi() {
        return ekAlanEtiketi;
    }

    public double getVarsayilanEkDeger() {
        return varsayilanEkDeger;
    }
}
