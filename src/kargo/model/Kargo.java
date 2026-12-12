package kargo.model;

import kargo.istisna.GecersizKargoException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tüm kargo türlerinin soyut atası.
 * Ücret hesabı ve tür bilgisi alt sınıflara bırakılmıştır.
 */
public abstract class Kargo implements Ucretlendirilebilir, Izlenebilir {
    public static final double MAKS_AGIRLIK = 100.0;
    private static final DateTimeFormatter ZAMAN = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private static int sayac = 1000;

    private final String takipNo;
    private final Kisi gonderici;
    private final Kisi alici;
    private double agirlik; // kg
    private double desi;    // (en x boy x yükseklik) / 3000
    private KargoDurumu durum;
    private String hatKodu;
    private final List<String> hareketGecmisi = new ArrayList<>();

    /** Desi bilinmiyorsa ağırlık esas alınır. */
    protected Kargo(Kisi gonderici, Kisi alici, double agirlik) throws GecersizKargoException {
        this(gonderici, alici, agirlik, 0);
    }

    protected Kargo(Kisi gonderici, Kisi alici, double agirlik, double desi) throws GecersizKargoException {
        this(yeniTakipNo(), gonderici, alici, agirlik, desi);
        durumGuncelle(KargoDurumu.KABUL_EDILDI, "Merkeze kabul edildi");
    }

    /** Dosyadan yükleme için: takip numarası korunur. */
    protected Kargo(String takipNo, Kisi gonderici, Kisi alici, double agirlik, double desi) throws GecersizKargoException {
        if (gonderici == null || alici == null) {
            throw new GecersizKargoException("Gönderici ve alıcı boş olamaz.");
        }
        this.takipNo = takipNo;
        this.gonderici = gonderici;
        this.alici = alici;
        setAgirlik(agirlik);
        setDesi(desi);
        this.durum = KargoDurumu.KABUL_EDILDI;
        sayaciGuncelle(takipNo);
    }

    private static synchronized String yeniTakipNo() {
        return "KRG" + (++sayac);
    }

    private static synchronized void sayaciGuncelle(String takipNo) {
        try {
            int no = Integer.parseInt(takipNo.substring(3));
            if (no > sayac) {
                sayac = no;
            }
        } catch (NumberFormatException | StringIndexOutOfBoundsException e) {
            // standart dışı takip numarası, sayaç etkilenmez
        }
    }

    // ---- soyut metotlar ----
    public abstract KargoTuru getKargoTuru();

    @Override
    public abstract double ucretHesapla();

    /** Alt sınıflara ait ek alan (CSV için). Varsayılan: boş. */
    public String ekBilgi() {
        return "";
    }

    /** Ayrıştırmada öncelik; büyük değer önce işlenir. */
    public int oncelik() {
        return 0;
    }

    /** Özel (hassas) hatta işlenmesi gerekiyor mu? */
    public boolean ozelHatGerekli() {
        return false;
    }

    // ---- ortak davranış ----
    /** Türün kodu (CSV ve listelerde kullanılır). */
    public String getTur() {
        return getKargoTuru().name();
    }

    /** Ücretlendirmeye esas ölçü: ağırlık ile desiden büyük olanı. */
    public double ucretlendirmeOlcusu() {
        return Math.max(agirlik, desi);
    }

    public Bolge getHedefBolge() {
        return Bolge.sehirdenBul(alici.getSehir());
    }

    @Override
    public void durumGuncelle(KargoDurumu yeniDurum, String aciklama) {
        this.durum = yeniDurum;
        hareketGecmisi.add(LocalDateTime.now().format(ZAMAN) + " - " + yeniDurum.getAciklama()
                + (aciklama == null || aciklama.isEmpty() ? "" : " (" + aciklama + ")"));
    }

    /** Dosyadan yüklerken eski hareket kaydını geri ekler. */
    public void hareketKaydiYukle(String kayit) {
        hareketGecmisi.add(kayit);
    }

    /** Dosyadan yüklerken geçmiş kaydı oluşturmadan durumu ayarlar. */
    public void durumAyarla(KargoDurumu durum) {
        this.durum = durum;
    }

    // ---- getter / setter ----
    @Override
    public String getTakipNo() {
        return takipNo;
    }

    public Kisi getGonderici() {
        return gonderici;
    }

    public Kisi getAlici() {
        return alici;
    }

    public double getAgirlik() {
        return agirlik;
    }

    public void setAgirlik(double agirlik) throws GecersizKargoException {
        if (agirlik <= 0 || agirlik > MAKS_AGIRLIK) {
            throw new GecersizKargoException("Ağırlık 0 - " + MAKS_AGIRLIK + " kg arasında olmalı: " + agirlik);
        }
        this.agirlik = agirlik;
    }

    public double getDesi() {
        return desi;
    }

    public void setDesi(double desi) throws GecersizKargoException {
        if (desi < 0 || desi > 500) {
            throw new GecersizKargoException("Desi 0 - 500 arasında olmalı: " + desi);
        }
        this.desi = desi;
    }

    @Override
    public KargoDurumu getDurum() {
        return durum;
    }

    public String getHatKodu() {
        return hatKodu;
    }

    public void setHatKodu(String hatKodu) {
        this.hatKodu = hatKodu;
    }

    @Override
    public List<String> getHareketGecmisi() {
        return Collections.unmodifiableList(hareketGecmisi);
    }

    @Override
    public String toString() {
        return String.format("%-8s | %-12s | %-22s -> %-22s | %6.2f kg | %6.2f desi | %-13s | %-21s | %8.2f TL",
                takipNo, getTur(), gonderici.getAdSoyad(), alici.getAdSoyad() + " (" + alici.getSehir() + ")",
                agirlik, desi, durum.getAciklama(), hatKodu == null ? "-" : hatKodu, ucretHesapla());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Kargo && ((Kargo) o).takipNo.equals(takipNo);
    }

    @Override
    public int hashCode() {
        return takipNo.hashCode();
    }
}
