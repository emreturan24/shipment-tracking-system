package kargo.ui;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Başlık çubuğundaki analog + dijital saat (ClockAnimation örneği).
 * javax.swing.Timer her saniye ActionEvent üretir, panel yeniden çizilir.
 */
public class SaatPaneli extends JPanel {
    private static final DateTimeFormatter SAAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", Locale.forLanguageTag("tr"));
    private final Timer zamanlayici;

    public SaatPaneli() {
        setOpaque(false);
        setPreferredSize(new Dimension(250, 52));
        // Lambda ifadesi: ActionListener arayüzünün tek metodunu kısaca uygular
        zamanlayici = new Timer(1000, e -> repaint());
        zamanlayici.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        LocalDateTime simdi = LocalDateTime.now();

        int r = 22;
        int cx = getWidth() - r - 4;
        int cy = getHeight() / 2;
        g2.setColor(Tema.KOYU_2);
        g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);
        g2.setColor(new Color(0x94A3B8));
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30);
            g2.drawLine((int) (cx + Math.sin(a) * (r - 4)), (int) (cy - Math.cos(a) * (r - 4)),
                    (int) (cx + Math.sin(a) * (r - 1)), (int) (cy - Math.cos(a) * (r - 1)));
        }
        int sn = simdi.getSecond();
        int dk = simdi.getMinute();
        double saat = simdi.getHour() % 12 + dk / 60.0;
        akrep(g2, cx, cy, saat * 30, r * 0.5, 3f, Color.WHITE);
        akrep(g2, cx, cy, (dk + sn / 60.0) * 6, r * 0.75, 2f, Color.WHITE);
        akrep(g2, cx, cy, sn * 6, r * 0.85, 1f, Tema.UYARI);

        g2.setColor(Color.WHITE);
        g2.setFont(Tema.ALT_BASLIK);
        String s = simdi.format(SAAT);
        int metinX = cx - r - 12;
        g2.drawString(s, metinX - g2.getFontMetrics().stringWidth(s), cy);
        g2.setFont(Tema.KUCUK);
        g2.setColor(new Color(0xCBD5E1));
        String t = simdi.format(TARIH);
        g2.drawString(t, metinX - g2.getFontMetrics().stringWidth(t), cy + 15);
    }

    private void akrep(Graphics2D g2, int cx, int cy, double derece, double uzunluk, float kalinlik, Color c) {
        double a = Math.toRadians(derece);
        g2.setColor(c);
        g2.setStroke(new BasicStroke(kalinlik, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawLine(cx, cy, (int) (cx + Math.sin(a) * uzunluk), (int) (cy - Math.cos(a) * uzunluk));
        g2.setStroke(new BasicStroke(1f));
    }
}
