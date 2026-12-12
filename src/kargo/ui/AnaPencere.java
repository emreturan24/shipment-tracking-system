package kargo.ui;

import kargo.istisna.KargoException;
import kargo.model.Bolge;
import kargo.model.KargoTuru;
import kargo.model.Kisi;
import kargo.servis.AyristirmaMerkezi;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Ana pencere. Pencerenin kendisi ActionListener'dır (FrameAsListenerDemo):
 * menü öğelerinin olayları actionPerformed içinde e.getSource() ile ayırt edilir.
 */
public class AnaPencere extends JFrame implements ActionListener {
    private final AyristirmaMerkezi merkez;
    private final JTabbedPane sekmeler = new JTabbedPane();
    private final List<Yenilenebilir> paneller = new ArrayList<>();
    private final AyristirmaBandiPaneli bant;
    private final JLabel durumCubugu = new JLabel();
    private boolean kaydedilmemisDegisiklik;

    private final JMenuItem miKaydet = new JMenuItem("Kaydet");
    private final JMenuItem miYukle = new JMenuItem("Diskten Yeniden Yükle");
    private final JMenuItem miRapor = new JMenuItem("Raporu Dışa Aktar…");
    private final JMenuItem miOrnek = new JMenuItem("Örnek Kargolar Ekle (20 adet)");
    private final JMenuItem miCikis = new JMenuItem("Çıkış");
    private final JMenuItem miAyristir = new JMenuItem("Ayrıştırmayı Başlat");
    private final JMenuItem miKisayollar = new JMenuItem("Klavye Kısayolları");
    private final JMenuItem miHakkinda = new JMenuItem("Hakkında");
    private final JMenuItem[] miSekmeler = new JMenuItem[4];

    public AnaPencere(AyristirmaMerkezi merkez) {
        super("Otomatik Kargo Ayrıştırma Merkezi");
        this.merkez = merkez;
        Runnable bildir = this::degisiklikOldu; // metot referansı → Runnable

        KargoKabulPaneli kabul = new KargoKabulPaneli(merkez, bildir);
        bant = new AyristirmaBandiPaneli(merkez, bildir);
        KargoListePaneli liste = new KargoListePaneli(merkez, bildir);
        RaporPaneli rapor = new RaporPaneli(merkez);
        paneller.add(kabul);
        paneller.add(bant);
        paneller.add(liste);
        paneller.add(rapor);

        sekmeler.setFont(Tema.ALT_BASLIK);
        sekmeler.addTab("  Kargo Kabul  ", kabul);
        sekmeler.addTab("  Ayrıştırma Bandı  ", bant);
        sekmeler.addTab("  Kargolar  ", liste);
        sekmeler.addTab("  Rapor  ", rapor);
        // Sekme değişince ilgili panel tazelenir (ChangeListener, lambda)
        sekmeler.addChangeListener(e -> paneller.get(sekmeler.getSelectedIndex()).yenile());

        setLayout(new BorderLayout());
        add(baslikCubugu(), BorderLayout.NORTH);
        add(sekmeler, BorderLayout.CENTER);
        add(durumCubuguOlustur(), BorderLayout.SOUTH);
        setJMenuBar(menuOlustur());

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE); // kapanışı biz yönetiyoruz
        addWindowListener(new PencereDinleyicisi());
        setMinimumSize(new Dimension(1180, 720));
        setSize(1320, 800);
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------ yerleşim

