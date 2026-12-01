package kargo.servis;

import kargo.depo.DosyaYoneticisi;
import kargo.istisna.GecersizKargoException;
import kargo.istisna.HatDoluException;
import kargo.istisna.KargoBulunamadiException;
import kargo.istisna.KargoException;
import kargo.model.Bolge;
import kargo.model.EkspresKargo;
import kargo.model.Kargo;
import kargo.model.KargoDurumu;
import kargo.model.Kisi;
import kargo.model.KirilabilirKargo;
import kargo.model.StandartKargo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Uygulamanın iş mantığı. Arayüz (konsol veya GUI) yalnızca bu sınıfla konuşur.
 */
public class AyristirmaMerkezi {
    public static final String HASSAS_HAT_KODU = "HAT-HASSAS";
    private static final int VARSAYILAN_KAPASITE = 20;

    private final String ad;
    private final List<Kargo> kargolar = new ArrayList<>();
    private final List<AyristirmaHatti> hatlar = new ArrayList<>();
    private final DosyaYoneticisi depo;

    public AyristirmaMerkezi(String ad) {
        this(ad, VARSAYILAN_KAPASITE, new DosyaYoneticisi());
    }

    public AyristirmaMerkezi(String ad, int hatKapasitesi, DosyaYoneticisi depo) {
        this.ad = ad;
        this.depo = depo;
        for (Bolge b : Bolge.values()) {
            hatlar.add(new AyristirmaHatti(b, hatKapasitesi));
        }
        hatlar.add(new AyristirmaHatti(HASSAS_HAT_KODU, "Kırılabilir / hassas kargolar", null, hatKapasitesi));
    }

    // ================= KABUL =================

    public Kargo kargoKabul(Kargo kargo) throws GecersizKargoException {
        if (kargo == null) {
            throw new GecersizKargoException("Kargo boş olamaz.");
        }
        if (kargolar.contains(kargo)) {
            throw new GecersizKargoException("Bu takip numarası zaten kayıtlı: " + kargo.getTakipNo());
        }
        kargolar.add(kargo);
        depo.logla("KABUL " + kargo.getTakipNo() + " " + kargo.getTur());
        return kargo;
    }

    /** Overloading: türü metin olarak verip kargoyu merkez oluşturur. */
    public Kargo kargoKabul(String tur, Kisi gonderici, Kisi alici, double agirlik, double desi, double beyanDegeri)
            throws GecersizKargoException {
        Kargo kargo;
        switch (tur == null ? "" : tur.trim().toUpperCase(Locale.ROOT)) {
            case "STANDART":
                kargo = new StandartKargo(gonderici, alici, agirlik, desi);
                break;
            case "EKSPRES":
                kargo = new EkspresKargo(gonderici, alici, agirlik, desi);
                break;
            case "KIRILABILIR":
                kargo = new KirilabilirKargo(gonderici, alici, agirlik, desi, beyanDegeri);
                break;
            default:
                throw new GecersizKargoException("Geçersiz kargo türü: " + tur);
        }
        return kargoKabul(kargo);
    }

    /**
     * Kargoyu kaydetmeden ücretini hesaplar (arayüzdeki canlı ücret önizlemesi için).
     * Geçici nesne sabit bir takip numarasıyla oluşturulur, sayaç etkilenmez.
     */
    public double ucretOnizle(String tur, double agirlik, double desi, double beyanDegeri) throws GecersizKargoException {
        Kisi ornek = new Kisi("Önizleme", "05000000000", "Ankara");
        switch (tur == null ? "" : tur.trim().toUpperCase(Locale.ROOT)) {
            case "STANDART":
                return new StandartKargo("ONIZLEME", ornek, ornek, agirlik, desi).ucretHesapla();
            case "EKSPRES":
                return new EkspresKargo("ONIZLEME", ornek, ornek, agirlik, desi).ucretHesapla();
            case "KIRILABILIR":
                return new KirilabilirKargo("ONIZLEME", ornek, ornek, agirlik, desi, beyanDegeri).ucretHesapla();
            default:
                throw new GecersizKargoException("Geçersiz kargo türü: " + tur);
        }
    }

    /** Overloading: desi ve beyan değeri olmadan standart kargo. */
    public Kargo kargoKabul(Kisi gonderici, Kisi alici, double agirlik) throws GecersizKargoException {
        return kargoKabul(new StandartKargo(gonderici, alici, agirlik));
    }

    // ================= AYRIŞTIRMA =================

