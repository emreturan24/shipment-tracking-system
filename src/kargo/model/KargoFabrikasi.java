package kargo.model;

import kargo.istisna.GecersizKargoException;

/**
 * Türe göre doğru Kargo alt sınıfını oluşturan tek yer (Factory).
 * Yeni bir tür eklendiğinde nesne üretimi yalnızca burada değişir.
 * {@code ekDeger}: kırılabilirde beyan değeri, soğuk zincirde sıcaklık; diğer türlerde kullanılmaz.
 */
public final class KargoFabrikasi {
    private KargoFabrikasi() {
    }

    /** Yeni kargo: takip numarası otomatik verilir. */
    public static Kargo olustur(KargoTuru tur, Kisi gonderici, Kisi alici, double agirlik, double desi, double ekDeger)
            throws GecersizKargoException {
        switch (tur) {
            case STANDART:
                return new StandartKargo(gonderici, alici, agirlik, desi);
            case EKSPRES:
                return new EkspresKargo(gonderici, alici, agirlik, desi);
            case KIRILABILIR:
                return new KirilabilirKargo(gonderici, alici, agirlik, desi, ekDeger);
            case SOGUK_ZINCIR:
                return new SogukZincirKargo(gonderici, alici, agirlik, desi, ekDeger);
            default:
                throw new GecersizKargoException("Desteklenmeyen kargo türü: " + tur);
        }
    }

    /** Overloading: takip numarası belli olan kargo (dosyadan yükleme, ücret önizleme). */
    public static Kargo olustur(String takipNo, KargoTuru tur, Kisi gonderici, Kisi alici, double agirlik, double desi,
                                double ekDeger) throws GecersizKargoException {
        switch (tur) {
            case STANDART:
                return new StandartKargo(takipNo, gonderici, alici, agirlik, desi);
            case EKSPRES:
                return new EkspresKargo(takipNo, gonderici, alici, agirlik, desi);
            case KIRILABILIR:
                return new KirilabilirKargo(takipNo, gonderici, alici, agirlik, desi, ekDeger);
            case SOGUK_ZINCIR:
                return new SogukZincirKargo(takipNo, gonderici, alici, agirlik, desi, ekDeger);
            default:
                throw new GecersizKargoException("Desteklenmeyen kargo türü: " + tur);
        }
    }
}
