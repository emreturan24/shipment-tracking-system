package kargo.ui;

import kargo.model.EkspresKargo;
import kargo.model.Kargo;
import kargo.model.KargoDurumu;
import kargo.model.KirilabilirKargo;
import kargo.servis.AyristirmaHatti;
import kargo.servis.AyristirmaMerkezi;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.List;

/** Özet kartları ve hat doluluk / tür dağılımı grafikleri. */
public class RaporPaneli extends JPanel implements Yenilenebilir {
    private final AyristirmaMerkezi merkez;
    private final JLabel[] degerler = new JLabel[6];
    private final Grafik hatGrafigi = new Grafik(true);
    private final Grafik turGrafigi = new Grafik(false);

    public RaporPaneli(AyristirmaMerkezi merkez) {
        this.merkez = merkez;
        setLayout(new BorderLayout(0, 16));
        setBackground(Tema.ARKA_PLAN);
        setBorder(Tema.bosluk(18));

        String[] basliklar = {"Toplam Kargo", "Kabul Edildi", "Ayrıştırıldı", "Sevk Edildi", "Teslim Edildi", "Toplam Ciro"};
        Color[] renkler = {Tema.METIN, Tema.UYARI, Tema.ANA, new Color(0x7C3AED), Tema.BASARI, Tema.METIN};
        JPanel kartlar = new JPanel(new GridLayout(1, 6, 12, 0));
        kartlar.setOpaque(false);
        for (int i = 0; i < basliklar.length; i++) {
            JPanel kart = Tema.kart(null);
            JLabel baslik = new JLabel(basliklar[i]);
            baslik.setFont(Tema.KUCUK);
            baslik.setForeground(Tema.SOLUK);
            degerler[i] = new JLabel("0");
            degerler[i].setFont(i == 5 ? Tema.BASLIK : Tema.BUYUK_SAYI);
            degerler[i].setForeground(renkler[i]);
            kart.add(baslik, BorderLayout.NORTH);
            kart.add(degerler[i], BorderLayout.CENTER);
            kartlar.add(kart);
        }

        JPanel grafikler = new JPanel(new GridLayout(1, 2, 16, 0));
        grafikler.setOpaque(false);
        JPanel k1 = Tema.kart("Hat Doluluk Oranları");
        k1.add(hatGrafigi, BorderLayout.CENTER);
        JPanel k2 = Tema.kart("Tür Dağılımı ve Ciro Payı");
        k2.add(turGrafigi, BorderLayout.CENTER);
        grafikler.add(k1);
        grafikler.add(k2);

        add(kartlar, BorderLayout.NORTH);
        add(grafikler, BorderLayout.CENTER);
        yenile();
    }

    @Override
    public void yenile() {
        degerler[0].setText(String.valueOf(merkez.listele().size()));
        KargoDurumu[] d = KargoDurumu.values();
        for (int i = 0; i < d.length; i++) {
            degerler[i + 1].setText(String.valueOf(merkez.listele(d[i]).size()));
        }
        degerler[5].setText(String.format("%,.2f ₺", merkez.toplamCiro()));
        repaint();
    }

    private class Grafik extends JPanel {
        private final boolean hatGrafigi;

        Grafik(boolean hatGrafigi) {
            this.hatGrafigi = hatGrafigi;
            setOpaque(false);
            setPreferredSize(new Dimension(300, 300));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (hatGrafigi) {
                hatCiz(g2);
            } else {
                turCiz(g2);
            }
        }

        private void hatCiz(Graphics2D g2) {
            List<AyristirmaHatti> hatlar = merkez.getHatlar();
            int etiketG = 130;
            int satirH = Math.min(32, getHeight() / hatlar.size());
            int barG = getWidth() - etiketG - 70;
            g2.setFont(Tema.KUCUK);
            for (int i = 0; i < hatlar.size(); i++) {
                AyristirmaHatti h = hatlar.get(i);
                int y = i * satirH + 4;
                double oran = h.getKargoSayisi() / (double) h.getKapasite();
                g2.setColor(Tema.KOYU_2);
                g2.drawString(h.getKod().replace("HAT-", ""), 0, y + satirH / 2 + 4);
                g2.setColor(new Color(0xF1F5F9));
                g2.fillRoundRect(etiketG, y + 6, barG, satirH - 12, 8, 8);
                Color renk = oran >= 1 ? Tema.TEHLIKE : oran >= 0.75 ? Tema.UYARI : h.getBolge() == null ? Tema.KIRILABILIR : Tema.ANA;
                g2.setColor(renk);
                g2.fillRoundRect(etiketG, y + 6, (int) (barG * oran), satirH - 12, 8, 8);
                g2.setColor(Tema.SOLUK);
                g2.drawString(h.getKargoSayisi() + "/" + h.getKapasite(), etiketG + barG + 8, y + satirH / 2 + 4);
            }
        }

        private void turCiz(Graphics2D g2) {
            int[] adet = new int[3];
            double[] ciro = new double[3];
            for (Kargo k : merkez.listele()) {
                int i = k instanceof EkspresKargo ? 1 : k instanceof KirilabilirKargo ? 2 : 0;
                adet[i]++;
                ciro[i] += k.ucretHesapla(); // polimorfik çağrı
            }
            String[] adlar = {"Standart", "Ekspres", "Kırılabilir"};
            Color[] renkler = {Tema.STANDART, Tema.EKSPRES, Tema.KIRILABILIR};
            int toplam = adet[0] + adet[1] + adet[2];
            double toplamCiro = ciro[0] + ciro[1] + ciro[2];

            int cap = Math.min(getHeight() - 20, getWidth() / 2 - 20);
            int x = 10, y = 10;
            if (toplam == 0) {
                g2.setColor(Tema.KENAR);
                g2.fillOval(x, y, cap, cap);
            } else {
                double baslangic = 90;
                for (int i = 0; i < 3; i++) {
                    double aci = 360.0 * adet[i] / toplam;
                    g2.setColor(renkler[i]);
                    g2.fillArc(x, y, cap, cap, (int) Math.round(baslangic), (int) Math.ceil(aci));
                    baslangic += aci;
                }
            }
            g2.setColor(Color.WHITE);
            int ic = cap / 2;
            g2.fillOval(x + cap / 4, y + cap / 4, ic, ic); // halka grafik
            g2.setColor(Tema.METIN);
            g2.setFont(Tema.BASLIK);
            FontMetrics fm = g2.getFontMetrics();
            String s = String.valueOf(toplam);
            g2.drawString(s, x + cap / 2 - fm.stringWidth(s) / 2, y + cap / 2 + 7);

            int lx = x + cap + 24;
            for (int i = 0; i < 3; i++) {
                int ly = y + 20 + i * 52;
                g2.setColor(renkler[i]);
                g2.fillRoundRect(lx, ly, 14, 14, 4, 4);
                g2.setColor(Tema.METIN);
                g2.setFont(Tema.KALIN);
                g2.drawString(adlar[i] + "  —  " + adet[i] + " adet", lx + 22, ly + 12);
                g2.setFont(Tema.KUCUK);
                g2.setColor(Tema.SOLUK);
                g2.drawString(String.format("%,.2f ₺  (%%%.0f ciro)", ciro[i],
                        toplamCiro == 0 ? 0 : 100 * ciro[i] / toplamCiro), lx + 22, ly + 30);
            }
        }
    }
}
