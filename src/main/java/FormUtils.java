import javax.swing.*;
import java.awt.*;

// Form-building helpers shared by the sign up screen and the main window
final class FormUtils {
    private static final Font FIELD_FONT = new Font("Segoe UI", Font.PLAIN, 14);

    private FormUtils() {
    }

    static JTextField createTextField() {
        JTextField field = new JTextField();
        field.setFont(FIELD_FONT);
        field.setPreferredSize(new Dimension(200, 35));
        return field;
    }

    /** Adds a label and its input field as one row of a GridBagLayout form. */
    static void addFormField(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        JLabel lbl = new JLabel(label);
        lbl.setFont(FIELD_FONT);
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        panel.add(field, gbc);
    }
}
