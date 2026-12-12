package kargo.ui;

import kargo.istisna.GecersizKargoException;
import kargo.model.Bolge;
import kargo.model.Kargo;
import kargo.model.KargoTuru;
import kargo.model.Kisi;
import kargo.servis.AyristirmaMerkezi;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Kargo kabul formu. "Loan Calculator" örneğindeki gibi kullanıcı yazdıkça
 * ücret anında yeniden hesaplanır.
 */
public class KargoKabulPaneli extends JPanel implements Yenilenebilir {
    private final AyristirmaMerkezi merkez;
    private final Runnable degisiklikBildir;

    private final JTextField gondericiAd = new JTextField();
    private final JTextField gondericiTel = new JTextField();
    private final JComboBox<String> gondericiSehir = new JComboBox<>(sehirListesi());
    private final JTextField aliciAd = new JTextField();
    private final JTextField aliciTel = new JTextField();
    private final JComboBox<String> aliciSehir = new JComboBox<>(sehirListesi());

    private final JRadioButton rbStandart = new JRadioButton("Standart", true);
    private final JRadioButton rbEkspres = new JRadioButton("Ekspres");
    private final JRadioButton rbKirilabilir = new JRadioButton("Kırılabilir");
    private final JRadioButton rbSogukZincir = new JRadioButton("Soğuk Zincir");
    private final JTextField agirlik = new JTextField();
    private final JTextField desi = new JTextField("0");
    /** Türe özel alan: kırılabilirde beyan değeri, soğuk zincirde sıcaklık. */
    private final JTextField ekAlan = new JTextField("0");
    private final JLabel ekAlanEtiketi = Tema.etiket(KargoTuru.KIRILABILIR.getEkAlanEtiketi());

    private final JLabel ucretEtiketi = new JLabel("—");
    private final JLabel ucretDetay = new JLabel(" ");
    private final JLabel hedefEtiketi = new JLabel(" ");
    private final JLabel mesaj = new JLabel(" ");
    private final DefaultListModel<String> sonKabuller = new DefaultListModel<>();

    private final RenkliButon kabulButonu = new RenkliButon("Kabul Et  (Enter)", Tema.BASARI);
    private final RenkliButon temizleButonu = new RenkliButon("Temizle  (Esc)", Tema.SOLUK);

    public KargoKabulPaneli(AyristirmaMerkezi merkez, Runnable degisiklikBildir) {
        this.merkez = merkez;
        this.degisiklikBildir = degisiklikBildir;
        setLayout(new BorderLayout(16, 16));
        setBackground(Tema.ARKA_PLAN);
        setBorder(Tema.bosluk(18));

        add(formOlustur(), BorderLayout.CENTER);
        add(onizlemeOlustur(), BorderLayout.EAST);
        ekAlaniGuncelle();
        dinleyicileriBagla();
        ucretiGuncelle();
    }

    // ------------------------------------------------------------ yerleşim

