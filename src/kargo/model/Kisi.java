package kargo.model;

import kargo.istisna.GecersizKargoException;

/** Gönderici veya alıcı bilgisi. */
public class Kisi {
    private String adSoyad;
    private String telefon;
    private String sehir;

    public Kisi(String adSoyad, String telefon, String sehir) throws GecersizKargoException {
        setAdSoyad(adSoyad);
        setTelefon(telefon);
        setSehir(sehir);
    }

    public String getAdSoyad() {
        return adSoyad;
    }

    public void setAdSoyad(String adSoyad) throws GecersizKargoException {
        if (adSoyad == null || adSoyad.trim().length() < 2) {
            throw new GecersizKargoException("Ad soyad en az 2 karakter olmalı.");
        }
        if (adSoyad.contains(";") || adSoyad.contains("|")) {
            throw new GecersizKargoException("Ad soyad ';' veya '|' içeremez.");
        }
        this.adSoyad = adSoyad.trim();
    }

    public String getTelefon() {
        return telefon;
    }

    public void setTelefon(String telefon) throws GecersizKargoException {
        String temiz = telefon == null ? "" : telefon.replaceAll("[\\s()-]", "");
        if (!temiz.matches("0?5\\d{9}")) {
            throw new GecersizKargoException("Telefon numarası geçersiz (örn: 05XX XXX XX XX): " + telefon);
        }
        this.telefon = temiz.startsWith("0") ? temiz : "0" + temiz;
    }

    public String getSehir() {
        return sehir;
    }

    public void setSehir(String sehir) throws GecersizKargoException {
        if (Bolge.sehirdenBul(sehir) == null) {
            throw new GecersizKargoException("Tanımsız şehir: " + sehir);
        }
        this.sehir = Bolge.sehirAdiDuzelt(sehir);
    }

    @Override
    public String toString() {
        return adSoyad + " (" + sehir + ", " + telefon + ")";
    }
}
