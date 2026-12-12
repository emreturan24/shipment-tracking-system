package kargo.ui;

import kargo.istisna.KargoException;
import kargo.model.Bolge;
import kargo.model.Kargo;
import kargo.model.KargoDurumu;
import kargo.servis.AyristirmaMerkezi;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** Tüm kargoların aranabilir, filtrelenebilir tablosu. */
public class KargoListePaneli extends JPanel implements Yenilenebilir {
    private static final String[] SUTUNLAR = {"Takip No", "Tür", "Gönderici", "Alıcı", "Hedef", "Ağırlık", "Desi", "Durum", "Hat", "Ücret (₺)"};

    private final AyristirmaMerkezi merkez;
    private final Runnable degisiklikBildir;
    private final List<Kargo> gorunen = new ArrayList<>();

    private final JTextField arama = new JTextField();
    private final JComboBox<Object> durumFiltresi = new JComboBox<>();
    private final JComboBox<Object> bolgeFiltresi = new JComboBox<>();
    private final JLabel sayac = new JLabel();
    private final DefaultTableModel model = new DefaultTableModel(SUTUNLAR, 0) {
        @Override
        public boolean isCellEditable(int satir, int sutun) {
            return false; // tablo salt okunur
        }

        @Override
        public Class<?> getColumnClass(int sutun) {
            return sutun == 5 || sutun == 6 || sutun == 9 ? Double.class : String.class;
        }
    };
    private final JTable tablo = new JTable(model);

    private final RenkliButon detayButonu = new RenkliButon("Detay", Tema.ANA);
    private final RenkliButon ayristirButonu = new RenkliButon("Ayrıştır", Tema.STANDART);
    private final RenkliButon teslimButonu = new RenkliButon("Teslim Et", Tema.BASARI);
    private final RenkliButon iptalButonu = new RenkliButon("İptal Et (Del)", Tema.TEHLIKE);

    public KargoListePaneli(AyristirmaMerkezi merkez, Runnable degisiklikBildir) {
        this.merkez = merkez;
        this.degisiklikBildir = degisiklikBildir;
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.ARKA_PLAN);
        setBorder(Tema.bosluk(18));