    private JComponent formOlustur() {
        JPanel sol = new JPanel(new GridLayout(1, 2, 16, 0));
        sol.setOpaque(false);
        sol.add(kisiKarti("Gönderici", gondericiAd, gondericiTel, gondericiSehir));
        sol.add(kisiKarti("Alıcı", aliciAd, aliciTel, aliciSehir));

        JPanel kargoKarti = Tema.kart("Kargo Bilgileri");
        JPanel govde = new JPanel(new GridBagLayout());
        govde.setOpaque(false);
        ButtonGroup grup = new ButtonGroup();
        JPanel turler = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        turler.setOpaque(false);
        for (JRadioButton rb : Arrays.asList(rbStandart, rbEkspres, rbKirilabilir, rbSogukZincir)) {
            rb.setOpaque(false);
            rb.setFont(Tema.NORMAL);
            grup.add(rb);
            turler.add(rb);
            turler.add(aralik());
        }
        satirEkle(govde, 0, "Kargo türü", turler);
        satirEkle(govde, 1, "Ağırlık (kg)", agirlik);
        satirEkle(govde, 2, "Desi", desi);
        satirEkle(govde, 3, ekAlanEtiketi, ekAlan);
        JLabel ipucu = new JLabel("<html>Desi = En × Boy × Yükseklik (cm) / 3000. Ücret, ağırlık ile desiden büyük olana göre hesaplanır.<br>"
                + "Kırılabilir kargolarda sigorta için beyan değeri, soğuk zincirde saklama sıcaklığı (-30 ile 15 °C) girilir.</html>");
        ipucu.setFont(Tema.KUCUK);
        ipucu.setForeground(Tema.SOLUK);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 4; c.gridwidth = 2; c.weighty = 1; c.anchor = GridBagConstraints.NORTHWEST;
        c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(8, 0, 0, 0);
        govde.add(ipucu, c);
        kargoKarti.add(govde, BorderLayout.CENTER);

        JPanel butonlar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        butonlar.setOpaque(false);
        mesaj.setFont(Tema.KALIN);
        butonlar.add(mesaj);
        butonlar.add(temizleButonu);
        butonlar.add(kabulButonu);

        JPanel alt = new JPanel(new BorderLayout(0, 12));
        alt.setOpaque(false);
        alt.add(kargoKarti, BorderLayout.CENTER);
        alt.add(butonlar, BorderLayout.SOUTH);

        JPanel tum = new JPanel(new BorderLayout(0, 16));
        tum.setOpaque(false);
        tum.add(sol, BorderLayout.NORTH);
        tum.add(alt, BorderLayout.CENTER);
        return tum;
    }

