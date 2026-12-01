package kargo.ui;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Düz tasarımlı buton. Fare üzerine gelince (mouseEntered) açılır,
 * basılınca (mousePressed) koyulaşır: MouseListener örneği.
 */
public class RenkliButon extends JButton {
    private final Color renk;
    private boolean fareUstunde;
    private boolean basili;

    public RenkliButon(String metin, Color renk) {
        super(metin);
        this.renk = renk;
        setFont(Tema.KALIN);
        setForeground(Color.WHITE);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(Math.max(110, getPreferredSize().width + 24), 36));

        // Anonim dahili sınıf: MouseAdapter yalnızca gereken metotları override eder
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                fareUstunde = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                fareUstunde = false;
                basili = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                basili = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                basili = false;
                repaint();
            }
        });
    }

    /** Overloading: varsayılan ana renk. */
    public RenkliButon(String metin) {
        this(metin, Tema.ANA);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color c = !isEnabled() ? new Color(0xCBD5E1)
                : basili ? renk.darker()
                : fareUstunde ? Tema.acik(renk, 0.15) : renk;
        g2.setColor(c);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        g2.dispose();
        super.paintComponent(g);
    }
}
