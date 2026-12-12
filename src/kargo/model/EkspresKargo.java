package kargo.model;

import kargo.istisna.GecersizKargoException;

/** Aynı gün / ertesi gün teslim; ayrıştırmada önceliklidir. */
public class EkspresKargo extends Kargo {
    private static final double EKSPRES_CARPANI = 1.5;
    private static final double EKSPRES_SABIT = 40.0;

    public EkspresKargo(Kisi gonderici, Kisi alici, double agirlik) throws GecersizKargoException {
        super(gonderici, alici, agirlik);
    }

    public EkspresKargo(Kisi gonderici, Kisi alici, double agirlik, double desi) throws GecersizKargoException {
        super(gonderici, alici, agirlik, desi);
    }

    public EkspresKargo(String takipNo, Kisi gonderici, Kisi alici, double agirlik, double desi) throws GecersizKargoException {
        super(takipNo, gonderici, alici, agirlik, desi);
    }

    @Override
    public KargoTuru getKargoTuru() {
        return KargoTuru.EKSPRES;
    }

    @Override
    public double ucretHesapla() {
        return (TABAN_UCRET + ucretlendirmeOlcusu() * KG_DESI_UCRETI) * EKSPRES_CARPANI + EKSPRES_SABIT;
    }

    @Override
    public int oncelik() {
        return 10;
    }
}
