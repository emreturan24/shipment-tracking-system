package kargo.ui;

import kargo.istisna.HatDoluException;
import kargo.istisna.KargoException;
import kargo.model.Kargo;
import kargo.servis.AyristirmaHatti;
import kargo.servis.AyristirmaMerkezi;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

/**
 * Ayrıştırma bandının canlı animasyonu.
 * <ul>
 *   <li>javax.swing.Timer her 30 ms'de ActionEvent üretir → kutular ilerler (AnimationDemo)</li>
 *   <li>MouseListener: hatta tıklayınca içerik / sevk; MouseMotionListener: üzerine gelince vurgu,
 *       lejantı sürükleyerek taşıma (MoveMessageDemo)</li>
 *   <li>KeyListener: Space duraklat, ↑/↓ hız, B başlat, 1-8 hattı sevk et</li>
 * </ul>
 */
public class AyristirmaBandiPaneli extends JPanel implements Yenilenebilir {
    private static final int BANT_Y = 70;
    private static final int BANT_H = 36;
    private static final int KUTU = 26;
    private static final int LEJANT_G = 112;

    private final AyristirmaMerkezi merkez;
    private final Runnable degisiklikBildir;
    private final Tuval tuval = new Tuval();
    private final Timer animasyon;

    private final Deque<Kargo> kuyruk = new ArrayDeque<>();
    private final List<Kutu> kutular = new ArrayList<>();
    private final List<Kamyon> kamyonlar = new ArrayList<>();
    private int hiz = 6;
    private double bantKaymasi; // bant çizgilerinin hareketi
    private int fareHat = -1;
    private Point lejantKonumu; // ilk çizimde bekleme alanının altına yerleşir
    private Point surukleFark;
    private boolean lejantTasindi;
    private String sonOlay = "Hazır. Bekleyen kargoları işlemek için “Ayrıştırmayı Başlat”a basın.";

    private final RenkliButon baslatButonu = new RenkliButon("Ayrıştırmayı Başlat (B)", Tema.BASARI);
    private final RenkliButon duraklatButonu = new RenkliButon("Duraklat (Space)", Tema.UYARI);
    private final RenkliButon tumunuSevkButonu = new RenkliButon("Tüm Hatları Sevk Et", new Color(0x7C3AED));
    private final JSlider hizAyari = new JSlider(1, 12, hiz);
    private final JLabel bilgi = new JLabel();

    public AyristirmaBandiPaneli(AyristirmaMerkezi merkez, Runnable degisiklikBildir) {
        this.merkez = merkez;
        this.degisiklikBildir = degisiklikBildir;
        setLayout(new BorderLayout());
        setBackground(Tema.ARKA_PLAN);

        add(aracCubugu(), BorderLayout.NORTH);
        add(tuval, BorderLayout.CENTER);

        // Timer: kaynak nesne Timer, dinleyici dahili sınıf
        animasyon = new Timer(30, new AnimasyonDinleyicisi());
        animasyon.start();

        TuvalFareDinleyicisi fare = new TuvalFareDinleyicisi();
        tuval.addMouseListener(fare);        // tıklama, basma, bırakma
        tuval.addMouseMotionListener(fare);  // hareket, sürükleme
        tuval.addKeyListener(new TuvalKlavyeDinleyicisi());
        tuval.setFocusable(true);
    }

