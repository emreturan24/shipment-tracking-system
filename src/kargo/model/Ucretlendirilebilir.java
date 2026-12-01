package kargo.model;

/** Ücreti hesaplanabilen nesneler için sözleşme. */
public interface Ucretlendirilebilir {
    double TABAN_UCRET = 50.0;   // TL
    double KG_DESI_UCRETI = 12.0; // TL / (kg veya desi)

    double ucretHesapla();

    /** Overloading: indirimli ücret. */
    default double ucretHesapla(double indirimYuzdesi) {
        if (indirimYuzdesi < 0 || indirimYuzdesi > 100) {
            throw new IllegalArgumentException("İndirim yüzdesi 0-100 arasında olmalı.");
        }
        return ucretHesapla() * (100 - indirimYuzdesi) / 100.0;
    }
}
