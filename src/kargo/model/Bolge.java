package kargo.model;

import java.util.Locale;

/** Türkiye'nin 7 coğrafi bölgesi; hedef şehre göre kargonun gideceği hattı belirler. */
public enum Bolge {
    MARMARA("İstanbul", "Bursa", "Kocaeli", "Tekirdağ", "Balıkesir", "Çanakkale", "Edirne", "Sakarya", "Yalova", "Bilecik", "Kırklareli"),
    EGE("İzmir", "Manisa", "Aydın", "Denizli", "Muğla", "Afyonkarahisar", "Kütahya", "Uşak"),
    AKDENIZ("Antalya", "Adana", "Mersin", "Hatay", "Isparta", "Burdur", "Kahramanmaraş", "Osmaniye"),
    IC_ANADOLU("Ankara", "Konya", "Kayseri", "Eskişehir", "Sivas", "Yozgat", "Aksaray", "Niğde", "Nevşehir", "Kırşehir", "Kırıkkale", "Karaman", "Çankırı"),
    KARADENIZ("Samsun", "Trabzon", "Ordu", "Giresun", "Rize", "Artvin", "Zonguldak", "Kastamonu", "Sinop", "Tokat", "Amasya", "Çorum", "Düzce", "Bolu", "Bartın", "Karabük", "Gümüşhane", "Bayburt"),
    DOGU_ANADOLU("Erzurum", "Van", "Malatya", "Elazığ", "Erzincan", "Kars", "Ağrı", "Muş", "Bitlis", "Bingöl", "Tunceli", "Ardahan", "Iğdır", "Hakkari"),
    GUNEYDOGU_ANADOLU("Gaziantep", "Şanlıurfa", "Diyarbakır", "Mardin", "Batman", "Adıyaman", "Siirt", "Şırnak", "Kilis");

    private static final Locale TR = Locale.forLanguageTag("tr");
    private final String[] sehirler;

    Bolge(String... sehirler) {
        this.sehirler = sehirler;
    }

    public String[] getSehirler() {
        return sehirler.clone();
    }

    /** Şehir adından bölgeyi bulur; bulunamazsa null döner. */
    public static Bolge sehirdenBul(String sehir) {
        String dogru = sehirAdiDuzelt(sehir);
        if (dogru == null) {
            return null;
        }
        for (Bolge bolge : values()) {
            for (String s : bolge.sehirler) {
                if (s.equals(dogru)) {
                    return bolge;
                }
            }
        }
        return null;
    }

    /**
     * Girilen şehir adını resmi yazımına çevirir ("istanbul", "ISTANBUL" -> "İstanbul").
     * Tanımsız şehirde null döner.
     */
    public static String sehirAdiDuzelt(String sehir) {
        if (sehir == null) {
            return null;
        }
        String aranan = sadelestir(sehir);
        for (Bolge bolge : values()) {
            for (String s : bolge.sehirler) {
                if (sadelestir(s).equals(aranan)) {
                    return s;
                }
            }
        }
        return null;
    }

    /** Türkçe karakterleri ve büyük/küçük harfi yok sayarak karşılaştırma anahtarı üretir. */
    private static String sadelestir(String metin) {
        String kucuk = metin.trim().toLowerCase(TR);
        StringBuilder sb = new StringBuilder(kucuk.length());
        for (char c : kucuk.toCharArray()) {
            switch (c) {
                case 'ı': case 'i': sb.append('i'); break;
                case 'ğ': sb.append('g'); break;
                case 'ü': sb.append('u'); break;
                case 'ş': sb.append('s'); break;
                case 'ö': sb.append('o'); break;
                case 'ç': sb.append('c'); break;
                case '̇': break; // "İ".toLowerCase() sonrası kalan nokta işareti
                default: sb.append(c);
            }
        }
        return sb.toString();
    }
}
