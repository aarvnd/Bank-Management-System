import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;

// Colors and button styling shared by every screen
final class Theme {
    static final Color PRIMARY = new Color(41, 128, 185);
    static final Color ACCENT = new Color(46, 204, 113);
    static final Color SECONDARY = new Color(52, 73, 94);
    static final Color DANGER = new Color(231, 76, 60);
    static final Color PURPLE = new Color(155, 89, 182);
    static final Color ORANGE = new Color(230, 126, 34);

    private Theme() {
    }

    /** A flat, colored button with bold white text and a hand cursor. */
    static JButton createButton(String text, Color color, int fontSize, int width, int height) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, fontSize));
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(width, height));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }
}
