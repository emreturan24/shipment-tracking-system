# Otomatik Kargo Ayrıştırma Merkezi: Proje Dokümanı

Nesne Yönelimli Programlama dersi projesi. Java ve Swing ile yazılmıştır.

## 1. Projenin özeti

Uygulama, bir kargo merkezindeki işleyişi canlandırır. Görevli kargoyu kabul eder, sistem ücretini hesaplar ve kargoyu alıcının şehrine göre 7 bölge hattından birine ayrıştırır. Kırılabilir kargolar ayrı bir hassas hatta gider. Hatlar araçlarla sevk edilir ve kargolar teslim edilir. Veriler CSV dosyasında saklanır, her işlem günlüğe yazılır.

| Kargo türü | Ücret (TL) | Öncelik | Hat |
|---|---|---|---|
| Standart | 50 + ölçü × 12 | 0 | Bölge hattı |
| Ekspres | (50 + ölçü × 12) × 1,5 + 40 | 10 | Bölge hattı |
| Kırılabilir | 50 + ölçü × 12 + 25 + beyan değerinin %2'si | 5 | HAT-HASSAS |
| Soğuk zincir | 50 + ölçü × 12 + 60, 0 °C altında ayrıca + 40 | 8 | Bölge hattı |

Ölçü, ağırlık (kg) ile desiden büyük olanıdır. Önceliği yüksek kargo önce ayrıştırılır.

## 2. Use case diyagramı

Sistemin tek aktörü merkez görevlisidir.

![Use case diyagramı](use-case.svg)

- **Beklemeye al:** Hedef hat doluysa kargo ayrıştırılmaz, "Kabul Edildi" durumunda bekler.
- **Kargo iptal et:** Yalnızca henüz sevk edilmemiş kargolar için geçerlidir.

## 3. UML sınıf diyagramları

### 3.1 Model

```mermaid
classDiagram
    class Ucretlendirilebilir {
        <<interface>>
        +ucretHesapla() double
        +ucretHesapla(indirimYuzdesi) double
    }
    class Izlenebilir {
        <<interface>>
        +getTakipNo() String
        +getDurum() KargoDurumu
        +durumGuncelle(yeniDurum, aciklama)
        +getHareketGecmisi() List~String~
    }
    class Kargo {
        <<abstract>>
        -String takipNo
        -double agirlik
        -double desi
        -String hatKodu
        -List~String~ hareketGecmisi
        +getKargoTuru()* KargoTuru
        +ucretHesapla()* double
        +oncelik() int
        +ozelHatGerekli() boolean
        +ekBilgi() String
    }
    class StandartKargo
    class EkspresKargo
    class KirilabilirKargo {
        -double beyanDegeri
    }
    class SogukZincirKargo {
        -double saklamaSicakligi
        +donukMu() boolean
    }
    class Kisi {
        -String adSoyad
        -String telefon
        -String sehir
    }
    class KargoTuru {
        <<enumeration>>
        STANDART
        EKSPRES
        KIRILABILIR
        SOGUK_ZINCIR
    }
    class KargoDurumu {
        <<enumeration>>
        KABUL_EDILDI
        AYRISTIRILDI
        SEVK_EDILDI
        TESLIM_EDILDI
    }
    Ucretlendirilebilir <|.. Kargo
    Izlenebilir <|.. Kargo
    Kargo <|-- StandartKargo
    Kargo <|-- EkspresKargo
    Kargo <|-- KirilabilirKargo
    Kargo <|-- SogukZincirKargo
    Kargo --> "2" Kisi : gönderici, alıcı
    Kargo --> KargoDurumu
    Kargo ..> KargoTuru
```

### 3.2 Servis, depo ve arayüz