    private JPanel aracCubugu() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Tema.KART);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.KENAR), Tema.bosluk(10)));
        JPanel sol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        sol.setOpaque(false);
        sol.add(baslatButonu);
        sol.add(duraklatButonu);
        sol.add(tumunuSevkButonu);
        JLabel hizEtiketi = Tema.etiket("   Bant hızı");
        sol.add(hizEtiketi);
        hizAyari.setOpaque(false);
        hizAyari.setPreferredSize(new Dimension(140, 30));
        sol.add(hizAyari);
        p.add(sol, BorderLayout.WEST);
        bilgi.setFont(Tema.KUCUK);
        bilgi.setForeground(Tema.SOLUK);
        bilgi.setText("Space: duraklat · ↑/↓: hız · B: başlat · 1-8: hattı sevk et · Hatta tıkla: içerik");
        p.add(bilgi, BorderLayout.EAST);

        // Tek dinleyici, birden fazla kaynak: e.getSource() ile ayırt edilir (DetectSourceDemo)
        ActionListener butonlar = new ActionListener() { // anonim dahili sınıf
            @Override
            public void actionPerformed(ActionEvent e) {
                if (e.getSource() == baslatButonu) {
                    ayristirmayiBaslat();
                } else if (e.getSource() == duraklatButonu) {
                    duraklatDevamEt();
                } else if (e.getSource() == tumunuSevkButonu) {
                    tumunuSevkEt();
                }
                tuval.requestFocusInWindow();
            }
        };
        baslatButonu.addActionListener(butonlar);
        duraklatButonu.addActionListener(butonlar);
        tumunuSevkButonu.addActionListener(butonlar);
        hizAyari.addChangeListener(e -> hiz = hizAyari.getValue());
        return p;
    }

    // ================================================================ komutlar

    public void ayristirmayiBaslat() {
        int eklenen = 0;
        for (Kargo k : merkez.ayristirmaKuyrugu()) {
            if (!kuyruk.contains(k) && !animasyondaMi(k)) {
                kuyruk.add(k);
                eklenen++;
            }
        }
        sonOlay = eklenen == 0 ? "Ayrıştırılacak yeni kargo yok." : eklenen + " kargo banda alındı.";
        if (!animasyon.isRunning()) {
            duraklatDevamEt();
        }
        tuval.repaint();
    }

    private boolean animasyondaMi(Kargo k) {
        for (Kutu kutu : kutular) {
            if (kutu.kargo == k) {
                return true;
            }
        }
        return false;
    }

    private void duraklatDevamEt() {
        if (animasyon.isRunning()) {
            animasyon.stop();
            duraklatButonu.setText("Devam Et (Space)");
            sonOlay = "Bant duraklatıldı.";
        } else {
            animasyon.start();
            duraklatButonu.setText("Duraklat (Space)");
        }
        tuval.repaint();
    }

    private void hattiSevkEt(int indeks, boolean onayIste) {
        List<AyristirmaHatti> hatlar = merkez.getHatlar();
        if (indeks < 0 || indeks >= hatlar.size()) {
            return;
        }
        AyristirmaHatti hat = hatlar.get(indeks);
        if (hat.getKargoSayisi() == 0) {
            sonOlay = hat.getKod() + " boş, sevk edilecek kargo yok.";
            tuval.repaint();
            return;
        }
        if (onayIste && JOptionPane.showConfirmDialog(this,
                hat.getKod() + " hattındaki " + hat.getKargoSayisi() + " kargo araca yüklensin mi?",
                "Sevk Onayı", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            int adet = merkez.sevkEt(hat.getKod());
            kamyonlar.add(new Kamyon(hatMerkezX(indeks), adet, hat.getBolge() == null ? Tema.KIRILABILIR : Tema.ANA));
            sonOlay = "SEVK: " + hat.getKod() + ": " + adet + " kargo sevk edildi.";
            degisiklikBildir.run();
        } catch (KargoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tumunuSevkEt() {
        int toplam = 0;
        for (AyristirmaHatti h : merkez.getHatlar()) {
            toplam += h.getKargoSayisi();
        }
        if (toplam == 0) {
            sonOlay = "Sevk edilecek kargo yok.";
            tuval.repaint();
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Tüm hatlardaki " + toplam + " kargo sevk edilsin mi?",
                "Toplu Sevk", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            for (int i = 0; i < merkez.getHatlar().size(); i++) {
                if (merkez.getHatlar().get(i).getKargoSayisi() > 0) {
                    hattiSevkEt(i, false);
                }
            }
            sonOlay = "SEVK: Toplam " + toplam + " kargo sevk edildi.";
        }
    }

    private void hatIceriginiGoster(int indeks) {
        AyristirmaHatti hat = merkez.getHatlar().get(indeks);
        DefaultListModel<String> model = new DefaultListModel<>();
        for (Kargo k : hat.getKargolar()) {
            model.addElement(String.format("%s  %-11s → %s", k.getTakipNo(), k.getTur(), k.getAlici().getSehir()));
        }
        if (model.isEmpty()) {
            model.addElement("(hat boş)");
        }
        JList<String> liste = new JList<>(model);
        liste.setFont(Tema.MONO);
        JScrollPane kaydir = new JScrollPane(liste);
        kaydir.setPreferredSize(new Dimension(360, 220));
        Object[] secenekler = {"Sevk Et", "Kapat"};
        int secim = JOptionPane.showOptionDialog(this, kaydir,
                hat.getKod() + " — " + hat.getKargoSayisi() + "/" + hat.getKapasite(),
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, secenekler, secenekler[1]);
        if (secim == 0) {
            hattiSevkEt(indeks, false);
        }
    }

    // ================================================================ animasyon

    /** Timer'ın her tetiklenişinde çalışan dahili sınıf. */
    private class AnimasyonDinleyicisi implements ActionListener {
        private int sonUretim;

        @Override
        public void actionPerformed(ActionEvent e) {
            bantKaymasi = (bantKaymasi + hiz) % 24;
            sonUretim++;
            // Önceki kutu yeterince ilerlediyse kuyruktan yeni kutu çıkar
            if (!kuyruk.isEmpty() && sonUretim * hiz > KUTU + 34) {
                kutuOlustur(kuyruk.poll());
                sonUretim = 0;
            }
            for (Iterator<Kutu> it = kutular.iterator(); it.hasNext(); ) {
                if (it.next().ilerle()) {
                    it.remove();
                }
            }
            for (Iterator<Kamyon> it = kamyonlar.iterator(); it.hasNext(); ) {
                Kamyon k = it.next();
                k.x += hiz * 1.5;
                if (k.x > tuval.getWidth() + 40) {
                    it.remove();
                }
            }
            tuval.repaint();
        }
    }

    private void kutuOlustur(Kargo k) {
        int hedef = -1;
        try {
            hedef = merkez.getHatlar().indexOf(merkez.hedefHatBul(k));
        } catch (KargoException ex) {
            // hedef yok → bekleme alanına gider
        }
        kutular.add(new Kutu(k, hedef));
    }

    /** Banttaki tek bir kargo kutusu. */
    private class Kutu {
        final Kargo kargo;
        int hedef;
        double x = 20;
        double y = BANT_Y + (BANT_H - KUTU) / 2.0;
        boolean dusuyor;
        boolean reddedildi;

        Kutu(Kargo kargo, int hedef) {
            this.kargo = kargo;
            this.hedef = hedef;
        }

        /** @return kutu işini bitirdiyse true */
        boolean ilerle() {
            if (dusuyor) {
                y += hiz * 1.6;
                double taban = hedef >= 0 ? hatKutusu(hedef).y + hatKutusu(hedef).height - KUTU - 6 : beklemeAlani().y + 40;
                if (y >= taban) {
                    degisiklikBildir.run();
                    return true;
                }
                return false;
            }
            double hedefX = (hedef >= 0 ? hatMerkezX(hedef) : beklemeAlani().getCenterX()) - KUTU / 2.0;
            x = Math.min(x + hiz, hedefX);
            if (x >= hedefX) {
                if (hedef >= 0) {
                    try {
                        AyristirmaHatti hat = merkez.ayristir(kargo);
                        sonOlay = kargo.getTakipNo() + " (" + kargo.getTur() + ") → " + hat.getKod();
                        dusuyor = true;
                    } catch (HatDoluException ex) {
                        sonOlay = "⚠ " + kargo.getTakipNo() + ": " + ex.getMessage() + " — bekleme alanına alındı";
                        reddet();
                    } catch (KargoException ex) {
                        sonOlay = "⚠ " + kargo.getTakipNo() + ": " + ex.getMessage();
                        reddet();
                    }
                } else {
                    dusuyor = true;
                }
            }
            return false;
        }

        private void reddet() {
            reddedildi = true;
            hedef = -1;
        }

        Rectangle sinir() {
            return new Rectangle((int) x, (int) y, KUTU, KUTU);
        }
    }

    private static class Kamyon {
        double x;
        final int yuk;
        final Color renk;

        Kamyon(double x, int yuk, Color renk) {
            this.x = x - 30;
            this.yuk = yuk;
            this.renk = renk;
        }
    }

    // ================================================================ geometri

    private int bantSonu() {
        return tuval.getWidth() - 150;
    }

    private double hatAraligi() {
        int n = merkez.getHatlar().size();
        return (bantSonu() - 60 - 50) / (double) (n - 1);
    }

    private int hatMerkezX(int i) {
        return (int) (80 + i * hatAraligi());
    }

    private Rectangle hatKutusu(int i) {
        int g = (int) Math.min(hatAraligi() - 14, 120);
        int y = BANT_Y + BANT_H + 56;
        int h = Math.max(140, tuval.getHeight() - y - 140);
        return new Rectangle(hatMerkezX(i) - g / 2, y, g, h);
    }

    private Rectangle beklemeAlani() {
        return new Rectangle(bantSonu() + 34, BANT_Y - 10, 112, 88);
    }

    private Rectangle lejantSiniri() {
        if (!lejantTasindi) { // kullanıcı taşımadıysa pencere boyutuna göre konumlan
            lejantKonumu = new Point(bantSonu() + 34, BANT_Y + 100);
        }
        return new Rectangle(lejantKonumu.x, lejantKonumu.y, LEJANT_G, 92);
    }

    private int fareAltindakiHat(Point p) {
        for (int i = 0; i < merkez.getHatlar().size(); i++) {
            if (hatKutusu(i).contains(p)) {
                return i;
            }
        }
        return -1;
    }

    // ================================================================ olay dinleyiciler

    /** MouseAdapter hem MouseListener hem MouseMotionListener'ı boş uygular. */
    private class TuvalFareDinleyicisi extends MouseAdapter {
        @Override
        public void mousePressed(MouseEvent e) {
            tuval.requestFocusInWindow();
            if (lejantSiniri().contains(e.getPoint())) {
                surukleFark = new Point(e.getX() - lejantKonumu.x, e.getY() - lejantKonumu.y);
                tuval.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            surukleFark = null;
            tuval.setCursor(Cursor.getDefaultCursor());
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (surukleFark != null) { // MoveMessageDemo: mesajı fareyle taşı
                lejantTasindi = true;
                lejantKonumu = new Point(
                        Math.max(0, Math.min(e.getX() - surukleFark.x, tuval.getWidth() - LEJANT_G)),
                        Math.max(0, Math.min(e.getY() - surukleFark.y, tuval.getHeight() - 92)));
                tuval.repaint();
            }
        }

        @Override
        public void mouseMoved(MouseEvent e) {
            int onceki = fareHat;
            fareHat = fareAltindakiHat(e.getPoint());
            String ipucu = null;
            for (Kutu k : kutular) {
                if (k.sinir().contains(e.getPoint())) {
                    Kargo kg = k.kargo;
                    ipucu = String.format("<html><b>%s</b> · %s<br>%s → %s<br>%.2f kg · %.2f ₺</html>",
                            kg.getTakipNo(), kg.getTur(), kg.getGonderici().getSehir(), kg.getAlici().getSehir(),
                            kg.getAgirlik(), kg.ucretHesapla());
                }
            }
            if (ipucu == null && fareHat >= 0) {
                AyristirmaHatti h = merkez.getHatlar().get(fareHat);
                ipucu = "<html><b>" + h.getKod() + "</b><br>" + h.getAciklama() + "<br>Tıkla: içerik / sevk</html>";
            } else if (ipucu == null && lejantSiniri().contains(e.getPoint())) {
                ipucu = "Sürükleyerek taşıyabilirsiniz";
            }
            tuval.setToolTipText(ipucu);
            tuval.setCursor(Cursor.getPredefinedCursor(fareHat >= 0 ? Cursor.HAND_CURSOR
                    : lejantSiniri().contains(e.getPoint()) ? Cursor.MOVE_CURSOR : Cursor.DEFAULT_CURSOR));
            if (onceki != fareHat) {
                tuval.repaint();
            }
        }

        @Override
        public void mouseExited(MouseEvent e) {
            fareHat = -1;
            tuval.repaint();
        }

        @Override
        public void mouseClicked(MouseEvent e) {
            int hat = fareAltindakiHat(e.getPoint());
            if (hat >= 0) {
                hatIceriginiGoster(hat);
            }
        }
    }

    /** KeyEvent: getKeyCode() özel tuşlar için, getKeyChar() karakterler için. */
    private class TuvalKlavyeDinleyicisi extends KeyAdapter {
        @Override
        public void keyPressed(KeyEvent e) {
            switch (e.getKeyCode()) {
                case KeyEvent.VK_SPACE:
                    duraklatDevamEt();
                    break;
                case KeyEvent.VK_UP:
                case KeyEvent.VK_RIGHT:
                    hizAyari.setValue(hiz + 1);
                    break;
                case KeyEvent.VK_DOWN:
                case KeyEvent.VK_LEFT:
                    hizAyari.setValue(hiz - 1);
                    break;
                default:
                    break;
            }
        }

        @Override
        public void keyTyped(KeyEvent e) {
            char c = e.getKeyChar();
            if (c == 'b' || c == 'B') {
                ayristirmayiBaslat();
            } else if (c >= '1' && c <= '9') {
                hattiSevkEt(c - '1', true);
            }
        }
    }

    // ================================================================ çizim

    private class Tuval extends JPanel {
        Tuval() {
            setBackground(new Color(0xF8FAFC));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            bantCiz(g2);
            hatlariCiz(g2);
            beklemeCiz(g2);
            for (Kutu k : kutular) {
                kutuCiz(g2, k);
            }
            kamyonlariCiz(g2);
            lejantCiz(g2);
            durumCiz(g2);
            if (isFocusOwner()) {
                g2.setColor(Tema.acik(Tema.ANA, 0.5));
                g2.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
            }
        }

        private void bantCiz(Graphics2D g2) {
            g2.setColor(new Color(0x475569));
            g2.fillRoundRect(10, BANT_Y, bantSonu() + 10, BANT_H, BANT_H, BANT_H);
            g2.setColor(new Color(0x64748B));
            g2.setStroke(new BasicStroke(2));
            for (double x = 20 + bantKaymasi; x < bantSonu() + 10; x += 24) {
                g2.drawLine((int) x, BANT_Y + 4, (int) x - 8, BANT_Y + BANT_H - 4);
            }
            g2.setStroke(new BasicStroke(1));
            g2.setColor(Tema.SOLUK);
            g2.setFont(Tema.KALIN);
            g2.drawString("GİRİŞ  ·  sırada: " + (kuyruk.size()) + "  ·  bantta: " + kutular.size(), 14, BANT_Y - 12);
            // hat ağızları
            for (int i = 0; i < merkez.getHatlar().size(); i++) {
                int cx = hatMerkezX(i);
                g2.setColor(new Color(0xCBD5E1));
                g2.fillPolygon(new int[]{cx - 18, cx + 18, cx + 10, cx - 10},
                        new int[]{BANT_Y + BANT_H, BANT_Y + BANT_H, BANT_Y + BANT_H + 56, BANT_Y + BANT_H + 56}, 4);
            }
        }

        private void hatlariCiz(Graphics2D g2) {
            List<AyristirmaHatti> hatlar = merkez.getHatlar();
            for (int i = 0; i < hatlar.size(); i++) {
                AyristirmaHatti h = hatlar.get(i);
                Rectangle r = hatKutusu(i);
                Color renk = h.getBolge() == null ? Tema.KIRILABILIR : Tema.ANA;
                g2.setColor(i == fareHat ? Tema.acik(renk, 0.85) : Color.WHITE);
                g2.fillRoundRect(r.x, r.y, r.width, r.height, 12, 12);
                // doluluk
                double oran = h.getKargoSayisi() / (double) h.getKapasite();
                int dolH = (int) ((r.height - 4) * oran);
                Color dolRenk = oran >= 1 ? Tema.TEHLIKE : oran >= 0.75 ? Tema.UYARI : Tema.acik(renk, 0.55);
                g2.setColor(dolRenk);
                g2.fillRoundRect(r.x + 2, r.y + r.height - 2 - dolH, r.width - 4, dolH, 10, 10);
                g2.setColor(i == fareHat ? renk : Tema.KENAR);
                g2.setStroke(new BasicStroke(i == fareHat ? 2.5f : 1.5f));
                g2.drawRoundRect(r.x, r.y, r.width, r.height, 12, 12);
                g2.setStroke(new BasicStroke(1));

                g2.setColor(Tema.METIN);
                g2.setFont(Tema.ALT_BASLIK);
                ortala(g2, h.getKargoSayisi() + "/" + h.getKapasite(), r.x + r.width / 2, r.y + 26);
                g2.setFont(Tema.KUCUK);
                g2.setColor(Tema.SOLUK);
                ortala(g2, String.format("%%%.0f", oran * 100), r.x + r.width / 2, r.y + 42);

                g2.setFont(Tema.KALIN);
                g2.setColor(renk.darker());
                String ad = h.getKod().replace("HAT-", "").replace("_ANADOLU", " AND.").replace('_', ' ');
                ortala(g2, ad, r.x + r.width / 2, r.y + r.height + 18);
                g2.setFont(Tema.KUCUK);
                g2.setColor(Tema.SOLUK);
                ortala(g2, "[" + (i + 1) + "]", r.x + r.width / 2, r.y + r.height + 32);
            }
        }

        private void beklemeCiz(Graphics2D g2) {
            Rectangle r = beklemeAlani();
            g2.setColor(new Color(0xFEF2F2));
            g2.fillRoundRect(r.x, r.y, r.width, r.height, 12, 12);
            g2.setColor(new Color(0xFCA5A5));
            float[] kesik = {6f, 4f};
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, kesik, 0f));
            g2.drawRoundRect(r.x, r.y, r.width, r.height, 12, 12);
            g2.setStroke(new BasicStroke(1));
            g2.setColor(Tema.TEHLIKE);
            g2.setFont(Tema.KALIN);
            ortala(g2, "BEKLEME", (int) r.getCenterX(), r.y + r.height - 30);
            g2.setFont(Tema.KUCUK);
            int bekleyen = merkez.ayristirmaKuyrugu().size();
            ortala(g2, bekleyen + " kargo", (int) r.getCenterX(), r.y + r.height - 14);
        }

        private void kutuCiz(Graphics2D g2, Kutu k) {
            Rectangle r = k.sinir();
            Color renk = k.reddedildi ? Tema.TEHLIKE : Tema.turRengi(k.kargo);
            g2.setColor(new Color(0, 0, 0, 40));
            g2.fillRoundRect(r.x + 2, r.y + 3, r.width, r.height, 6, 6);
            g2.setColor(renk);
            g2.fillRoundRect(r.x, r.y, r.width, r.height, 6, 6);
            g2.setColor(renk.darker());
            g2.drawLine(r.x + r.width / 2, r.y, r.x + r.width / 2, r.y + r.height); // koli bandı
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
            String etiket = k.kargo.getTakipNo().replace("KRG", "");
            ortala(g2, etiket, r.x + r.width / 2, r.y + r.height / 2 + 4);
        }

        private void kamyonlariCiz(Graphics2D g2) {
            int y = getHeight() - 78;
            g2.setColor(new Color(0xE2E8F0));
            g2.fillRect(0, y + 38, getWidth(), 14);
            g2.setColor(Color.WHITE);
            for (int x = 0; x < getWidth(); x += 40) {
                g2.fillRect(x + 10, y + 44, 18, 2);
            }
            for (Kamyon k : kamyonlar) {
                int x = (int) k.x;
                g2.setColor(k.renk);
                g2.fillRoundRect(x, y, 60, 36, 6, 6);
                g2.setColor(k.renk.darker());
                g2.fillRoundRect(x + 62, y + 12, 22, 24, 6, 6);
                g2.setColor(new Color(0xBAE6FD));
                g2.fillRect(x + 70, y + 16, 10, 8);
                g2.setColor(Tema.KOYU);
                g2.fillOval(x + 8, y + 32, 14, 14);
                g2.fillOval(x + 64, y + 32, 14, 14);
                g2.setColor(Color.WHITE);
                g2.setFont(Tema.KALIN);
                ortala(g2, k.yuk + " koli", x + 30, y + 23);
            }
        }

        private void lejantCiz(Graphics2D g2) {
            Rectangle r = lejantSiniri();
            g2.setColor(new Color(255, 255, 255, 235));
            g2.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
            g2.setColor(Tema.KENAR);
            g2.drawRoundRect(r.x, r.y, r.width, r.height, 10, 10);
            g2.setFont(Tema.KALIN);
            g2.setColor(Tema.METIN);
            g2.drawString("Kargo türleri", r.x + 10, r.y + 18);
            String[] adlar = {"Standart", "Ekspres", "Kırılabilir"};
            Color[] renkler = {Tema.STANDART, Tema.EKSPRES, Tema.KIRILABILIR};
            g2.setFont(Tema.KUCUK);
            for (int i = 0; i < adlar.length; i++) {
                int yy = r.y + 30 + i * 19;
                g2.setColor(renkler[i]);
                g2.fillRoundRect(r.x + 10, yy, 14, 14, 4, 4);
                g2.setColor(Tema.KOYU_2);
                g2.drawString(adlar[i], r.x + 32, yy + 11);
            }
        }

        private void durumCiz(Graphics2D g2) {
            g2.setColor(Tema.KOYU);
            g2.fillRect(0, getHeight() - 24, getWidth(), 24);
            g2.setColor(animasyon.isRunning() ? new Color(0x4ADE80) : Tema.UYARI);
            g2.fillOval(10, getHeight() - 16, 8, 8);
            g2.setColor(Color.WHITE);
            g2.setFont(Tema.KUCUK);
            g2.drawString((animasyon.isRunning() ? "ÇALIŞIYOR" : "DURAKLATILDI") + "  ·  hız " + hiz + "  ·  " + sonOlay,
                    26, getHeight() - 8);
        }

        private void ortala(Graphics2D g2, String s, int cx, int y) {
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(s, cx - fm.stringWidth(s) / 2, y);
        }
    }

    @Override
    public void yenile() {
        tuval.repaint();
    }
}
