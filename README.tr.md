# Otomatik Kargo Ayrıştırma Merkezi (Java)

> 🇬🇧 English version: [README.md](README.md)

Merkeze gelen kargolar kabul edilir, alıcının şehrine göre 7 bölge hattından birine
(kırılabilirler ise özel **HAT-HASSAS** hattına) otomatik ayrıştırılır, hat sevk edilir ve teslim edilir.
Ekspres kargolar banda önce yerleşir, ardından soğuk zincir kargolar gelir. Veriler `veri/kargolar.csv` dosyasında saklanır,
tüm işlemler `veri/islem_log.txt` dosyasına yazılır.

## Çalıştırma
`calistir.bat` dosyasına çift tıklayın (JDK 11+ gerekli) veya:
```
javac -encoding UTF-8 -d out src/kargo/Main.java src/kargo/*/*.java
java -cp out kargo.Main          # Swing arayüzü
java -cp out kargo.Main konsol   # metin menüsü
```
Sunum için: **İşlemler → Örnek Kargolar Ekle (Ctrl+N)**, ardından **F5** ile ayrıştırma animasyonu.

Raporu dosyaya aktarmak için: **Dosya → Raporu Dışa Aktar (Ctrl+E)**.

UML ve use case diyagramları: [Proje Dokümanı](docs/PROJE_DOKUMANI.md) ([PDF](docs/PROJE_DOKUMANI.pdf))

## Paket yapısı
| Paket | Sınıflar |
|---|---|
| `kargo` | `Main` (konsol arayüzü) |
| `kargo.model` | `Kargo` (abstract), `StandartKargo`, `EkspresKargo`, `KirilabilirKargo`, `SogukZincirKargo`, `KargoFabrikasi`, `Kisi`, `Ucretlendirilebilir` (interface), `Izlenebilir` (interface), `Bolge` / `KargoDurumu` / `KargoTuru` (enum) |
| `kargo.servis` | `AyristirmaMerkezi` (iş mantığı), `AyristirmaHatti` |
| `kargo.depo` | `DosyaYoneticisi` (CSV okuma/yazma, log) |
| `kargo.istisna` | `KargoException`, `GecersizKargoException`, `KargoBulunamadiException`, `HatDoluException` |
| `kargo.ui` | `AnaPencere`, `KargoKabulPaneli`, `AyristirmaBandiPaneli`, `KargoListePaneli`, `RaporPaneli`, `SaatPaneli`, `RenkliButon`, `Tema`, `Yenilenebilir` (interface) |

## Değerlendirme kriterleri nerede?
| Kriter | Yer |
|---|---|
| En az 5 sınıf | 29 sınıf/arayüz/enum |
| ArrayList + Dosya | `AyristirmaMerkezi.kargolar`, `AyristirmaHatti.bant` (ArrayList); `DosyaYoneticisi` (CSV + log) |
| Constructor | Tüm sınıflar; `Kargo` içinde zincirleme `this(...)`, alt sınıflarda `super(...)` |
| Encapsulation | Tüm alanlar `private`; doğrulamalı setter'lar (`Kisi.setTelefon`, `Kargo.setAgirlik`), salt-okunur listeler |
| Inheritance | `StandartKargo/EkspresKargo/KirilabilirKargo/SogukZincirKargo extends Kargo`; özel hatalar `extends KargoException` |
| Overloading | Kurucular; `AyristirmaMerkezi.kargoKabul(...)` ×3, `listele(...)` ×5, `KargoFabrikasi.olustur(...)` ×2, `ayristir(Kargo/String)`; `ucretHesapla()` / `ucretHesapla(indirim)` |
| Overriding | `ucretHesapla`, `getKargoTuru`, `oncelik`, `ozelHatGerekli`, `ekBilgi`, `toString`, `equals`, `hashCode` |
| Abstract class | `Kargo` |
| Interface | `Ucretlendirilebilir`, `Izlenebilir` |
| Polymorphism | `List<Kargo>` üzerinde `ucretHesapla()` (`AyristirmaMerkezi.toplamCiro`), `oncelik()` ile sıralama, `ozelHatGerekli()` ile hat seçimi |
| Hata yakalama | Özel istisna hiyerarşisi, `try-catch` (Main menü döngüsü, sayı girişi, dosya okuma/yazma, bozuk CSV satırları atlanır), `try-with-resources` |
| Kod akışı | Tekrarlayan girişler `metinOku/tamSayiOku/ondalikOku/enumSec` yardımcı metotlarında; arayüz iş mantığından ayrı |