```mermaid
classDiagram
    class Main
    class AnaPencere
    class Yenilenebilir {
        <<interface>>
        +yenile()
    }
    class KargoKabulPaneli
    class AyristirmaBandiPaneli
    class KargoListePaneli
    class RaporPaneli
    class AyristirmaMerkezi {
        -List~Kargo~ kargolar
        -List~AyristirmaHatti~ hatlar
        +kargoKabul(kargo) Kargo
        +ayristir(kargo) AyristirmaHatti
        +sevkEt(hatKodu) int
        +teslimEt(takipNo)
        +iptalEt(takipNo)
        +rapor() String
        +raporuDisaAktar(hedef)
    }
    class AyristirmaHatti {
        -String kod
        -int kapasite
        -List~Kargo~ bant
        +ekle(kargo)
        +bosalt() List~Kargo~
    }
    class DosyaYoneticisi {
        +kaydet(kargolar)
        +yukle(hatalar) List~Kargo~
        +raporYaz(hedef, rapor)
        +logla(mesaj)
    }
    class KargoFabrikasi {
        +olustur(tur, ...)$ Kargo
        +olustur(takipNo, tur, ...)$ Kargo
    }
    class Kargo {
        <<abstract>>
    }
    Main ..> AnaPencere
    Main --> AyristirmaMerkezi
    AnaPencere --> AyristirmaMerkezi
    AnaPencere *-- KargoKabulPaneli
    AnaPencere *-- AyristirmaBandiPaneli
    AnaPencere *-- KargoListePaneli
    AnaPencere *-- RaporPaneli
    Yenilenebilir <|.. KargoKabulPaneli
    Yenilenebilir <|.. AyristirmaBandiPaneli
    Yenilenebilir <|.. KargoListePaneli
    Yenilenebilir <|.. RaporPaneli
    AyristirmaMerkezi *-- "8" AyristirmaHatti
    AyristirmaMerkezi --> DosyaYoneticisi
    AyristirmaMerkezi o-- "*" Kargo
    AyristirmaMerkezi ..> KargoFabrikasi
    DosyaYoneticisi ..> KargoFabrikasi
    KargoFabrikasi ..> Kargo : oluşturur
```

Dört panel de işlemleri `AyristirmaMerkezi` üzerinden yapar. Bu oklar diyagram sade kalsın diye çizilmemiştir.

### 3.3 Hata sınıfları

```mermaid
classDiagram
    Exception <|-- KargoException
    KargoException <|-- GecersizKargoException
    KargoException <|-- KargoBulunamadiException
    KargoException <|-- HatDoluException
```

## 4. Kargonun yaşam döngüsü

```mermaid
stateDiagram-v2
    direction LR
    state "Kabul Edildi" as K
    state "Ayrıştırıldı" as A
    state "Sevk Edildi" as S
    state "Teslim Edildi" as T
    [*] --> K : kargoKabul
    K --> A : ayristir
    A --> S : sevkEt
    S --> T : teslimEt
    T --> [*]
    K --> [*] : iptalEt
    A --> [*] : iptalEt
```

## 5. Değerlendirme kriterlerinin karşılığı

| Kriter | Projedeki yeri |
|---|---|
| En az 5 sınıf | 29 sınıf, arayüz ve enum |
| Kod akışı | Nesne üretimi `KargoFabrikasi`'nda, ciro hesabı `ciroHesapla`'da tek yerde toplanır |
| Veri saklama | `ArrayList` ve `veri/kargolar.csv` |
| Constructor | `Kargo` içinde `this(...)`, alt sınıflarda `super(...)` zinciri |
| Encapsulation | `private` alanlar, doğrulama yapan setter'lar, salt okunur listeler |
| Inheritance | Dört kargo türü `Kargo`'dan, özel hatalar `KargoException`'dan türer |
| Overloading | `listele` (5), `kargoKabul` (3), `toplamCiro` (2), `KargoFabrikasi.olustur` (2) |
| Overriding | `ucretHesapla`, `getKargoTuru`, `oncelik`, `ozelHatGerekli`, `ekBilgi` |
| Abstract class | `Kargo` |
| Interface | `Ucretlendirilebilir`, `Izlenebilir`, `Yenilenebilir` |
| Polymorphism | `ciroHesapla` her kargonun kendi `ucretHesapla()` metodunu çağırır |
| Hata yakalama | Özel hata sınıfları, `try-with-resources`, bozuk CSV satırlarının atlanması |
| Arayüz tasarımı | Dört sekmeli Swing arayüzü, animasyonlu bant, rapor grafikleri |

## 6. Yeni kargo türü eklemek

1. `KargoTuru`'na yeni sabit eklenir.
2. `Kargo`'dan türeyen sınıf yazılır.
3. `KargoFabrikasi`'ndaki iki `olustur` metoduna birer satır eklenir.
4. `Tema.turRengi`'ne renk, `KargoKabulPaneli`'ne seçim butonu eklenir.

Ayrıştırma, sevk, kayıt ve rapor kodları değişmez. Soğuk zincir türü bu adımlarla eklenmiştir.