    /** Tek bir kargoyu uygun hatta yerleştirir. */
    public AyristirmaHatti ayristir(Kargo kargo) throws KargoException {
        if (kargo.getDurum() != KargoDurumu.KABUL_EDILDI) {
            throw new KargoException(kargo.getTakipNo() + " ayrıştırılamaz, durumu: " + kargo.getDurum().getAciklama());
        }
        AyristirmaHatti hat = hedefHatBul(kargo);
        hat.ekle(kargo); // dolu ise HatDoluException
        kargo.durumGuncelle(KargoDurumu.AYRISTIRILDI, hat.getKod());
        depo.logla("AYRISTIR " + kargo.getTakipNo() + " -> " + hat.getKod());
        return hat;
    }

    /** Overloading: takip numarası ile ayrıştırma. */
    public AyristirmaHatti ayristir(String takipNo) throws KargoException {
        return ayristir(bul(takipNo));
    }

    /**
     * Bekleyen tüm kargoları öncelik sırasına göre (ekspres > kırılabilir > standart) ayrıştırır.
     * Hattı dolu olanlar beklemede kalır ve mesaj listesine yazılır.
     */
    public List<String> tumunuAyristir() {
        List<String> sonuc = new ArrayList<>();
        for (Kargo k : ayristirmaKuyrugu()) {
            try {
                AyristirmaHatti hat = ayristir(k);
                sonuc.add(k.getTakipNo() + " -> " + hat.getKod());
            } catch (HatDoluException e) {
                sonuc.add(k.getTakipNo() + " BEKLEMEDE: " + e.getMessage());
            } catch (KargoException e) {
                sonuc.add(k.getTakipNo() + " HATA: " + e.getMessage());
            }
        }
        return sonuc;
    }

    /** Bekleyen kargolar, işlenme sırasına göre (önce yüksek öncelik). */
    public List<Kargo> ayristirmaKuyrugu() {
        List<Kargo> bekleyen = listele(KargoDurumu.KABUL_EDILDI);
        bekleyen.sort(Comparator.comparingInt(Kargo::oncelik).reversed());
        return bekleyen;
    }

    /** Kargonun gitmesi gereken hattı döndürür (yerleştirmez). */
    public AyristirmaHatti hedefHatBul(Kargo kargo) throws KargoException {
        if (kargo.ozelHatGerekli()) {
            return hatBul(HASSAS_HAT_KODU);
        }
        Bolge bolge = kargo.getHedefBolge();
        for (AyristirmaHatti h : hatlar) {
            if (h.getBolge() == bolge) {
                return h;
            }
        }
        throw new KargoException("Bölge için hat yok: " + bolge);
    }

    public AyristirmaHatti hatBul(String hatKodu) throws KargoException {
        for (AyristirmaHatti h : hatlar) {
            if (h.getKod().equalsIgnoreCase(hatKodu)) {
                return h;
            }
        }
        throw new KargoException("Hat bulunamadı: " + hatKodu);
    }

    // ================= SEVK / TESLİM =================

    /** Bir hattaki tüm kargoları araca yükler. */
    public int sevkEt(String hatKodu) throws KargoException {
        AyristirmaHatti hat = hatBul(hatKodu);
        List<Kargo> cikan = hat.bosalt();
        for (Kargo k : cikan) {
            k.durumGuncelle(KargoDurumu.SEVK_EDILDI, hat.getKod() + " aracına yüklendi");
        }
        depo.logla("SEVK " + hat.getKod() + " (" + cikan.size() + " kargo)");
        return cikan.size();
    }

    public void teslimEt(String takipNo) throws KargoException {
        Kargo k = bul(takipNo);
        if (k.getDurum() != KargoDurumu.SEVK_EDILDI) {
            throw new KargoException("Yalnızca sevk edilmiş kargo teslim edilebilir. Mevcut durum: "
                    + k.getDurum().getAciklama());
        }
        k.durumGuncelle(KargoDurumu.TESLIM_EDILDI, k.getAlici().getAdSoyad());
        depo.logla("TESLIM " + takipNo);
    }

    /** Henüz sevk edilmemiş kargoyu iptal eder. */
    public void iptalEt(String takipNo) throws KargoException {
        Kargo k = bul(takipNo);
        if (k.getDurum() == KargoDurumu.SEVK_EDILDI || k.getDurum() == KargoDurumu.TESLIM_EDILDI) {
            throw new KargoException("Sevk edilmiş kargo iptal edilemez.");
        }
        if (k.getHatKodu() != null) {
            hatBul(k.getHatKodu()).cikar(k);
        }
        kargolar.remove(k);
        depo.logla("IPTAL " + takipNo);
    }