## Ücret hesabı
Ölçü = max(ağırlık, desi)
- Standart: 50 + ölçü × 12 TL
- Ekspres: (50 + ölçü × 12) × 1.5 + 40 TL
- Kırılabilir: 50 + ölçü × 12 + 25 ambalaj + beyan değerinin %2'si sigorta
- Soğuk zincir: 50 + ölçü × 12 + 60 soğutma TL, 0 °C altında ayrıca + 40 TL (sıcaklık -30 ile 15 °C arası)

## Arayüz (Swing) — 4 sekme
| Sekme | Ne yapar |
|---|---|
| **Kargo Kabul** | Gönderici/alıcı/kargo formu. Yazdıkça ücret ve hedef hat canlı hesaplanır. |
| **Ayrıştırma Bandı** | Kutular bant üzerinde akar, doğru hattın ağzına düşer. Hat dolarsa kutu kırmızıya döner ve bekleme alanına gider. Hatta tıklayınca içeriği görünür ve sevk edilebilir; sevkte kamyon animasyonu oynar. |
| **Kargolar** | Aranabilir, filtrelenebilir, sıralanabilir tablo. Detay, ayrıştır, teslim, iptal işlemleri. |
| **Rapor** | Durum kartları, hat doluluk çubukları, tür dağılımı halka grafiği. |

## Bölüm 16 (Olaya Dayalı Programlama) konuları nerede?
| Konu | Kodda |
|---|---|
| Olaya dayalı akış, `ActionEvent e` | Tüm butonlar ve menüler; program olay gelene kadar bekler |
| `e.getSource()` ve `==` karşılaştırması (DetectSourceDemo) | `AnaPencere.actionPerformed`, `KargoListePaneli.IslemDinleyicisi`, `AyristirmaBandiPaneli` araç çubuğu |
| Yetkilendirme modeli (kaynak → `addXxxListener` → dinleyici) | Her `addActionListener / addMouseListener / addKeyListener` çağrısı |
| Pencerenin kendisi dinleyici (FrameAsListenerDemo) | `AnaPencere extends JFrame implements ActionListener` |
| Dahili (inner) sınıf dinleyiciler | `ButonDinleyicisi`, `TurDinleyicisi`, `AnimasyonDinleyicisi`, `TuvalFareDinleyicisi`, `TuvalKlavyeDinleyicisi`, `PencereDinleyicisi` |
| Anonim dahili sınıflar | `RenkliButon` (MouseAdapter), araç çubuğu ActionListener, logo `Icon`, tablo modeli ve hücre çizicisi |
| Anonim sınıf ve interface ilişkisi | `new ActionListener() {...}`, `new Icon() {...}`; lambda alternatifi: `e -> yenile()` |
| Static iç içe sınıf | `AyristirmaBandiPaneli.Kamyon` |
| Loan Calculator | `KargoKabulPaneli`: ağırlık/desi/tür değişince ücret anında yeniden hesaplanır |
| Pencere olayları (TestWindowEvent) | `PencereDinleyicisi`: `windowOpened` → veri yükle, `windowClosing` → kaydetme sorusu, `windowIconified/Deiconified` |
| MouseListener | Hatta tıklama (`mouseClicked`), buton hover (`mouseEntered/Exited`), tabloda çift tıklama (`getClickCount`) |
| MouseMotionListener | Hat üzerine gelince vurgu ve ipucu (`mouseMoved`) |
| Fareyle ileti taşıma (MoveMessageDemo) | Bant ekranındaki "Kargo türleri" lejantı sürüklenerek taşınır (`mouseDragged`) |
| KeyListener, `getKeyChar` / `getKeyCode`, `VK_` sabitleri | Sayısal alanlara yalnızca rakam (`keyTyped` + `consume`), Enter/Esc (`VK_ENTER`, `VK_ESCAPE`), bantta Space/↑/↓ (`VK_SPACE`, `VK_UP`), `B` ve `1-8` (`getKeyChar`), tabloda `VK_DELETE`; menü kısayolları `KeyStroke.getKeyStroke(KeyEvent.VK_S, CTRL)` |
| Timer (AnimationDemo) | `AyristirmaBandiPaneli`: 30 ms'lik `javax.swing.Timer` ile bant, kutu ve kamyon animasyonu |
| Saat animasyonu (ClockAnimation) | `SaatPaneli`: her saniye tetiklenen Timer ile analog + dijital saat |
