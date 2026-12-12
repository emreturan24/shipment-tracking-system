package kargo.ui;

import kargo.model.Kargo;
import kargo.model.KargoDurumu;
import kargo.model.KargoTuru;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.Border;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/** Uygulama genelindeki renkler, yazı tipleri ve bileşen fabrikaları. */
public final class Tema {
    public static final Color KOYU = new Color(0x1E293B);
    public static final Color KOYU_2 = new Color(0x334155);
    public static final Color ARKA_PLAN = new Color(0xF1F5F9);
    public static final Color KART = Color.WHITE;
    public static final Color KENAR = new Color(0xE2E8F0);
    public static final Color METIN = new Color(0x0F172A);
    public static final Color SOLUK = new Color(0x64748B);

    public static final Color ANA = new Color(0x2563EB);
    public static final Color BASARI = new Color(0x16A34A);
    public static final Color UYARI = new Color(0xF59E0B);
    public static final Color TEHLIKE = new Color(0xDC2626);

    public static final Color STANDART = new Color(0x3B82F6);
    public static final Color EKSPRES = new Color(0xF59E0B);
    public static final Color KIRILABILIR = new Color(0xDB2777);
    public static final Color SOGUK_ZINCIR = new Color(0x0D9488);

    public static final Font BASLIK = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font ALT_BASLIK = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font NORMAL = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font KUCUK = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font KALIN = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font BUYUK_SAYI = new Font("Segoe UI", Font.BOLD, 34);
    public static final Font MONO = new Font("Consolas", Font.PLAIN, 13);

    private Tema() {
    }

    public static Color turRengi(Kargo k) {
        return turRengi(k.getKargoTuru());
    }

    public static Color turRengi(KargoTuru tur) {
        switch (tur) {
            case EKSPRES: return EKSPRES;
            case KIRILABILIR: return KIRILABILIR;
            case SOGUK_ZINCIR: return SOGUK_ZINCIR;
            default: return STANDART;
        }
    }

    public static Color durumRengi(KargoDurumu d) {
        switch (d) {
            case KABUL_EDILDI: return UYARI;
            case AYRISTIRILDI: return ANA;
            case SEVK_EDILDI: return new Color(0x7C3AED);
            default: return BASARI;
        }
    }

    /** Başlıklı beyaz kart paneli. */
    public static JPanel kart(String baslik) {
        JPanel kart = new JPanel(new BorderLayout(0, 10));
        kart.setBackground(KART);
        kart.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(KENAR), BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        if (baslik != null) {
            JLabel l = new JLabel(baslik);
            l.setFont(ALT_BASLIK);
            l.setForeground(METIN);
            kart.add(l, BorderLayout.NORTH);
        }
        return kart;
    }

    public static JLabel etiket(String metin) {
        JLabel l = new JLabel(metin);
        l.setFont(KALIN);
        l.setForeground(KOYU_2);
        return l;
    }

    public static Border bosluk(int b) {
        return BorderFactory.createEmptyBorder(b, b, b, b);
    }

    public static Color acik(Color c, double oran) {
        return new Color(
                (int) (c.getRed() + (255 - c.getRed()) * oran),
                (int) (c.getGreen() + (255 - c.getGreen()) * oran),
                (int) (c.getBlue() + (255 - c.getBlue()) * oran));
    }
}
