package kargo.model;

import kargo.istisna.GecersizKargoException;

/** Sıcaklık kontrollü taşınan kargo (gıda, ilaç); bozulmaması için öncelikli işlenir. */
public class SogukZincirKargo extends Kargo {
    public static final double MIN_SICAKLIK = -30.0;
    public static final double MAKS_SICAKLIK = 15.0;
    private static final double SOGUTMA_UCRETI = 60.0;
    private static final double DONUK_EK_UCRETI = 40.0;

    private double saklamaSicakligi; // °C

    public SogukZincirKargo(Kisi gonderici, Kisi alici, double agirlik, double desi, double saklamaSicakligi) throws GecersizKargoException {
        super(gonderici, alici, agirlik, desi);
        setSaklamaSicakligi(saklamaSicakligi);
    }

    public SogukZincirKargo(String takipNo, Kisi gonderici, Kisi alici, double agirlik, double desi, double saklamaSicakligi) throws GecersizKargoException {
        super(takipNo, gonderici, alici, agirlik, desi);
        setSaklamaSicakligi(saklamaSicakligi);
    }

    public double getSaklamaSicakligi() {
        return saklamaSicakligi;
    }

    public void setSaklamaSicakligi(double saklamaSicakligi) throws GecersizKargoException {
        if (!(saklamaSicakligi >= MIN_SICAKLIK && saklamaSicakligi <= MAKS_SICAKLIK)) {
            throw new GecersizKargoException("Saklama sıcaklığı " + MIN_SICAKLIK + " ile " + MAKS_SICAKLIK
                    + " °C arasında olmalı: " + saklamaSicakligi);
        }
        this.saklamaSicakligi = saklamaSicakligi;
    }

    /** Sıfırın altında saklanan (donuk) ürün mü? */
    public boolean donukMu() {
        return saklamaSicakligi < 0;
    }

    @Override
    public KargoTuru getKargoTuru() {
        return KargoTuru.SOGUK_ZINCIR;
    }

    @Override
    public double ucretHesapla() {
        return TABAN_UCRET + ucretlendirmeOlcusu() * KG_DESI_UCRETI + SOGUTMA_UCRETI
                + (donukMu() ? DONUK_EK_UCRETI : 0);
    }

    @Override
    public int oncelik() {
        return 8;
    }

    @Override
    public String ekBilgi() {
        return String.valueOf(saklamaSicakligi);
    }
}