    private JPanel baslikCubugu() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Tema.KOYU);
        p.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 16));
        JPanel sol = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        sol.setOpaque(false);
        // Anonim sınıf ile Icon arayüzünün uygulanması: koli logosu çizilir
        JLabel logo = new JLabel(new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Tema.UYARI);
                g2.fillRoundRect(x, y + 6, 34, 28, 6, 6);
                g2.setColor(Tema.UYARI.darker());
                g2.fillRect(x + 13, y + 6, 8, 28);
                g2.setColor(new Color(0xFDE68A));
                g2.fillRoundRect(x - 2, y, 38, 9, 4, 4);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 36;
            }

            @Override
            public int getIconHeight() {
                return 34;
            }
        });
        JPanel yazilar = new JPanel(new BorderLayout());
        yazilar.setOpaque(false);
        JLabel baslik = new JLabel("Otomatik Kargo Ayrıştırma Merkezi");
        baslik.setFont(Tema.BASLIK);
        baslik.setForeground(Color.WHITE);
        JLabel alt = new JLabel("Kabul · Ayrıştırma · Sevkiyat · Teslimat");
        alt.setFont(Tema.KUCUK);
        alt.setForeground(new Color(0x94A3B8));
        yazilar.add(baslik, BorderLayout.CENTER);
        yazilar.add(alt, BorderLayout.SOUTH);
        sol.add(logo);
        sol.add(yazilar);
        p.add(sol, BorderLayout.WEST);
        p.add(new SaatPaneli(), BorderLayout.EAST);
        return p;
    }

    private JPanel durumCubuguOlustur() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Tema.KART);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.KENAR), BorderFactory.createEmptyBorder(5, 14, 5, 14)));
        durumCubugu.setFont(Tema.KUCUK);
        durumCubugu.setForeground(Tema.SOLUK);
        p.add(durumCubugu, BorderLayout.WEST);
        return p;
    }

    private JMenuBar menuOlustur() {
        JMenuBar bar = new JMenuBar();
        JMenu dosya = new JMenu("Dosya");
        JMenu islemler = new JMenu("İşlemler");
        JMenu gorunum = new JMenu("Görünüm");
        JMenu yardim = new JMenu("Yardım");

        // Klavye hızlandırıcıları: VK_ sabitleri + değiştirici tuşlar
        miKaydet.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK));
        miYukle.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK));
        miRapor.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_E, InputEvent.CTRL_DOWN_MASK));
        miOrnek.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK));
        miCikis.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK));
        miAyristir.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
        miKisayollar.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0));

        dosya.add(miKaydet);
        dosya.add(miYukle);
        dosya.add(miRapor);
        dosya.addSeparator();
        dosya.add(miCikis);
        islemler.add(miOrnek);
        islemler.add(miAyristir);
        String[] adlar = {"Kargo Kabul", "Ayrıştırma Bandı", "Kargolar", "Rapor"};
        for (int i = 0; i < miSekmeler.length; i++) {
            miSekmeler[i] = new JMenuItem(adlar[i]);
            miSekmeler[i].setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, InputEvent.CTRL_DOWN_MASK));
            miSekmeler[i].addActionListener(this);
            gorunum.add(miSekmeler[i]);
        }
        yardim.add(miKisayollar);
        yardim.add(miHakkinda);

        for (JMenuItem mi : new JMenuItem[]{miKaydet, miYukle, miRapor, miOrnek, miCikis, miAyristir, miKisayollar, miHakkinda}) {
            mi.addActionListener(this); // dinleyici: pencerenin kendisi
        }
        bar.add(dosya);
        bar.add(islemler);
        bar.add(gorunum);
        bar.add(yardim);
        return bar;
    }

    // ------------------------------------------------------------ olaylar

    @Override
    public void actionPerformed(ActionEvent e) {
        Object kaynak = e.getSource();
        if (kaynak == miKaydet) {
            kaydet();
        } else if (kaynak == miYukle) {
            yukle(true);
        } else if (kaynak == miRapor) {
            raporuDisaAktar();
        } else if (kaynak == miOrnek) {
            ornekVeriEkle(20);
        } else if (kaynak == miCikis) {
            cikis();
        } else if (kaynak == miAyristir) {
            sekmeler.setSelectedComponent(bant);
            bant.ayristirmayiBaslat();
        } else if (kaynak == miKisayollar) {
            kisayollariGoster();
        } else if (kaynak == miHakkinda) {
            JOptionPane.showMessageDialog(this,
                    "Otomatik Kargo Ayrıştırma Merkezi\nNesne Yönelimli Programlama Dersi Projesi\n\n"
                            + "Java Swing · Olaya Dayalı Programlama",
                    "Hakkında", JOptionPane.INFORMATION_MESSAGE);
        } else {
            for (int i = 0; i < miSekmeler.length; i++) {
                if (kaynak == miSekmeler[i]) {
                    sekmeler.setSelectedIndex(i);
                }
            }
        }
    }

    /** Pencere olayları (TestWindowEvent): WindowAdapter'dan türeyen dahili sınıf. */
    private class PencereDinleyicisi extends WindowAdapter {
        @Override
        public void windowOpened(WindowEvent e) {
            yukle(false);
        }

        @Override
        public void windowClosing(WindowEvent e) {
            cikis();
        }

        @Override
        public void windowIconified(WindowEvent e) {
            setTitle("Otomatik Kargo Ayrıştırma Merkezi (simge durumunda)");
        }

        @Override
        public void windowDeiconified(WindowEvent e) {
            setTitle("Otomatik Kargo Ayrıştırma Merkezi");
        }
    }

    // ------------------------------------------------------------ işlemler

    private void degisiklikOldu() {
        kaydedilmemisDegisiklik = true;
        tumunuYenile();
    }

    private void tumunuYenile() {
        for (Yenilenebilir p : paneller) {
            p.yenile();
        }
        durumCubugu.setText(String.format("%d kargo  ·  %d bekliyor  ·  ciro %,.2f ₺  ·  %s",
                merkez.listele().size(), merkez.ayristirmaKuyrugu().size(), merkez.toplamCiro(),
                kaydedilmemisDegisiklik ? "● kaydedilmemiş değişiklik var (Ctrl+S)" : "tüm değişiklikler kaydedildi"));
    }

    private void kaydet() {
        try {
            merkez.kaydet();
            kaydedilmemisDegisiklik = false;
            tumunuYenile();
        } catch (KargoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Kayıt hatası", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void yukle(boolean onayIste) {
        if (onayIste && kaydedilmemisDegisiklik && JOptionPane.showConfirmDialog(this,
                "Kaydedilmemiş değişiklikler kaybolacak. Devam edilsin mi?", "Yeniden Yükle",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            List<String> uyarilar = merkez.yukle();
            if (!uyarilar.isEmpty()) {
                JOptionPane.showMessageDialog(this, String.join("\n", uyarilar), "Yükleme uyarıları", JOptionPane.WARNING_MESSAGE);
            }
        } catch (KargoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Yükleme hatası", JOptionPane.ERROR_MESSAGE);
        }
        kaydedilmemisDegisiklik = false;
        tumunuYenile();
    }

    private void raporuDisaAktar() {
        JFileChooser secici = new JFileChooser();
        secici.setDialogTitle("Raporu Dışa Aktar");
        secici.setSelectedFile(new File("rapor_" + LocalDate.now() + ".txt"));
        if (secici.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File hedef = secici.getSelectedFile();
        if (hedef.exists() && JOptionPane.showConfirmDialog(this, hedef.getName() + " zaten var. Üzerine yazılsın mı?",
                "Raporu Dışa Aktar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            merkez.raporuDisaAktar(hedef.toPath());
            JOptionPane.showMessageDialog(this, "Rapor kaydedildi:\n" + hedef.getAbsolutePath(),
                    "Raporu Dışa Aktar", JOptionPane.INFORMATION_MESSAGE);
        } catch (KargoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Rapor hatası", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cikis() {
        if (kaydedilmemisDegisiklik) {
            int secim = JOptionPane.showConfirmDialog(this, "Değişiklikler kaydedilsin mi?", "Çıkış",
                    JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (secim == JOptionPane.CANCEL_OPTION || secim == JOptionPane.CLOSED_OPTION) {
                return;
            }
            if (secim == JOptionPane.YES_OPTION) {
                kaydet();
                if (kaydedilmemisDegisiklik) {
                    return; // kayıt başarısız, kapatma
                }
            }
        }
        dispose();
        System.exit(0);
    }

    /** Sunum için rastgele örnek kargolar üretir. */
    private void ornekVeriEkle(int adet) {
        String[] adlar = {"Ayşe Yılmaz", "Mehmet Kaya", "Zeynep Demir", "Can Öztürk", "Elif Şahin", "Burak Çelik",
                "Selin Arslan", "Emre Koç", "Deniz Aydın", "Murat Kurt", "Ece Polat", "Kerem Yıldız"};
        KargoTuru[] turler = {KargoTuru.STANDART, KargoTuru.STANDART, KargoTuru.STANDART, KargoTuru.EKSPRES,
                KargoTuru.EKSPRES, KargoTuru.KIRILABILIR, KargoTuru.SOGUK_ZINCIR};
        Random r = new Random();
        Bolge[] bolgeler = Bolge.values();
        int basarili = 0;
        for (int i = 0; i < adet; i++) {
            try {
                String[] gs = bolgeler[r.nextInt(bolgeler.length)].getSehirler();
                String[] as = bolgeler[r.nextInt(bolgeler.length)].getSehirler();
                Kisi g = new Kisi(adlar[r.nextInt(adlar.length)], "05" + (300000000 + r.nextInt(99999999)), gs[r.nextInt(gs.length)]);
                Kisi a = new Kisi(adlar[r.nextInt(adlar.length)], "05" + (300000000 + r.nextInt(99999999)), as[r.nextInt(as.length)]);
                KargoTuru tur = turler[r.nextInt(turler.length)];
                double agirlik = Math.round((0.5 + r.nextDouble() * 15) * 10) / 10.0;
                double desi = r.nextBoolean() ? Math.round(r.nextDouble() * 20 * 10) / 10.0 : 0;
                double ekDeger = tur == KargoTuru.KIRILABILIR ? 500 + r.nextInt(5000)
                        : tur == KargoTuru.SOGUK_ZINCIR ? r.nextInt(27) - 18 : 0; // beyan değeri / sıcaklık
                merkez.kargoKabul(tur, g, a, agirlik, desi, ekDeger);
                basarili++;
            } catch (KargoException ex) {
                // rastgele üretimde geçersiz kayıt olursa atla
            }
        }
        degisiklikOldu();
        JOptionPane.showMessageDialog(this, basarili + " örnek kargo kabul edildi.\nAyrıştırma için F5'e basın.",
                "Örnek Veri", JOptionPane.INFORMATION_MESSAGE);
    }

    private void kisayollariGoster() {
        String metin = "<html><table cellpadding=3>"
                + "<tr><td colspan=2><b>Genel</b></td></tr>"
                + "<tr><td>Ctrl+S</td><td>Kaydet</td></tr>"
                + "<tr><td>Ctrl+R</td><td>Diskten yeniden yükle</td></tr>"
                + "<tr><td>Ctrl+E</td><td>Raporu dışa aktar</td></tr>"
                + "<tr><td>Ctrl+N</td><td>Örnek kargo ekle</td></tr>"
                + "<tr><td>Ctrl+1..4</td><td>Sekmeler arası geçiş</td></tr>"
                + "<tr><td>F5</td><td>Ayrıştırmayı başlat</td></tr>"
                + "<tr><td colspan=2><b>Kargo Kabul</b></td></tr>"
                + "<tr><td>Enter / Esc</td><td>Kabul et / Formu temizle</td></tr>"
                + "<tr><td colspan=2><b>Ayrıştırma Bandı</b> (önce banda tıklayın)</td></tr>"
                + "<tr><td>Space</td><td>Duraklat / devam</td></tr>"
                + "<tr><td>↑ ↓</td><td>Hızı artır / azalt</td></tr>"
                + "<tr><td>B</td><td>Ayrıştırmayı başlat</td></tr>"
                + "<tr><td>1..8</td><td>Hattı sevk et</td></tr>"
                + "<tr><td colspan=2><b>Kargolar</b></td></tr>"
                + "<tr><td>Enter / çift tık</td><td>Detay</td></tr>"
                + "<tr><td>Delete</td><td>İptal et</td></tr>"
                + "</table></html>";
        JOptionPane.showMessageDialog(this, metin, "Klavye Kısayolları", JOptionPane.PLAIN_MESSAGE);
    }
}
