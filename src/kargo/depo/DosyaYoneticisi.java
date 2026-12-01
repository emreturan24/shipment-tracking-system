package kargo.depo;

import kargo.istisna.GecersizKargoException;
import kargo.istisna.KargoException;
import kargo.model.EkspresKargo;
import kargo.model.Kargo;
import kargo.model.KargoDurumu;
import kargo.model.Kisi;
import kargo.model.KirilabilirKargo;
import kargo.model.StandartKargo;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Kargoları CSV dosyasına yazar / okur ve işlem günlüğü tutar. */
public class DosyaYoneticisi {
    private static final String AYRAC = ";";
    private static final String GECMIS_AYRAC = "|";
    private static final String BASLIK = "tur;takipNo;gondericiAd;gondericiTel;gondericiSehir;aliciAd;aliciTel;aliciSehir;agirlik;desi;durum;hatKodu;ekBilgi;gecmis";
    private static final DateTimeFormatter ZAMAN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path veriDosyasi;
    private final Path logDosyasi;

    public DosyaYoneticisi() {
        this("veri");
    }

    public DosyaYoneticisi(String klasor) {
        this.veriDosyasi = Paths.get(klasor, "kargolar.csv");
        this.logDosyasi = Paths.get(klasor, "islem_log.txt");
    }

    public void kaydet(List<Kargo> kargolar) throws KargoException {
        try {
            Files.createDirectories(veriDosyasi.getParent());
            try (BufferedWriter yazici = Files.newBufferedWriter(veriDosyasi, StandardCharsets.UTF_8)) {
                yazici.write(BASLIK);
                yazici.newLine();
                for (Kargo k : kargolar) {
                    yazici.write(satiraDonustur(k));
                    yazici.newLine();
                }
            }
        } catch (IOException e) {
            throw new KargoException("Veriler kaydedilemedi: " + e.getMessage(), e);
        }
    }

    /**
     * Kayıtlı kargoları okur. Bozuk satırlar atlanır ve {@code hatalar} listesine eklenir.
     */
    public List<Kargo> yukle(List<String> hatalar) throws KargoException {
        List<Kargo> kargolar = new ArrayList<>();
        if (!Files.exists(veriDosyasi)) {
            return kargolar;
        }
        try (BufferedReader okuyucu = Files.newBufferedReader(veriDosyasi, StandardCharsets.UTF_8)) {
            String satir;
            int satirNo = 0;
            while ((satir = okuyucu.readLine()) != null) {
                satirNo++;
                if (satirNo == 1 || satir.trim().isEmpty()) {
                    continue; // başlık / boş satır
                }
                try {
                    kargolar.add(satirdanOlustur(satir));
                } catch (GecersizKargoException | IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
                    hatalar.add("Satır " + satirNo + " atlandı: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new KargoException("Veriler okunamadı: " + e.getMessage(), e);
        }
        return kargolar;
    }

    /** İşlem günlüğüne bir satır ekler; günlük hatası uygulamayı durdurmaz. */
    public void logla(String mesaj) {
        try {
            Files.createDirectories(logDosyasi.getParent());
            Files.write(logDosyasi,
                    List.of(LocalDateTime.now().format(ZAMAN) + " | " + mesaj),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Uyarı: günlük yazılamadı - " + e.getMessage());
        }
    }

    private String satiraDonustur(Kargo k) {
        return String.join(AYRAC,
                k.getTur(), k.getTakipNo(),
                k.getGonderici().getAdSoyad(), k.getGonderici().getTelefon(), k.getGonderici().getSehir(),
                k.getAlici().getAdSoyad(), k.getAlici().getTelefon(), k.getAlici().getSehir(),
                String.valueOf(k.getAgirlik()), String.valueOf(k.getDesi()),
                k.getDurum().name(), k.getHatKodu() == null ? "" : k.getHatKodu(),
                k.ekBilgi(),
                String.join(GECMIS_AYRAC, k.getHareketGecmisi()).replace(AYRAC, ","));
    }

    private Kargo satirdanOlustur(String satir) throws GecersizKargoException {
        String[] p = satir.split(AYRAC, -1);
        if (p.length < 14) {
            throw new GecersizKargoException("Eksik alan (" + p.length + "/14)");
        }
        Kisi gonderici = new Kisi(p[2], p[3], p[4]);
        Kisi alici = new Kisi(p[5], p[6], p[7]);
        double agirlik = Double.parseDouble(p[8]);
        double desi = Double.parseDouble(p[9]);

        Kargo kargo;
        switch (p[0]) {
            case "STANDART":
                kargo = new StandartKargo(p[1], gonderici, alici, agirlik, desi);
                break;
            case "EKSPRES":
                kargo = new EkspresKargo(p[1], gonderici, alici, agirlik, desi);
                break;
            case "KIRILABILIR":
                kargo = new KirilabilirKargo(p[1], gonderici, alici, agirlik, desi, Double.parseDouble(p[12]));
                break;
            default:
                throw new GecersizKargoException("Bilinmeyen kargo türü: " + p[0]);
        }
        kargo.durumAyarla(KargoDurumu.valueOf(p[10]));
        kargo.setHatKodu(p[11].isEmpty() ? null : p[11]);
        if (!p[13].isEmpty()) {
            for (String kayit : p[13].split("\\" + GECMIS_AYRAC)) {
                kargo.hareketKaydiYukle(kayit);
            }
        }
        return kargo;
    }
}
