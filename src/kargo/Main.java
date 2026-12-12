package kargo;

import kargo.istisna.KargoException;
import kargo.model.Bolge;
import kargo.model.Kargo;
import kargo.model.KargoDurumu;
import kargo.model.KargoTuru;
import kargo.model.Kisi;
import kargo.servis.AyristirmaHatti;
import kargo.servis.AyristirmaMerkezi;
import kargo.ui.AnaPencere;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import java.nio.file.InvalidPathException;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;

/** Giriş noktası: varsayılan Swing arayüzü, "konsol" argümanıyla metin menüsü. */
public class Main {
    private static final Scanner GIRIS = new Scanner(System.in);
    private static final AyristirmaMerkezi MERKEZ = new AyristirmaMerkezi("Otomatik Kargo Ayrıştırma Merkezi");

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("konsol")) {
            konsoluCalistir();
        } else {
            arayuzuAc();
        }
    }

    /** Swing arayüzü olay iş parçacığında (EDT) başlatılır. */
    private static void arayuzuAc() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // varsayılan görünümle devam
        }
        SwingUtilities.invokeLater(() -> new AnaPencere(MERKEZ).setVisible(true));
    }

    private static void konsoluCalistir() {
        verileriYukle();
        boolean devam = true;
        while (devam) {
            menuYazdir();
            int secim = tamSayiOku("Seçiminiz: ");
            try {
                devam = secimiIsle(secim);
            } catch (KargoException e) {
                System.out.println("HATA: " + e.getMessage());
            } catch (RuntimeException e) {
                System.out.println("Beklenmeyen hata: " + e.getMessage());
            }
        }
        System.out.println("Güle güle!");
    }

    private static void menuYazdir() {
        System.out.println();
        System.out.println("========== " + MERKEZ.getAd() + " ==========");
        System.out.println(" 1) Kargo kabul et");
        System.out.println(" 2) Bekleyen kargoları ayrıştır");
        System.out.println(" 3) Hatları görüntüle");
        System.out.println(" 4) Hattı sevk et");
        System.out.println(" 5) Kargo teslim et");
        System.out.println(" 6) Kargo sorgula (takip no)");
        System.out.println(" 7) Kargoları listele");
        System.out.println(" 8) Kargo iptal et");
        System.out.println(" 9) Rapor");
        System.out.println("10) Kaydet");
        System.out.println("11) Raporu dosyaya aktar");
        System.out.println(" 0) Kaydet ve çık");
    }

    private static boolean secimiIsle(int secim) throws KargoException {
        switch (secim) {
            case 1: kargoKabulEt(); break;
            case 2: mesajlariYazdir(MERKEZ.tumunuAyristir(), "Ayrıştırılacak kargo yok."); break;
            case 3: hatlariYazdir(); break;
            case 4:
                hatlariYazdir();
                int adet = MERKEZ.sevkEt(metinOku("Hat kodu: "));
                System.out.println(adet + " kargo sevk edildi.");
                break;
            case 5:
                MERKEZ.teslimEt(metinOku("Takip no: "));
                System.out.println("Teslim edildi.");
                break;
            case 6: kargoDetayYazdir(MERKEZ.bul(metinOku("Takip no: "))); break;
            case 7: listelemeMenusu(); break;
            case 8:
                MERKEZ.iptalEt(metinOku("Takip no: "));
                System.out.println("Kargo iptal edildi.");
                break;
            case 9: System.out.println(MERKEZ.rapor()); break;
            case 10:
                MERKEZ.kaydet();
                System.out.println("Kaydedildi.");
                break;
            case 11: raporuDisaAktar(); break;
            case 0:
                MERKEZ.kaydet();
                return false;
            default:
                System.out.println("Geçersiz seçim.");
        }
        return true;
    }

    private static void kargoKabulEt() throws KargoException {
        System.out.println("Kargo türü:");
        KargoTuru tur = KargoTuru.values()[enumSec(KargoTuru.values())];
        System.out.println("-- Gönderici --");
        Kisi gonderici = kisiOku();
        System.out.println("-- Alıcı --");
        Kisi alici = kisiOku();
        double agirlik = ondalikOku("Ağırlık (kg): ");
        double desi = ondalikOku("Desi (bilinmiyorsa 0): ");
        double ekDeger = tur.ekAlanVar() ? ondalikOku(tur.getEkAlanEtiketi() + ": ") : 0;

        Kargo k = MERKEZ.kargoKabul(tur, gonderici, alici, agirlik, desi, ekDeger);
        System.out.printf("Kabul edildi. Takip no: %s, Ücret: %.2f TL%n", k.getTakipNo(), k.ucretHesapla());
    }

    private static void raporuDisaAktar() throws KargoException {
        try {
            MERKEZ.raporuDisaAktar(Paths.get(metinOku("Dosya adı (örn. rapor.txt): ")));
            System.out.println("Rapor kaydedildi.");
        } catch (InvalidPathException e) {
            throw new KargoException("Geçersiz dosya adı: " + e.getInput(), e);
        }
    }

    private static Kisi kisiOku() throws KargoException {
        return new Kisi(metinOku("  Ad soyad: "), metinOku("  Telefon : "), metinOku("  Şehir   : "));
    }

    private static void listelemeMenusu() {
        System.out.println("1) Tümü  2) Duruma göre  3) Bölgeye göre  4) İsme göre");
        switch (tamSayiOku("Seçim: ")) {
            case 1: kargolariYazdir(MERKEZ.listele()); break;
            case 2: kargolariYazdir(MERKEZ.listele(KargoDurumu.values()[enumSec(KargoDurumu.values())])); break;
            case 3: kargolariYazdir(MERKEZ.listele(Bolge.values()[enumSec(Bolge.values())])); break;
            case 4: kargolariYazdir(MERKEZ.listele(metinOku("Aranan isim: "))); break;
            default: System.out.println("Geçersiz seçim.");
        }
    }

    // ---------- yardımcı yazdırma metotları ----------

    private static void kargolariYazdir(List<Kargo> liste) {
        if (liste.isEmpty()) {
            System.out.println("Kayıt yok.");
            return;
        }
        for (Kargo k : liste) {
            System.out.println(k); // polimorfik toString / ucretHesapla
        }
        System.out.println("(" + liste.size() + " kayıt)");
    }

    private static void kargoDetayYazdir(Kargo k) {
        System.out.println(k);
        System.out.println("Gönderici: " + k.getGonderici());
        System.out.println("Alıcı    : " + k.getAlici());
        System.out.printf("Ücret: %.2f TL  (%%10 indirimli: %.2f TL)%n", k.ucretHesapla(), k.ucretHesapla(10));
        if (k.getKargoTuru().ekAlanVar()) {
            System.out.println(k.getKargoTuru().getEkAlanEtiketi() + ": " + k.ekBilgi());
        }
        System.out.println("Hareketler:");
        for (String h : k.getHareketGecmisi()) {
            System.out.println("  " + h);
        }
    }

    private static void hatlariYazdir() {
        for (AyristirmaHatti h : MERKEZ.getHatlar()) {
            System.out.println(h);
        }
    }

    private static void mesajlariYazdir(List<String> mesajlar, String bosMesaj) {
        if (mesajlar.isEmpty()) {
            System.out.println(bosMesaj);
        }
        for (String m : mesajlar) {
            System.out.println("  " + m);
        }
    }

    private static void verileriYukle() {
        try {
            mesajlariYazdir(MERKEZ.yukle(), "");
            System.out.println(MERKEZ.listele().size() + " kargo yüklendi.");
        } catch (KargoException e) {
            System.out.println("Veriler yüklenemedi, boş başlatılıyor: " + e.getMessage());
        }
    }

    // ---------- yardımcı giriş metotları (tekrarlı döngüleri önler) ----------

    private static String metinOku(String etiket) {
        System.out.print(etiket);
        if (!GIRIS.hasNextLine()) {
            System.exit(0);
        }
        return GIRIS.nextLine().trim();
    }

    private static int tamSayiOku(String etiket) {
        while (true) {
            try {
                return Integer.parseInt(metinOku(etiket));
            } catch (NumberFormatException e) {
                System.out.println("Lütfen bir tam sayı girin.");
            }
        }
    }

    private static double ondalikOku(String etiket) {
        while (true) {
            try {
                return Double.parseDouble(metinOku(etiket).replace(',', '.'));
            } catch (NumberFormatException e) {
                System.out.println("Lütfen geçerli bir sayı girin.");
            }
        }
    }

    private static <E extends Enum<E>> int enumSec(E[] degerler) {
        for (int i = 0; i < degerler.length; i++) {
            System.out.println((i + 1) + ") " + degerler[i].name());
        }
        while (true) {
            int s = tamSayiOku("Seçim: ");
            if (s >= 1 && s <= degerler.length) {
                return s - 1;
            }
            System.out.println("1 ile " + degerler.length + " arasında seçin.");
        }
    }
}