    private static JComponent aralik() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(16, 1));
        return p;
    }

    private JPanel kisiKarti(String baslik, JTextField ad, JTextField tel, JComboBox<String> sehir) {
        JPanel kart = Tema.kart(baslik);
        JPanel govde = new JPanel(new GridBagLayout());
        govde.setOpaque(false);
        satirEkle(govde, 0, "Ad soyad", ad);
        satirEkle(govde, 1, "Telefon", tel);
        satirEkle(govde, 2, "Şehir", sehir);
        tel.setToolTipText("05XXXXXXXXX — yalnızca rakam girilebilir");
        kart.add(govde, BorderLayout.CENTER);
        return kart;
    }

    private void satirEkle(JPanel p, int satir, String etiket, JComponent alan) {
        satirEkle(p, satir, Tema.etiket(etiket), alan);
    }

    private void satirEkle(JPanel p, int satir, JLabel etiket, JComponent alan) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = satir;
        c.insets = new Insets(4, 0, 4, 10);
        c.anchor = GridBagConstraints.WEST;
        p.add(etiket, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);
        alan.setFont(Tema.NORMAL);
        alan.setPreferredSize(new Dimension(160, 30));
        p.add(alan, c);
    }

    private JComponent onizlemeOlustur() {
        JPanel sag = new JPanel(new BorderLayout(0, 16));
        sag.setOpaque(false);
        sag.setPreferredSize(new Dimension(300, 0));

        JPanel ucretKarti = Tema.kart("Ücret Önizleme");
        JPanel ic = new JPanel();
        ic.setOpaque(false);
        ic.setLayout(new BoxLayout(ic, BoxLayout.Y_AXIS));
        ucretEtiketi.setFont(Tema.BUYUK_SAYI);
        ucretEtiketi.setForeground(Tema.METIN);
        ucretDetay.setFont(Tema.KUCUK);
        ucretDetay.setForeground(Tema.SOLUK);
        hedefEtiketi.setFont(Tema.KALIN);
        hedefEtiketi.setForeground(Tema.ANA);
        ic.add(ucretEtiketi);
        ic.add(ucretDetay);
        ic.add(aralik());
        ic.add(hedefEtiketi);
        ucretKarti.add(ic, BorderLayout.CENTER);

        JPanel sonKart = Tema.kart("Son Kabul Edilenler");
        JList<String> liste = new JList<>(sonKabuller);
        liste.setFont(Tema.MONO);
        JScrollPane kaydir = new JScrollPane(liste);
        kaydir.setBorder(BorderFactory.createLineBorder(Tema.KENAR));
        sonKart.add(kaydir, BorderLayout.CENTER);

        sag.add(ucretKarti, BorderLayout.NORTH);
        sag.add(sonKart, BorderLayout.CENTER);
        return sag;
    }

    // ------------------------------------------------------------ olaylar

    private void dinleyicileriBagla() {
        // 1) Dahili (inner) sınıf dinleyici: tek bir nesne, kaynağa göre karar verir
        ButonDinleyicisi butonDinleyicisi = new ButonDinleyicisi();
        kabulButonu.addActionListener(butonDinleyicisi);
        temizleButonu.addActionListener(butonDinleyicisi);

        // 2) Tek dahili sınıf tüm tür butonlarını dinler
        TurDinleyicisi turDinleyicisi = new TurDinleyicisi();
        rbStandart.addActionListener(turDinleyicisi);
        rbEkspres.addActionListener(turDinleyicisi);
        rbKirilabilir.addActionListener(turDinleyicisi);
        rbSogukZincir.addActionListener(turDinleyicisi);

        // 3) Lambda: şehir seçimi değişince hedef hattı göster
        aliciSehir.addActionListener(e -> ucretiGuncelle());

        // 4) Klavye olayları (KeyListener): sayısal alanlara yalnızca rakam
        KeyAdapter sayisalFiltre = new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                JTextField alan = (JTextField) e.getSource();
                boolean ayracVar = alan.getText().contains(",") || alan.getText().contains(".");
                // eksi yalnızca soğuk zincir sıcaklığının başında anlamlı
                boolean eksiOlur = c == '-' && alan == ekAlan && secilenTur() == KargoTuru.SOGUK_ZINCIR
                        && alan.getSelectionStart() == 0 && !alan.getText().substring(alan.getSelectionEnd()).contains("-");
                if (!(Character.isDigit(c) || eksiOlur || ((c == ',' || c == '.') && !ayracVar)
                        || c == KeyEvent.VK_BACK_SPACE || c == KeyEvent.VK_DELETE)) {
                    e.consume(); // karakteri yut
                    getToolkit().beep();
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                ucretiGuncelle(); // yazdıkça canlı hesapla
            }
        };
        agirlik.addKeyListener(sayisalFiltre);
        desi.addKeyListener(sayisalFiltre);
        ekAlan.addKeyListener(sayisalFiltre);

        KeyAdapter telefonFiltre = new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                JTextField alan = (JTextField) e.getSource();
                if (!Character.isDigit(e.getKeyChar()) || alan.getText().length() >= 11) {
                    if (e.getKeyChar() != KeyEvent.VK_BACK_SPACE) {
                        e.consume();
                    }
                }
            }
        };
        gondericiTel.addKeyListener(telefonFiltre);
        aliciTel.addKeyListener(telefonFiltre);

        // 5) Tüm alanlarda Enter = kabul, Esc = temizle (getKeyCode + VK_ sabitleri)
        KeyAdapter kisayollar = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    kabulEt();
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    temizle();
                }
            }
        };
        for (JComponent alan : Arrays.<JComponent>asList(gondericiAd, gondericiTel, gondericiSehir,
                aliciAd, aliciTel, aliciSehir, agirlik, desi, ekAlan)) {
            alan.addKeyListener(kisayollar);
        }
    }

    /** Dahili sınıf: dış sınıfın private alanlarına doğrudan erişebilir. */
    private class ButonDinleyicisi implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (e.getSource() == kabulButonu) {
                kabulEt();
            } else if (e.getSource() == temizleButonu) {
                temizle();
            }
        }
    }

    private class TurDinleyicisi implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            ekAlaniGuncelle();
            ucretiGuncelle();
        }
    }

    // ------------------------------------------------------------ iş

    private KargoTuru secilenTur() {
        return rbEkspres.isSelected() ? KargoTuru.EKSPRES
                : rbKirilabilir.isSelected() ? KargoTuru.KIRILABILIR
                : rbSogukZincir.isSelected() ? KargoTuru.SOGUK_ZINCIR
                : KargoTuru.STANDART;
    }

    /** Ek alanı seçili türe göre etiketler, açar/kapatır ve varsayılan değerine döndürür. */
    private void ekAlaniGuncelle() {
        KargoTuru tur = secilenTur();
        ekAlan.setEnabled(tur.ekAlanVar());
        if (tur.ekAlanVar()) {
            ekAlanEtiketi.setText(tur.getEkAlanEtiketi());
        }
        ekAlan.setText(String.valueOf((int) tur.getVarsayilanEkDeger()));
    }

    private static double sayi(JTextField alan) {
        String t = alan.getText().trim().replace(',', '.');
        return t.isEmpty() ? 0 : Double.parseDouble(t);
    }

    private void ucretiGuncelle() {
        Bolge bolge = Bolge.sehirdenBul((String) aliciSehir.getSelectedItem());
        hedefEtiketi.setText(rbKirilabilir.isSelected()
                ? "→ Hedef hat: HAT-HASSAS (özel işlem)"
                : "→ Hedef hat: HAT-" + (bolge == null ? "?" : bolge.name()));
        try {
            double a = sayi(agirlik);
            if (a <= 0) {
                ucretEtiketi.setText("—");
                ucretDetay.setText("Ücreti görmek için ağırlık girin");
                return;
            }
            double ucret = merkez.ucretOnizle(secilenTur(), a, sayi(desi), sayi(ekAlan));
            ucretEtiketi.setText(String.format("%.2f ₺", ucret));
            ucretEtiketi.setForeground(Tema.METIN);
            ucretDetay.setText(String.format("Ücretlendirme ölçüsü: %.2f · %%10 indirimle %.2f ₺",
                    Math.max(a, sayi(desi)), ucret * 0.9));
        } catch (NumberFormatException ex) {
            ucretEtiketi.setText("—");
            ucretDetay.setText("Sayısal alanları kontrol edin");
        } catch (GecersizKargoException ex) {
            ucretEtiketi.setText("—");
            ucretEtiketi.setForeground(Tema.TEHLIKE);
            ucretDetay.setText(ex.getMessage());
        }
    }

    private void kabulEt() {
        try {
            Kisi gonderici = new Kisi(gondericiAd.getText(), gondericiTel.getText(), (String) gondericiSehir.getSelectedItem());
            Kisi alici = new Kisi(aliciAd.getText(), aliciTel.getText(), (String) aliciSehir.getSelectedItem());
            Kargo k = merkez.kargoKabul(secilenTur(), gonderici, alici, sayi(agirlik), sayi(desi), sayi(ekAlan));
            sonKabuller.add(0, String.format("%s  %-12s %8.2f ₺", k.getTakipNo(), k.getTur(), k.ucretHesapla()));
            if (sonKabuller.size() > 12) {
                sonKabuller.remove(12);
            }
            mesajGoster("Kabul edildi: " + k.getTakipNo() + "", Tema.BASARI);
            kargoAlanlariniTemizle();
            agirlik.requestFocusInWindow();
            degisiklikBildir.run();
        } catch (GecersizKargoException ex) {
            mesajGoster("Hata: " + ex.getMessage(), Tema.TEHLIKE);
        } catch (NumberFormatException ex) {
            mesajGoster("Hata: Sayısal alanlar geçersiz", Tema.TEHLIKE);
        }
    }

    private void mesajGoster(String metin, Color renk) {
        mesaj.setText(metin);
        mesaj.setForeground(renk);
    }

    private void kargoAlanlariniTemizle() {
        agirlik.setText("");
        desi.setText("0");
        ekAlaniGuncelle();
        ucretiGuncelle();
    }

    private void temizle() {
        for (JTextField t : Arrays.asList(gondericiAd, gondericiTel, aliciAd, aliciTel)) {
            t.setText("");
        }
        rbStandart.setSelected(true);
        kargoAlanlariniTemizle();
        mesajGoster(" ", Tema.SOLUK);
        gondericiAd.requestFocusInWindow();
    }

    @Override
    public void yenile() {
        // form kendi durumunu tutar; dışarıdan yenilenecek veri yok
    }

    private static String[] sehirListesi() {
        List<String> sehirler = new ArrayList<>();
        for (Bolge b : Bolge.values()) {
            sehirler.addAll(Arrays.asList(b.getSehirler()));
        }
        sehirler.sort(Collator.getInstance(Locale.forLanguageTag("tr")));
        return sehirler.toArray(new String[0]);
    }
}