        add(filtreCubugu(), BorderLayout.NORTH);
        add(tabloOlustur(), BorderLayout.CENTER);
        add(butonCubugu(), BorderLayout.SOUTH);
        yenile();
    }

    private JPanel filtreCubugu() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        arama.setPreferredSize(new Dimension(260, 32));
        arama.setFont(Tema.NORMAL);
        arama.setToolTipText("Takip no, gönderici veya alıcı adı yazın — Esc: temizle");
        durumFiltresi.addItem("Tüm durumlar");
        for (KargoDurumu d : KargoDurumu.values()) {
            durumFiltresi.addItem(d);
        }
        bolgeFiltresi.addItem("Tüm bölgeler");
        for (Bolge b : Bolge.values()) {
            bolgeFiltresi.addItem(b);
        }
        p.add(Tema.etiket("Ara"));
        p.add(arama);
        p.add(Tema.etiket("  Durum"));
        p.add(durumFiltresi);
        p.add(Tema.etiket("  Bölge"));
        p.add(bolgeFiltresi);
        sayac.setFont(Tema.KUCUK);
        sayac.setForeground(Tema.SOLUK);
        p.add(sayac);

        // Klavye: her tuş bırakıldığında tablo süzülür; Esc aramayı temizler
        arama.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    arama.setText("");
                }
                yenile();
            }
        });
        // Lambda ile ActionListener
        durumFiltresi.addActionListener(e -> yenile());
        bolgeFiltresi.addActionListener(e -> yenile());
        return p;
    }

    private JScrollPane tabloOlustur() {
        tablo.setRowHeight(30);
        tablo.setFont(Tema.NORMAL);
        tablo.getTableHeader().setFont(Tema.KALIN);
        tablo.getTableHeader().setBackground(Tema.KART);
        tablo.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablo.setShowVerticalLines(false);
        tablo.setGridColor(Tema.KENAR);
        tablo.setSelectionBackground(Tema.acik(Tema.ANA, 0.8));
        tablo.setSelectionForeground(Tema.METIN);
        tablo.setRowSorter(new TableRowSorter<>(model)); // başlığa tıklayınca sırala
        tablo.getColumnModel().getColumn(1).setCellRenderer(new RenkliHucre(true));
        tablo.getColumnModel().getColumn(7).setCellRenderer(new RenkliHucre(false));
        tablo.getColumnModel().getColumn(9).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object deger) {
                setHorizontalAlignment(SwingConstants.RIGHT);
                setText(deger == null ? "" : String.format("%,.2f", (Double) deger));
            }
        });
        int[] genislik = {80, 90, 150, 150, 90, 60, 50, 110, 140, 80};
        for (int i = 0; i < genislik.length; i++) {
            tablo.getColumnModel().getColumn(i).setPreferredWidth(genislik[i]);
        }

        // Fare: çift tıklama detay açar
        tablo.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && tablo.getSelectedRow() >= 0) {
                    detayGoster();
                }
            }
        });
        // Klavye: Delete iptal, Enter detay
        tablo.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    iptalEt();
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    e.consume();
                    detayGoster();
                }
            }
        });

        JScrollPane kaydir = new JScrollPane(tablo);
        kaydir.setBorder(BorderFactory.createLineBorder(Tema.KENAR));
        kaydir.getViewport().setBackground(Tema.KART);
        return kaydir;
    }

    private JPanel butonCubugu() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        p.setOpaque(false);
        JLabel ipucu = new JLabel("Çift tıkla / Enter: detay  ·  Delete: iptal  ·  Sütun başlığına tıkla: sırala     ");
        ipucu.setFont(Tema.KUCUK);
        ipucu.setForeground(Tema.SOLUK);
        p.add(ipucu);
        // DetectSourceDemo: tüm butonlar tek dinleyiciye bağlı
        IslemDinleyicisi dinleyici = new IslemDinleyicisi();
        for (RenkliButon b : new RenkliButon[]{detayButonu, ayristirButonu, teslimButonu, iptalButonu}) {
            b.addActionListener(dinleyici);
            p.add(b);
        }
        return p;
    }

    private class IslemDinleyicisi implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            Object kaynak = e.getSource();
            if (kaynak == detayButonu) {
                detayGoster();
            } else if (kaynak == ayristirButonu) {
                islemYap("ayristir");
            } else if (kaynak == teslimButonu) {
                islemYap("teslim");
            } else if (kaynak == iptalButonu) {
                iptalEt();
            }
        }
    }

    private Kargo seciliKargo() {
        int satir = tablo.getSelectedRow();
        if (satir < 0) {
            JOptionPane.showMessageDialog(this, "Lütfen tablodan bir kargo seçin.", "Seçim yok", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return gorunen.get(tablo.convertRowIndexToModel(satir));
    }

    private void islemYap(String islem) {
        Kargo k = seciliKargo();
        if (k == null) {
            return;
        }
        try {
            if (islem.equals("ayristir")) {
                merkez.ayristir(k);
            } else {
                merkez.teslimEt(k.getTakipNo());
            }
            degisiklikBildir.run();
        } catch (KargoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "İşlem yapılamadı", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void iptalEt() {
        Kargo k = seciliKargo();
        if (k == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, k.getTakipNo() + " iptal edilsin mi?", "İptal Onayı",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            merkez.iptalEt(k.getTakipNo());
            degisiklikBildir.run();
        } catch (KargoException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "İptal edilemedi", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void detayGoster() {
        Kargo k = seciliKargo();
        if (k == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Takip No  : ").append(k.getTakipNo()).append("   [").append(k.getTur()).append("]\n");
        sb.append("Gönderici : ").append(k.getGonderici()).append('\n');
        sb.append("Alıcı     : ").append(k.getAlici()).append('\n');
        sb.append(String.format("Ölçü      : %.2f kg, %.2f desi%n", k.getAgirlik(), k.getDesi()));
        if (k.getKargoTuru().ekAlanVar()) {
            sb.append("Ek bilgi  : ").append(k.getKargoTuru().getEkAlanEtiketi()).append(" = ").append(k.ekBilgi()).append('\n');
        }
        sb.append(String.format("Ücret     : %.2f ₺  (%%10 indirimli %.2f ₺)%n", k.ucretHesapla(), k.ucretHesapla(10)));
        sb.append("Durum     : ").append(k.getDurum().getAciklama())
                .append(k.getHatKodu() == null ? "" : "  ·  " + k.getHatKodu()).append("\n\nHareket Geçmişi\n");
        for (String h : k.getHareketGecmisi()) {
            sb.append("  ● ").append(h).append('\n');
        }
        JTextArea alan = new JTextArea(sb.toString());
        alan.setFont(Tema.MONO);
        alan.setEditable(false);
        alan.setBorder(Tema.bosluk(8));
        JScrollPane kaydir = new JScrollPane(alan);
        kaydir.setPreferredSize(new Dimension(560, 300));
        JOptionPane.showMessageDialog(this, kaydir, "Kargo Detayı — " + k.getTakipNo(), JOptionPane.PLAIN_MESSAGE);
    }

    @Override
    public void yenile() {
        String metin = arama.getText().trim();
        List<Kargo> liste = metin.isEmpty() ? merkez.listele() : merkez.listele(metin); // overloading
        if (!metin.isEmpty()) {
            try { // takip no ile tam eşleşme de bulunsun
                Kargo k = merkez.bul(metin);
                if (!liste.contains(k)) {
                    liste.add(0, k);
                }
            } catch (KargoException ignored) {
                // takip no değil, isim araması yeterli
            }
        }
        Object durum = durumFiltresi.getSelectedItem();
        Object bolge = bolgeFiltresi.getSelectedItem();
        gorunen.clear();
        model.setRowCount(0);
        for (Kargo k : liste) {
            if ((durum instanceof KargoDurumu && k.getDurum() != durum)
                    || (bolge instanceof Bolge && k.getHedefBolge() != bolge)) {
                continue;
            }
            gorunen.add(k);
            model.addRow(new Object[]{k.getTakipNo(), k.getTur(), k.getGonderici().getAdSoyad(), k.getAlici().getAdSoyad(),
                    k.getAlici().getSehir(), k.getAgirlik(), k.getDesi(), k.getDurum().getAciklama(),
                    k.getHatKodu() == null ? "—" : k.getHatKodu(), Math.round(k.ucretHesapla() * 100) / 100.0});
        }
        sayac.setText("   " + gorunen.size() + " / " + merkez.listele().size() + " kargo");
    }

    /** Tür ve durum sütunlarını renkli rozet gibi gösterir. */
    private class RenkliHucre extends DefaultTableCellRenderer {
        private final boolean turSutunu;

        RenkliHucre(boolean turSutunu) {
            this.turSutunu = turSutunu;
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object deger, boolean secili, boolean odak, int satir, int sutun) {
            super.getTableCellRendererComponent(t, deger, secili, odak, satir, sutun);
            Kargo k = gorunen.get(t.convertRowIndexToModel(satir));
            Color renk = turSutunu ? Tema.turRengi(k) : Tema.durumRengi(k.getDurum());
            setForeground(renk.darker());
            setBackground(secili ? t.getSelectionBackground() : Tema.acik(renk, 0.85));
            setFont(Tema.KALIN);
            return this;
        }
    }
}
