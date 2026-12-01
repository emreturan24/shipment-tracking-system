package kargo.servis;

import kargo.istisna.HatDoluException;
import kargo.model.Bolge;
import kargo.model.Kargo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Kargoların bekletildiği fiziksel ayrıştırma bandı / çıkış kapısı. */
public class AyristirmaHatti {
    private final String kod;
    private final String aciklama;
    private final Bolge bolge;      // hassas hat için null
    private final int kapasite;
    private final List<Kargo> bant = new ArrayList<>();

    public AyristirmaHatti(String kod, String aciklama, Bolge bolge, int kapasite) {
        if (kapasite <= 0) {
            throw new IllegalArgumentException("Kapasite pozitif olmalı.");
        }
        this.kod = kod;
        this.aciklama = aciklama;
        this.bolge = bolge;
        this.kapasite = kapasite;
    }

    /** Bölge hattı için kısa kurucu (overloading). */
    public AyristirmaHatti(Bolge bolge, int kapasite) {
        this("HAT-" + bolge.name(), bolge.name() + " bölgesi çıkışı", bolge, kapasite);
    }

    /** Kargoyu bandın önceliğe uygun konumuna yerleştirir. */
    public void ekle(Kargo kargo) throws HatDoluException {
        if (doluMu()) {
            throw new HatDoluException(kod, kapasite);
        }
        int konum = 0;
        while (konum < bant.size() && bant.get(konum).oncelik() >= kargo.oncelik()) {
            konum++;
        }
        bant.add(konum, kargo);
        kargo.setHatKodu(kod);
    }

    public boolean cikar(Kargo kargo) {
        return bant.remove(kargo);
    }

    /** Banttaki tüm kargoları boşaltıp döndürür. */
    public List<Kargo> bosalt() {
        List<Kargo> cikan = new ArrayList<>(bant);
        bant.clear();
        return cikan;
    }

    public boolean doluMu() {
        return bant.size() >= kapasite;
    }

    public double dolulukOrani() {
        return 100.0 * bant.size() / kapasite;
    }

    public String getKod() {
        return kod;
    }

    public String getAciklama() {
        return aciklama;
    }

    public Bolge getBolge() {
        return bolge;
    }

    public int getKapasite() {
        return kapasite;
    }

    public int getKargoSayisi() {
        return bant.size();
    }

    public List<Kargo> getKargolar() {
        return Collections.unmodifiableList(bant);
    }

    @Override
    public String toString() {
        return String.format("%-24s %-32s %3d/%-3d (%%%5.1f)", kod, aciklama, bant.size(), kapasite, dolulukOrani());
    }
}
