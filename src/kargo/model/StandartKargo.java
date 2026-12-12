package kargo.model;

import kargo.istisna.GecersizKargoException;

public class StandartKargo extends Kargo {

    public StandartKargo(Kisi gonderici, Kisi alici, double agirlik) throws GecersizKargoException {
        super(gonderici, alici, agirlik);
    }

    public StandartKargo(Kisi gonderici, Kisi alici, double agirlik, double desi) throws GecersizKargoException {
        super(gonderici, alici, agirlik, desi);
    }

    public StandartKargo(String takipNo, Kisi gonderici, Kisi alici, double agirlik, double desi) throws GecersizKargoException {
        super(takipNo, gonderici, alici, agirlik, desi);
    }

    @Override
    public KargoTuru getKargoTuru() {
        return KargoTuru.STANDART;
    }

    @Override
    public double ucretHesapla() {
        return TABAN_UCRET + ucretlendirmeOlcusu() * KG_DESI_UCRETI;
    }
}
