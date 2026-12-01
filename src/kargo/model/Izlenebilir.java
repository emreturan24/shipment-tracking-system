package kargo.model;

import java.util.List;

/** Durumu takip edilebilen nesneler için sözleşme. */
public interface Izlenebilir {
    String getTakipNo();

    KargoDurumu getDurum();

    void durumGuncelle(KargoDurumu yeniDurum, String aciklama);

    List<String> getHareketGecmisi();
}
