package kargo.model;

import kargo.istisna.GecersizKargoException;

/** Kırılabilir / hassas eşya: sigortalıdır ve özel hatta işlenir. */
public class KirilabilirKargo extends Kargo {
    private static final double SIGORTA_ORANI = 0.02;
    private static final double AMBALAJ_UCRETI = 25.0;

    private double beyanDegeri;

    public KirilabilirKargo(Kisi gonderici, Kisi alici, double agirlik, double beyanDegeri) throws GecersizKargoException {
        this(gonderici, alici, agirlik, 0, beyanDegeri);
    }

    public KirilabilirKargo(Kisi gonderici, Kisi alici, double agirlik, double desi, double beyanDegeri) throws GecersizKargoException {
        super(gonderici, alici, agirlik, desi);
        setBeyanDegeri(beyanDegeri);
    }

    public KirilabilirKargo(String takipNo, Kisi gonderici, Kisi alici, double agirlik, double desi, double beyanDegeri) throws GecersizKargoException {
        super(takipNo, gonderici, alici, agirlik, desi);
        setBeyanDegeri(beyanDegeri);
    }

    public double getBeyanDegeri() {
        return beyanDegeri;
    }

    public void setBeyanDegeri(double beyanDegeri) throws GecersizKargoException {
        if (beyanDegeri < 0) {
            throw new GecersizKargoException("Beyan değeri negatif olamaz.");
        }
        this.beyanDegeri = beyanDegeri;
    }

    @Override
    public KargoTuru getKargoTuru() {
        return KargoTuru.KIRILABILIR;
    }

    @Override
    public double ucretHesapla() {
        return TABAN_UCRET + ucretlendirmeOlcusu() * KG_DESI_UCRETI + AMBALAJ_UCRETI + beyanDegeri * SIGORTA_ORANI;
    }

    @Override
    public boolean ozelHatGerekli() {
        return true;
    }

    @Override
    public int oncelik() {
        return 5;
    }

    @Override
    public String ekBilgi() {
        return String.valueOf(beyanDegeri);
    }
}
