import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.*;

// Sign Up Frame
class SignUpFrame extends JFrame {
    private Color primaryColor = new Color(41, 128, 185);
    private Color accentColor = new Color(46, 204, 113);
    private Color secondaryColor = new Color(52, 73, 94);

    public SignUpFrame() {
        setTitle("Bank Management System - Sign Up");
        setSize(550, 750);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);

        // Header
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(accentColor);
        headerPanel.setPreferredSize(new Dimension(550, 100));
        JLabel titleLabel = new JLabel("Create New Account");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        titleLabel.setForeground(Color.WHITE);
        headerPanel.add(titleLabel);

        // Form Panel
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(30, 50, 30, 50));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField fullNameField = createTextField();
        JTextField usernameField = createTextField();
        JPasswordField passwordField = new JPasswordField();
        passwordField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        passwordField.setPreferredSize(new Dimension(200, 35));

        JPasswordField confirmPasswordField = new JPasswordField();
        confirmPasswordField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        confirmPasswordField.setPreferredSize(new Dimension(200, 35));

        JTextField emailField = createTextField();
        JTextField phoneField = createTextField();

        addFormField(formPanel, gbc, 0, "Full Name:", fullNameField);
        addFormField(formPanel, gbc, 1, "Username:", usernameField);
        addFormField(formPanel, gbc, 2, "Password:", passwordField);
        addFormField(formPanel, gbc, 3, "Confirm Password:", confirmPasswordField);
        addFormField(formPanel, gbc, 4, "Email:", emailField);
        addFormField(formPanel, gbc, 5, "Phone:", phoneField);

        // Buttons
        JButton signUpBtn = new JButton("Create Account");
        signUpBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        signUpBtn.setBackground(accentColor);
        signUpBtn.setForeground(Color.WHITE);
        signUpBtn.setFocusPainted(false);
        signUpBtn.setPreferredSize(new Dimension(180, 40));
        signUpBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton backBtn = new JButton("Back to Login");
        backBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        backBtn.setBackground(secondaryColor);
        backBtn.setForeground(Color.WHITE);
        backBtn.setFocusPainted(false);
        backBtn.setPreferredSize(new Dimension(180, 40));
        backBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        gbc.gridx = 0;
        gbc.gridy = 6;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 10, 10, 10);
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.add(signUpBtn);
        buttonPanel.add(backBtn);
        formPanel.add(buttonPanel, gbc);

        // Sign up action
        signUpBtn.addActionListener(e -> {
            String fullName = fullNameField.getText().trim();
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword());
            String confirmPassword = new String(confirmPasswordField.getPassword());
            String email = emailField.getText().trim();
            String phone = phoneField.getText().trim();

            // Validation
            if (fullName.isEmpty() || username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill all required fields (Name, Username, Password)!");
                return;
            }

            if (username.length() < 4) {
                JOptionPane.showMessageDialog(this, "Username must be at least 4 characters!");
                return;
            }

            if (password.length() < 6) {
                JOptionPane.showMessageDialog(this, "Password must be at least 6 characters!");
                return;
            }

            if (!password.equals(confirmPassword)) {
                JOptionPane.showMessageDialog(this, "Passwords do not match!");
                return;
            }

            // Email and phone are optional, but must be well formed when given
            if (!email.isEmpty() && !InputValidator.isValidEmail(email)) {
                JOptionPane.showMessageDialog(this, "Please enter a valid email address!");
                return;
            }

            if (!phone.isEmpty() && !InputValidator.isValidPhone(phone)) {
                JOptionPane.showMessageDialog(this, "Phone number must be 10 to 14 digits!");
                return;
            }

            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(
                         "INSERT INTO users (username, password, full_name, email, phone, user_type) VALUES (?, ?, ?, ?, ?, ?)")) {

                pstmt.setString(1, username);
                pstmt.setString(2, PasswordHasher.hash(password));
                pstmt.setString(3, fullName);
                pstmt.setString(4, email.isEmpty() ? null : email);
                pstmt.setString(5, phone.isEmpty() ? null : phone);
                pstmt.setString(6, "CUSTOMER");

                pstmt.executeUpdate();

                JOptionPane.showMessageDialog(this,
                        "Account created successfully!\nYou can now login with your credentials.",
                        "Success", JOptionPane.INFORMATION_MESSAGE);

                dispose();
                new LoginFrame().setVisible(true);

            } catch (SQLException ex) {
                if (ex.getMessage().contains("Duplicate entry")) {
                    JOptionPane.showMessageDialog(this, "Username already exists! Please choose another.");
                } else {
                    JOptionPane.showMessageDialog(this, "Error creating account: " + ex.getMessage());
                    ex.printStackTrace();
                }
            }
        });

        backBtn.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);

        add(mainPanel);
    }

    private JTextField createTextField() {
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setPreferredSize(new Dimension(200, 35));
        return field;
    }

    private void addFormField(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 1;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        panel.add(lbl, gbc);

        gbc.gridx = 1;
        panel.add(field, gbc);
    }
}