    // ================= SORGULAMA =================

    public Kargo bul(String takipNo) throws KargoBulunamadiException {
        for (Kargo k : kargolar) {
            if (k.getTakipNo().equalsIgnoreCase(takipNo == null ? "" : takipNo.trim())) {
                return k;
            }
        }
        throw new KargoBulunamadiException(takipNo);
    }

    public List<Kargo> listele() {
        return new ArrayList<>(kargolar);
    }

    /** Overloading: duruma göre. */
    public List<Kargo> listele(KargoDurumu durum) {
        List<Kargo> sonuc = new ArrayList<>();
        for (Kargo k : kargolar) {
            if (k.getDurum() == durum) {
                sonuc.add(k);
            }
        }
        return sonuc;
    }

    /** Overloading: hedef bölgeye göre. */
    public List<Kargo> listele(Bolge bolge) {
        List<Kargo> sonuc = new ArrayList<>();
        for (Kargo k : kargolar) {
            if (k.getHedefBolge() == bolge) {
                sonuc.add(k);
            }
        }
        return sonuc;
    }

    /** Overloading: gönderici veya alıcı adında geçen metne göre. */
    public List<Kargo> listele(String kisiAdi) {
        List<Kargo> sonuc = new ArrayList<>();
        String aranan = kisiAdi.toLowerCase(Locale.forLanguageTag("tr"));
        for (Kargo k : kargolar) {
            if (k.getGonderici().getAdSoyad().toLowerCase(Locale.forLanguageTag("tr")).contains(aranan)
                    || k.getAlici().getAdSoyad().toLowerCase(Locale.forLanguageTag("tr")).contains(aranan)) {
                sonuc.add(k);
            }
        }
        return sonuc;
    }

    public List<AyristirmaHatti> getHatlar() {
        return Collections.unmodifiableList(hatlar);
    }

    // ================= RAPOR =================

    /** Polimorfizm: her kargonun kendi ucretHesapla() metodu çağrılır. */
    public double toplamCiro() {
        double toplam = 0;
        for (Kargo k : kargolar) {
            toplam += k.ucretHesapla();
        }
        return toplam;
    }

    public String rapor() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(ad).append(" RAPORU ===\n");
        sb.append("Toplam kargo: ").append(kargolar.size()).append('\n');
        for (KargoDurumu d : KargoDurumu.values()) {
            sb.append(String.format("  %-14s: %d%n", d.getAciklama(), listele(d).size()));
        }
        int standart = 0, ekspres = 0, kirilabilir = 0;
        for (Kargo k : kargolar) {
            if (k instanceof EkspresKargo) {
                ekspres++;
            } else if (k instanceof KirilabilirKargo) {
                kirilabilir++;
            } else {
                standart++;
            }
        }
        sb.append(String.format("Tür dağılımı: Standart %d, Ekspres %d, Kırılabilir %d%n", standart, ekspres, kirilabilir));
        sb.append(String.format("Toplam ciro : %.2f TL%n", toplamCiro()));
        sb.append("Hat doluluk durumu:\n");
        for (AyristirmaHatti h : hatlar) {
            sb.append("  ").append(h).append('\n');
        }
        return sb.toString();
    }

    // ================= KALICILIK =================

    public void kaydet() throws KargoException {
        depo.kaydet(kargolar);
        depo.logla("KAYDET " + kargolar.size() + " kargo");
    }

    /** Dosyadaki verileri yükler, ayrıştırılmış kargoları hatlarına geri koyar. */
    public List<String> yukle() throws KargoException {
        List<String> uyarilar = new ArrayList<>();
        List<Kargo> okunan = depo.yukle(uyarilar);
        kargolar.clear();
        for (AyristirmaHatti h : hatlar) {
            h.bosalt();
        }
        for (Kargo k : okunan) {
            kargolar.add(k);
            if (k.getDurum() == KargoDurumu.AYRISTIRILDI) {
                try {
                    hatBul(k.getHatKodu()).ekle(k);
                } catch (KargoException e) {
                    k.durumAyarla(KargoDurumu.KABUL_EDILDI);
                    k.setHatKodu(null);
                    uyarilar.add(k.getTakipNo() + " hatta yerleştirilemedi, yeniden ayrıştırılacak: " + e.getMessage());
                }
            }
        }
        return uyarilar;
    }

    public String getAd() {
        return ad;
    }
}
