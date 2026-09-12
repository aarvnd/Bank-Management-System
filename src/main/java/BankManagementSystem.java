import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// Database Manager Class
class DatabaseManager {
    private static final String DB_NAME = "bank_db";

    // Connection settings come from environment variables so that no
    // credentials are stored in the source code.
    private static final String HOST = env("BANK_DB_HOST", "localhost");
    private static final String PORT = env("BANK_DB_PORT", "3306");
    private static final String USER = env("BANK_DB_USER", "root");
    private static final String PASSWORD = env("BANK_DB_PASSWORD", "");

    private static final String URL = "jdbc:mysql://" + HOST + ":" + PORT + "/";
    private static final String URL_WITH_DB = URL + DB_NAME;

    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return (value == null || value.trim().isEmpty()) ? defaultValue : value.trim();
    }

    private static boolean isDatabaseInitialized = false;

    public static Connection getConnection() throws SQLException {
        if (!isDatabaseInitialized) {
            initializeDatabase();
        }
        return DriverManager.getConnection(URL_WITH_DB, USER, PASSWORD);
    }

    public static synchronized void initializeDatabase() {
        if (isDatabaseInitialized) {
            return;
        }

        Connection conn = null;
        Statement stmt = null;

        try {
            // Load MySQL JDBC Driver
            Class.forName("com.mysql.cj.jdbc.Driver");

            // Connect without database to create it
            conn = DriverManager.getConnection(URL, USER, PASSWORD);
            stmt = conn.createStatement();

            // Create database if not exists
            System.out.println("Creating database if not exists...");
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
            System.out.println("Database created/verified successfully!");

            // Close and reconnect to the new database
            stmt.close();
            conn.close();

            conn = DriverManager.getConnection(URL_WITH_DB, USER, PASSWORD);
            stmt = conn.createStatement();

            // Create users table for login
            System.out.println("Creating users table...");
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS users (" +
                    "user_id INT AUTO_INCREMENT PRIMARY KEY," +
                    "username VARCHAR(50) UNIQUE NOT NULL," +
                    "password VARCHAR(255) NOT NULL," +
                    "full_name VARCHAR(100) NOT NULL," +
                    "email VARCHAR(100)," +
                    "phone VARCHAR(15)," +
                    "user_type VARCHAR(20) DEFAULT 'CUSTOMER'," +
                    "created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            System.out.println("Users table created successfully!");

            // Create accounts table
            System.out.println("Creating accounts table...");
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS accounts (" +
                    "account_number VARCHAR(20) PRIMARY KEY," +
                    "user_id INT," +
                    "name VARCHAR(100) NOT NULL," +
                    "email VARCHAR(100)," +
                    "phone VARCHAR(15)," +
                    "balance DECIMAL(15,2) DEFAULT 0," +
                    "account_type VARCHAR(20)," +
                    "created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE)");
            System.out.println("Accounts table created successfully!");

            // Create transactions table
            System.out.println("Creating transactions table...");
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS transactions (" +
                    "transaction_id INT AUTO_INCREMENT PRIMARY KEY," +
                    "account_number VARCHAR(20)," +
                    "transaction_type VARCHAR(20)," +
                    "amount DECIMAL(15,2)," +
                    "balance_after DECIMAL(15,2)," +
                    "transaction_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "FOREIGN KEY (account_number) REFERENCES accounts(account_number) ON DELETE CASCADE)");
            System.out.println("Transactions table created successfully!");

            // Create default admin user (username: admin, password: admin123)
            System.out.println("Creating default admin user...");
            try {
                PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO users (username, password, full_name, user_type) VALUES (?, ?, ?, ?)");
                ps.setString(1, "admin");
                ps.setString(2, PasswordHasher.hash("admin123"));
                ps.setString(3, "System Administrator");
                ps.setString(4, "ADMIN");
                ps.executeUpdate();
                ps.close();
                System.out.println("Default admin user created!");
            } catch (SQLException e) {
                // Admin already exists - this is fine
                System.out.println("Admin user already exists.");
            }

            isDatabaseInitialized = true;
            System.out.println("===========================================");
            System.out.println("Database initialization completed successfully!");
            System.out.println("===========================================");

        } catch (ClassNotFoundException e) {
            System.err.println("ERROR: MySQL JDBC Driver not found!");
            System.err.println("Please add mysql-connector-java.jar to your classpath");
            JOptionPane.showMessageDialog(null,
                    "MySQL JDBC Driver not found!\n\n" +
                            "Please download mysql-connector-java.jar and add it to your project.\n" +
                            "Download from: https://dev.mysql.com/downloads/connector/j/",
                    "Driver Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        } catch (SQLException e) {
            System.err.println("ERROR: Database initialization failed!");
            System.err.println("Error Message: " + e.getMessage());
            System.err.println("\nPossible solutions:");
            System.err.println("1. Make sure MySQL server is running");
            System.err.println("2. Check the BANK_DB_USER and BANK_DB_PASSWORD environment variables");
            System.err.println("3. Verify MySQL is running on " + HOST + ":" + PORT);

            JOptionPane.showMessageDialog(null,
                    "Database Connection Failed!\n\n" +
                            "Error: " + e.getMessage() + "\n\n" +
                            "Please ensure:\n" +
                            "1. MySQL server is running\n" +
                            "2. BANK_DB_USER and BANK_DB_PASSWORD are set correctly\n" +
                            "3. MySQL is accessible on " + HOST + ":" + PORT,
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        } finally {
            try {
                if (stmt != null) stmt.close();
                if (conn != null) conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public static boolean testConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
            conn.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}

// Password hashing
class PasswordHasher {
    private static final String PREFIX = "pbkdf2";
    private static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Hashes a password with PBKDF2 and a random salt.
     * Stored format: pbkdf2$iterations$salt$hash (salt and hash in Base64).
     */
    static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] key = pbkdf2(password, salt, ITERATIONS);
        return PREFIX + "$" + ITERATIONS + "$"
                + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(key);
    }

    /** Checks a password against a stored hash, in the new or the old format. */
    static boolean verify(String password, String stored) {
        if (stored == null) {
            return false;
        }
        if (needsUpgrade(stored)) {
            return MessageDigest.isEqual(
                    legacySha256(password).getBytes(StandardCharsets.UTF_8),
                    stored.getBytes(StandardCharsets.UTF_8));
        }

        String[] parts = stored.split("\\$");
        if (parts.length != 4) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            return MessageDigest.isEqual(expected, pbkdf2(password, salt, iterations));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** True for hashes created before PBKDF2 was introduced (unsalted SHA-256). */
    static boolean needsUpgrade(String stored) {
        return !stored.startsWith(PREFIX + "$");
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 is not available", e);
        } finally {
            spec.clearPassword();
        }
    }

    /** The old unsalted hash, kept only so that existing users can still log in. */
    static String legacySha256(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}

// Input validation helpers
class InputValidator {
    /** Largest amount that fits the DECIMAL(15,2) balance column. */
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999999.99");

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /** 10 to 14 digits with an optional leading +, which fits the VARCHAR(15) phone column. */
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{10,14}$");

    static boolean isValidEmail(String email) {
        return email != null && email.length() <= 100 && EMAIL.matcher(email).matches();
    }

    static boolean isValidPhone(String phone) {
        return phone != null && PHONE.matcher(phone).matches();
    }

    /**
     * Parses a money amount typed by the user. Money is handled as
     * BigDecimal everywhere, because double cannot represent values such as
     * 0.10 exactly.
     * Rejects text that is not a plain number (including NaN and Infinity),
     * negative values, more than 2 decimal places and values too large for
     * the database column.
     *
     * @throws IllegalArgumentException with a message that can be shown to the user
     */
    static BigDecimal parseAmount(String text, boolean allowZero) {
        BigDecimal value;
        try {
            value = new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid amount!");
        }

        if (value.signum() < 0) {
            throw new IllegalArgumentException("Amount cannot be negative!");
        }
        if (value.signum() == 0 && !allowZero) {
            throw new IllegalArgumentException("Amount must be greater than zero!");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Amount can have at most 2 decimal places!");
        }
        if (value.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Amount is too large!");
        }
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }
}

// User Model Class
class User {
    private int userId;
    private String username;
    private String fullName;
    private String userType;

    public User(int userId, String username, String fullName, String userType) {
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.userType = userType;
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getUserType() { return userType; }
    public boolean isAdmin() { return "ADMIN".equals(userType); }
}

// Splash Screen for Loading
class SplashScreen extends JWindow {
    private JProgressBar progressBar;
    private JLabel statusLabel;

    public SplashScreen() {
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(new Color(41, 128, 185));
        content.setBorder(BorderFactory.createLineBorder(new Color(52, 73, 94), 3));

        // Title
        JLabel titleLabel = new JLabel("🏦 Bank Management System");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        titleLabel.setBorder(new EmptyBorder(30, 20, 20, 20));

        // Status
        statusLabel = new JLabel("Initializing...");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);

        // Progress bar
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setPreferredSize(new Dimension(400, 25));

        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.setBackground(new Color(41, 128, 185));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.insets = new Insets(10, 20, 10, 20);
        centerPanel.add(statusLabel, gbc);
        gbc.gridy = 1;
        centerPanel.add(progressBar, gbc);

        content.add(titleLabel, BorderLayout.NORTH);
        content.add(centerPanel, BorderLayout.CENTER);

        setContentPane(content);
        setSize(500, 250);
        setLocationRelativeTo(null);
    }

    public void updateStatus(String status) {
        statusLabel.setText(status);
    }

    public void close() {
        setVisible(false);
        dispose();
    }
}

// Login Frame
class LoginFrame extends JFrame {
    private Color primaryColor = new Color(41, 128, 185);
    private Color accentColor = new Color(46, 204, 113);
    private Color secondaryColor = new Color(52, 73, 94);

    public LoginFrame() {
        setTitle("Bank Management System - Login");
        setSize(500, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(Color.WHITE);

        // Header
        JPanel headerPanel = new JPanel();
        headerPanel.setBackground(primaryColor);
        headerPanel.setPreferredSize(new Dimension(500, 120));
        JLabel titleLabel = new JLabel("🏦 Bank System");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 36));
        titleLabel.setForeground(Color.WHITE);
        headerPanel.add(titleLabel);

        // Login Form
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(40, 50, 40, 50));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel loginTitle = new JLabel("Login to Your Account");
        loginTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        loginTitle.setForeground(secondaryColor);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        formPanel.add(loginTitle, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        JLabel userLabel = new JLabel("Username:");
        userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        formPanel.add(userLabel, gbc);

        gbc.gridx = 1;
        JTextField usernameField = new JTextField(20);
        usernameField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        usernameField.setPreferredSize(new Dimension(200, 35));
        formPanel.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        JLabel passLabel = new JLabel("Password:");
        passLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        formPanel.add(passLabel, gbc);

        gbc.gridx = 1;
        JPasswordField passwordField = new JPasswordField(20);
        passwordField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        passwordField.setPreferredSize(new Dimension(200, 35));
        formPanel.add(passwordField, gbc);

        // Buttons
        JButton loginBtn = new JButton("Login");
        loginBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        loginBtn.setBackground(primaryColor);
        loginBtn.setForeground(Color.WHITE);
        loginBtn.setFocusPainted(false);
        loginBtn.setPreferredSize(new Dimension(150, 40));
        loginBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton signupBtn = new JButton("Sign Up");
        signupBtn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        signupBtn.setBackground(accentColor);
        signupBtn.setForeground(Color.WHITE);
        signupBtn.setFocusPainted(false);
        signupBtn.setPreferredSize(new Dimension(150, 40));
        signupBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(25, 10, 10, 10);
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.add(loginBtn);
        buttonPanel.add(signupBtn);
        formPanel.add(buttonPanel, gbc);

        // Info label
        JLabel infoLabel = new JLabel("<html><center>New user? Click Sign Up to create account<br>Default Admin: admin / admin123</center></html>");
        infoLabel.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        infoLabel.setForeground(Color.GRAY);
        infoLabel.setHorizontalAlignment(SwingConstants.CENTER);
        gbc.gridy = 4;
        gbc.insets = new Insets(20, 10, 10, 10);
        formPanel.add(infoLabel, gbc);

        // Login action
        loginBtn.addActionListener(e -> {
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword());

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter username and password!");
                return;
            }

            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(
                         "SELECT * FROM users WHERE username = ?")) {

                pstmt.setString(1, username);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next() && PasswordHasher.verify(password, rs.getString("password"))) {
                        User user = new User(
                                rs.getInt("user_id"),
                                rs.getString("username"),
                                rs.getString("full_name"),
                                rs.getString("user_type")
                        );

                        // Replace an old unsalted hash now that the password is known
                        if (PasswordHasher.needsUpgrade(rs.getString("password"))) {
                            try (PreparedStatement update = conn.prepareStatement(
                                    "UPDATE users SET password = ? WHERE user_id = ?")) {
                                update.setString(1, PasswordHasher.hash(password));
                                update.setInt(2, user.getUserId());
                                update.executeUpdate();
                            }
                        }

                        JOptionPane.showMessageDialog(this,
                                "Welcome, " + user.getFullName() + "!",
                                "Login Successful", JOptionPane.INFORMATION_MESSAGE);

                        dispose();
                        new BankManagementSystem(user).setVisible(true);
                    } else {
                        JOptionPane.showMessageDialog(this,
                                "Invalid username or password!",
                                "Login Failed", JOptionPane.ERROR_MESSAGE);
                    }
                }

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
                ex.printStackTrace();
            }
        });

        // Sign up action
        signupBtn.addActionListener(e -> {
            dispose();
            new SignUpFrame().setVisible(true);
        });

        // Enter key to login
        passwordField.addActionListener(e -> loginBtn.doClick());

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);

        add(mainPanel);
    }
}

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

// Main Application Frame
public class BankManagementSystem extends JFrame {
    private JPanel mainPanel;
    private CardLayout cardLayout;
    private Color primaryColor = new Color(41, 128, 185);
    private Color secondaryColor = new Color(52, 73, 94);
    private Color accentColor = new Color(46, 204, 113);
    private Color dangerColor = new Color(231, 76, 60);
    private User currentUser;

    public BankManagementSystem(User user) {
        this.currentUser = user;

        setTitle("Bank Management System - " + user.getFullName());
        setSize(1200, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        // Add panels
        mainPanel.add(createDashboardPanel(), "DASHBOARD");
        mainPanel.add(createCreateAccountPanel(), "CREATE");
        mainPanel.add(createDepositPanel(), "DEPOSIT");
        mainPanel.add(createWithdrawPanel(), "WITHDRAW");
        mainPanel.add(createTransferPanel(), "TRANSFER");
        mainPanel.add(createViewAccountPanel(), "VIEW");
        mainPanel.add(createTransactionHistoryPanel(), "HISTORY");

        add(mainPanel);
        cardLayout.show(mainPanel, "DASHBOARD");
    }

    private JPanel createDashboardPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);

        // Header
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(primaryColor);
        headerPanel.setPreferredSize(new Dimension(1200, 80));

        JLabel titleLabel = new JLabel("🏦 Bank Management System");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setBorder(new EmptyBorder(0, 20, 0, 0));

        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        userPanel.setBackground(primaryColor);
        JLabel userLabel = new JLabel("Welcome, " + currentUser.getFullName() + " ");
        userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        userLabel.setForeground(Color.WHITE);

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        logoutBtn.setBackground(dangerColor);
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        logoutBtn.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });

        userPanel.add(userLabel);
        userPanel.add(logoutBtn);

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(userPanel, BorderLayout.EAST);

        // Center panel with buttons
        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 15, 15, 15);

        String[] buttons = {"Create Account", "Deposit Money", "Withdraw Money",
                "Transfer Money", "View Account", "Transaction History"};
        String[] icons = {"➕", "💰", "💸", "🔄", "👁", "📊"};
        String[] cards = {"CREATE", "DEPOSIT", "WITHDRAW", "TRANSFER", "VIEW", "HISTORY"};
        Color[] colors = {accentColor, primaryColor, dangerColor,
                new Color(155, 89, 182), new Color(230, 126, 34), secondaryColor};

        int row = 0, col = 0;
        for (int i = 0; i < buttons.length; i++) {
            JButton btn = createDashboardButton(buttons[i], icons[i], colors[i]);
            final String card = cards[i];
            btn.addActionListener(e -> cardLayout.show(mainPanel, card));

            gbc.gridx = col;
            gbc.gridy = row;
            centerPanel.add(btn, gbc);

            col++;
            if (col > 2) {
                col = 0;
                row++;
            }
        }

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(centerPanel, BorderLayout.CENTER);

        return panel;
    }

    private JButton createDashboardButton(String text, String icon, Color color) {
        JButton btn = new JButton("<html><center>" + icon + "<br>" + text + "</center></html>");
        btn.setPreferredSize(new Dimension(250, 120));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 16));
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(color.darker());
            }
            public void mouseExited(MouseEvent e) {
                btn.setBackground(color);
            }
        });

        return btn;
    }

    private JPanel createCreateAccountPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);

        JPanel headerPanel = createHeaderPanel("Create New Bank Account", "➕");

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(30, 50, 30, 50));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField nameField = createTextField();
        JTextField emailField = createTextField();
        JTextField phoneField = createTextField();
        JTextField initialDepositField = createTextField();
        JComboBox<String> accountTypeBox = new JComboBox<>(new String[]{"Savings", "Current", "Fixed Deposit"});
        accountTypeBox.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        // Pre-fill with user data if customer
        if (!currentUser.isAdmin()) {
            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("SELECT * FROM users WHERE user_id = ?")) {
                pstmt.setInt(1, currentUser.getUserId());
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        nameField.setText(rs.getString("full_name"));
                        emailField.setText(rs.getString("email") != null ? rs.getString("email") : "");
                        phoneField.setText(rs.getString("phone") != null ? rs.getString("phone") : "");
                    }
                }

            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        addFormField(formPanel, gbc, 0, "Full Name:", nameField);
        addFormField(formPanel, gbc, 1, "Email:", emailField);
        addFormField(formPanel, gbc, 2, "Phone:", phoneField);
        addFormField(formPanel, gbc, 3, "Initial Deposit:", initialDepositField);
        addFormField(formPanel, gbc, 4, "Account Type:", accountTypeBox);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        buttonPanel.setBackground(Color.WHITE);

        JButton createBtn = createStyledButton("Create Account", accentColor);
        JButton backBtn = createStyledButton("Back to Dashboard", secondaryColor);

        createBtn.addActionListener(e -> {
            try {
                String name = nameField.getText().trim();
                String email = emailField.getText().trim();
                String phone = phoneField.getText().trim();
                BigDecimal deposit = InputValidator.parseAmount(initialDepositField.getText(), true);
                String accountType = (String) accountTypeBox.getSelectedItem();

                if (name.isEmpty() || phone.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Name and Phone are required!");
                    return;
                }

                if (!InputValidator.isValidPhone(phone)) {
                    JOptionPane.showMessageDialog(this, "Phone number must be 10 to 14 digits!");
                    return;
                }

                if (!email.isEmpty() && !InputValidator.isValidEmail(email)) {
                    JOptionPane.showMessageDialog(this, "Please enter a valid email address!");
                    return;
                }

                try (Connection conn = DatabaseManager.getConnection()) {
                    conn.setAutoCommit(false);

                    String accountNumber = insertAccount(conn, name, email, phone, deposit, accountType);

                    JOptionPane.showMessageDialog(this,
                            "Bank account created successfully!\nAccount Number: " + accountNumber +
                                    "\n\nPlease save this account number for future transactions.",
                            "Success", JOptionPane.INFORMATION_MESSAGE);

                    if (!currentUser.isAdmin()) {
                        nameField.setText(currentUser.getFullName());
                    } else {
                        nameField.setText("");
                    }
                    emailField.setText("");
                    phoneField.setText("");
                    initialDepositField.setText("");

                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
                }

            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Initial deposit: " + ex.getMessage());
            }
        });

        backBtn.addActionListener(e -> cardLayout.show(mainPanel, "DASHBOARD"));

        buttonPanel.add(createBtn);
        buttonPanel.add(backBtn);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 10, 10, 10);
        formPanel.add(buttonPanel, gbc);

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(formPanel, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createDepositPanel() {
        return createTransactionPanel("Deposit Money", "💰", "DEPOSIT", accentColor);
    }

    private JPanel createWithdrawPanel() {
        return createTransactionPanel("Withdraw Money", "💸", "WITHDRAW", dangerColor);
    }

    private JPanel createTransactionPanel(String title, String icon, String type, Color buttonColor) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);

        JPanel headerPanel = createHeaderPanel(title, icon);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(50, 100, 50, 100));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 15, 15, 15);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField accountField = createTextField();
        JTextField amountField = createTextField();
        JLabel balanceLabel = new JLabel("Current Balance: ₹0.00");
        balanceLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        balanceLabel.setForeground(primaryColor);

        addFormField(formPanel, gbc, 0, "Account Number:", accountField);
        addFormField(formPanel, gbc, 1, "Amount:", amountField);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        formPanel.add(balanceLabel, gbc);

        JButton checkBtn = createStyledButton("Check Balance", primaryColor);
        JButton transactBtn = createStyledButton(type.equals("DEPOSIT") ? "Deposit" : "Withdraw", buttonColor);
        JButton backBtn = createStyledButton("Back", secondaryColor);

        checkBtn.addActionListener(e -> {
            String accountNumber = accountField.getText().trim();
            if (accountNumber.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter account number!");
                return;
            }

            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("SELECT balance, name FROM accounts WHERE account_number = ?")) {

                if (!canAccess(conn, accountNumber)) {
                    JOptionPane.showMessageDialog(this, "You can only access your own accounts!");
                    balanceLabel.setText("Current Balance: ₹0.00");
                    return;
                }

                pstmt.setString(1, accountNumber);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        BigDecimal balance = rs.getBigDecimal("balance");
                        String name = rs.getString("name");
                        balanceLabel.setText("Current Balance: ₹" + String.format("%.2f", balance) + " (" + name + ")");
                    } else {
                        JOptionPane.showMessageDialog(this, "Account not found!");
                        balanceLabel.setText("Current Balance: ₹0.00");
                    }
                }

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            }
        });

        transactBtn.addActionListener(e -> {
            try {
                String accountNumber = accountField.getText().trim();
                if (accountNumber.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter account number!");
                    return;
                }

                BigDecimal amount = InputValidator.parseAmount(amountField.getText(), false);

                try (Connection conn = DatabaseManager.getConnection()) {
                    conn.setAutoCommit(false);

                    try {
                        // Anyone may deposit into an account, but only the owner
                        // (or an administrator) may withdraw or see the balance.
                        boolean ownAccount = canAccess(conn, accountNumber);
                        if (!ownAccount && !type.equals("DEPOSIT")) {
                            conn.rollback();
                            JOptionPane.showMessageDialog(this, "You can only access your own accounts!");
                            return;
                        }

                        BigDecimal currentBalance;
                        try (PreparedStatement selectStmt = conn.prepareStatement(
                                "SELECT balance FROM accounts WHERE account_number = ? FOR UPDATE")) {
                            selectStmt.setString(1, accountNumber);
                            try (ResultSet rs = selectStmt.executeQuery()) {
                                if (!rs.next()) {
                                    conn.rollback();
                                    JOptionPane.showMessageDialog(this, "Account not found!");
                                    return;
                                }
                                currentBalance = rs.getBigDecimal("balance");
                            }
                        }

                        BigDecimal newBalance;
                        if (type.equals("DEPOSIT")) {
                            newBalance = currentBalance.add(amount);
                        } else {
                            if (currentBalance.compareTo(amount) < 0) {
                                conn.rollback();
                                JOptionPane.showMessageDialog(this, "Insufficient balance!");
                                return;
                            }
                            newBalance = currentBalance.subtract(amount);
                        }

                        try (PreparedStatement updateStmt = conn.prepareStatement(
                                "UPDATE accounts SET balance = ? WHERE account_number = ?")) {
                            updateStmt.setBigDecimal(1, newBalance);
                            updateStmt.setString(2, accountNumber);
                            updateStmt.executeUpdate();
                        }

                        recordTransaction(conn, accountNumber, type, amount, newBalance);

                        conn.commit();

                        if (ownAccount) {
                            JOptionPane.showMessageDialog(this,
                                    type + " successful!\nNew Balance: ₹" + String.format("%.2f", newBalance),
                                    "Success", JOptionPane.INFORMATION_MESSAGE);
                            balanceLabel.setText("Current Balance: ₹" + String.format("%.2f", newBalance));
                        } else {
                            JOptionPane.showMessageDialog(this,
                                    type + " successful!\nAmount: ₹" + String.format("%.2f", amount),
                                    "Success", JOptionPane.INFORMATION_MESSAGE);
                        }
                        amountField.setText("");

                    } catch (SQLException ex) {
                        // Undo the partial update before reporting the failure
                        conn.rollback();
                        throw ex;
                    }

                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Transaction failed: " + ex.getMessage());
                }

            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });

        backBtn.addActionListener(e -> cardLayout.show(mainPanel, "DASHBOARD"));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.add(checkBtn);
        buttonPanel.add(transactBtn);
        buttonPanel.add(backBtn);

        gbc.gridy = 3;
        gbc.insets = new Insets(25, 15, 15, 15);
        formPanel.add(buttonPanel, gbc);

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(formPanel, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createTransferPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);

        JPanel headerPanel = createHeaderPanel("Transfer Money", "🔄");

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(40, 80, 40, 80));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 12, 12, 12);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField fromAccountField = createTextField();
        JTextField toAccountField = createTextField();
        JTextField amountField = createTextField();

        addFormField(formPanel, gbc, 0, "From Account:", fromAccountField);
        addFormField(formPanel, gbc, 1, "To Account:", toAccountField);
        addFormField(formPanel, gbc, 2, "Amount:", amountField);

        JButton transferBtn = createStyledButton("Transfer", new Color(155, 89, 182));
        JButton backBtn = createStyledButton("Back", secondaryColor);

        transferBtn.addActionListener(e -> {
            try {
                String fromAccount = fromAccountField.getText().trim();
                String toAccount = toAccountField.getText().trim();
                if (fromAccount.isEmpty() || toAccount.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please enter both account numbers!");
                    return;
                }

                BigDecimal amount = InputValidator.parseAmount(amountField.getText(), false);

                if (fromAccount.equals(toAccount)) {
                    JOptionPane.showMessageDialog(this, "Cannot transfer to the same account!");
                    return;
                }

                try (Connection conn = DatabaseManager.getConnection()) {
                    conn.setAutoCommit(false);

                    try {
                        if (!canAccess(conn, fromAccount)) {
                            conn.rollback();
                            JOptionPane.showMessageDialog(this, "You can only transfer money out of your own accounts!");
                            return;
                        }

                        BigDecimal fromBalance = lockBalance(conn, fromAccount);
                        if (fromBalance == null) {
                            conn.rollback();
                            JOptionPane.showMessageDialog(this, "From account not found!");
                            return;
                        }

                        if (fromBalance.compareTo(amount) < 0) {
                            conn.rollback();
                            JOptionPane.showMessageDialog(this, "Insufficient balance!");
                            return;
                        }

                        BigDecimal toBalance = lockBalance(conn, toAccount);
                        if (toBalance == null) {
                            conn.rollback();
                            JOptionPane.showMessageDialog(this, "To account not found!");
                            return;
                        }

                        try (PreparedStatement update = conn.prepareStatement(
                                "UPDATE accounts SET balance = ? WHERE account_number = ?")) {
                            update.setBigDecimal(1, fromBalance.subtract(amount));
                            update.setString(2, fromAccount);
                            update.executeUpdate();

                            update.setBigDecimal(1, toBalance.add(amount));
                            update.setString(2, toAccount);
                            update.executeUpdate();
                        }

                        recordTransaction(conn, fromAccount, "TRANSFER_OUT", amount, fromBalance.subtract(amount));
                        recordTransaction(conn, toAccount, "TRANSFER_IN", amount, toBalance.add(amount));

                        conn.commit();

                        JOptionPane.showMessageDialog(this,
                                "Transfer successful!\nAmount: ₹" + String.format("%.2f", amount),
                                "Success", JOptionPane.INFORMATION_MESSAGE);

                        fromAccountField.setText("");
                        toAccountField.setText("");
                        amountField.setText("");

                    } catch (SQLException ex) {
                        // Undo the partial transfer before reporting the failure
                        conn.rollback();
                        throw ex;
                    }

                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Transfer failed: " + ex.getMessage());
                }

            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });

        backBtn.addActionListener(e -> cardLayout.show(mainPanel, "DASHBOARD"));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.add(transferBtn);
        buttonPanel.add(backBtn);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(20, 12, 12, 12);
        formPanel.add(buttonPanel, gbc);

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(formPanel, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createViewAccountPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);

        JPanel headerPanel = createHeaderPanel("View Account Details", "👁");

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 20));
        searchPanel.setBackground(Color.WHITE);

        JTextField searchField = createTextField();
        searchField.setPreferredSize(new Dimension(300, 35));
        JButton searchBtn = createStyledButton("Search", primaryColor);
        JButton backBtn = createStyledButton("Back", secondaryColor);

        searchPanel.add(new JLabel("Account Number:"));
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);
        searchPanel.add(backBtn);

        JTextArea detailsArea = new JTextArea();
        detailsArea.setEditable(false);
        detailsArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        detailsArea.setMargin(new Insets(20, 20, 20, 20));
        JScrollPane scrollPane = new JScrollPane(detailsArea);

        searchBtn.addActionListener(e -> {
            String accountNumber = searchField.getText().trim();
            if (accountNumber.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter account number!");
                return;
            }

            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("SELECT * FROM accounts WHERE account_number = ?")) {

                if (!canAccess(conn, accountNumber)) {
                    detailsArea.setText("You can only access your own accounts!");
                    return;
                }

                pstmt.setString(1, accountNumber);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        StringBuilder details = new StringBuilder();
                        details.append("═══════════════════════════════════════════════\n");
                        details.append("            ACCOUNT DETAILS\n");
                        details.append("═══════════════════════════════════════════════\n\n");
                        details.append(String.format("Account Number  : %s\n", rs.getString("account_number")));
                        details.append(String.format("Account Holder  : %s\n", rs.getString("name")));
                        details.append(String.format("Email           : %s\n", rs.getString("email")));
                        details.append(String.format("Phone           : %s\n", rs.getString("phone")));
                        details.append(String.format("Account Type    : %s\n", rs.getString("account_type")));
                        details.append(String.format("Current Balance : ₹%.2f\n", rs.getBigDecimal("balance")));
                        details.append(String.format("Created Date    : %s\n", rs.getTimestamp("created_date")));
                        details.append("\n═══════════════════════════════════════════════");

                        detailsArea.setText(details.toString());
                    } else {
                        detailsArea.setText("Account not found!");
                    }
                }

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            }
        });

        backBtn.addActionListener(e -> cardLayout.show(mainPanel, "DASHBOARD"));

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(searchPanel, BorderLayout.CENTER);
        panel.add(scrollPane, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createTransactionHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);

        JPanel headerPanel = createHeaderPanel("Transaction History", "📊");

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 20));
        searchPanel.setBackground(Color.WHITE);

        JTextField searchField = createTextField();
        searchField.setPreferredSize(new Dimension(300, 35));
        JButton searchBtn = createStyledButton("View History", primaryColor);
        JButton backBtn = createStyledButton("Back", secondaryColor);

        searchPanel.add(new JLabel("Account Number:"));
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);
        searchPanel.add(backBtn);

        JTextArea historyArea = new JTextArea();
        historyArea.setEditable(false);
        historyArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        historyArea.setMargin(new Insets(15, 15, 15, 15));
        JScrollPane scrollPane = new JScrollPane(historyArea);

        searchBtn.addActionListener(e -> {
            String accountNumber = searchField.getText().trim();
            if (accountNumber.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter account number!");
                return;
            }

            try (Connection conn = DatabaseManager.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(
                         "SELECT * FROM transactions WHERE account_number = ? ORDER BY transaction_date DESC LIMIT 50")) {

                if (!canAccess(conn, accountNumber)) {
                    historyArea.setText("You can only access your own accounts!");
                    return;
                }

                pstmt.setString(1, accountNumber);

                StringBuilder history = new StringBuilder();
                history.append("═══════════════════════════════════════════════════════════════════════════\n");
                history.append("                        TRANSACTION HISTORY\n");
                history.append("═══════════════════════════════════════════════════════════════════════════\n");
                history.append(String.format("%-8s %-18s %-15s %-15s %-20s\n",
                        "ID", "Type", "Amount", "Balance After", "Date"));
                history.append("───────────────────────────────────────────────────────────────────────────\n");

                boolean hasRecords = false;
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        hasRecords = true;
                        history.append(String.format("%-8d %-18s ₹%-14.2f ₹%-14.2f %s\n",
                                rs.getInt("transaction_id"),
                                rs.getString("transaction_type"),
                                rs.getBigDecimal("amount"),
                                rs.getBigDecimal("balance_after"),
                                rs.getTimestamp("transaction_date")));
                    }
                }

                if (!hasRecords) {
                    history.append("\n                    No transactions found!\n");
                }

                history.append("═══════════════════════════════════════════════════════════════════════════");
                historyArea.setText(history.toString());

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            }
        });

        backBtn.addActionListener(e -> cardLayout.show(mainPanel, "DASHBOARD"));

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(searchPanel, BorderLayout.CENTER);
        panel.add(scrollPane, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createHeaderPanel(String title, String icon) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(primaryColor);
        panel.setPreferredSize(new Dimension(1200, 70));
        panel.setBorder(new EmptyBorder(10, 20, 10, 20));

        JLabel titleLabel = new JLabel(icon + " " + title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 26));
        titleLabel.setForeground(Color.WHITE);

        panel.add(titleLabel, BorderLayout.WEST);

        return panel;
    }

    private JTextField createTextField() {
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setPreferredSize(new Dimension(200, 35));
        return field;
    }

    private JButton createStyledButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(150, 35));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(color.darker());
            }
            public void mouseExited(MouseEvent e) {
                btn.setBackground(color);
            }
        });

        return btn;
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

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_ACCOUNT_NUMBER_ATTEMPTS = 5;

    /** "ACC" followed by 12 random digits. */
    private static String generateAccountNumber() {
        return String.format("ACC%012d", RANDOM.nextLong(1_000_000_000_000L));
    }

    /**
     * Inserts a new account together with its initial deposit in one database
     * transaction. Account numbers used to be built from the clock, so two
     * accounts created in the same millisecond got the same number; now the
     * number is random and a new one is tried if it is already taken.
     */
    private String insertAccount(Connection conn, String name, String email, String phone,
                                 BigDecimal deposit, String accountType) throws SQLException {
        for (int attempt = 1; ; attempt++) {
            String accountNumber = generateAccountNumber();
            try (PreparedStatement pstmt = conn.prepareStatement(
                    "INSERT INTO accounts (account_number, user_id, name, email, phone, balance, account_type) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                pstmt.setString(1, accountNumber);
                pstmt.setInt(2, currentUser.getUserId());
                pstmt.setString(3, name);
                pstmt.setString(4, email.isEmpty() ? null : email);
                pstmt.setString(5, phone);
                pstmt.setBigDecimal(6, deposit);
                pstmt.setString(7, accountType);
                pstmt.executeUpdate();

                if (deposit.signum() > 0) {
                    recordTransaction(conn, accountNumber, "INITIAL_DEPOSIT", deposit, deposit);
                }

                conn.commit();
                return accountNumber;
            } catch (SQLIntegrityConstraintViolationException ex) {
                conn.rollback();
                if (attempt == MAX_ACCOUNT_NUMBER_ATTEMPTS) {
                    throw ex;
                }
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        }
    }

    /**
     * Customers may only operate on their own accounts; administrators may
     * operate on any account. An account that does not exist is treated as
     * accessible so that the caller can report it as "not found".
     */
    private boolean canAccess(Connection conn, String accountNumber) throws SQLException {
        if (currentUser.isAdmin()) {
            return true;
        }
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT user_id FROM accounts WHERE account_number = ?")) {
            stmt.setString(1, accountNumber);
            try (ResultSet rs = stmt.executeQuery()) {
                return !rs.next() || rs.getInt("user_id") == currentUser.getUserId();
            }
        }
    }

    /**
     * Locks the account row for the current database transaction and returns
     * its balance, or null when the account does not exist.
     */
    private BigDecimal lockBalance(Connection conn, String accountNumber) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT balance FROM accounts WHERE account_number = ? FOR UPDATE")) {
            stmt.setString(1, accountNumber);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getBigDecimal("balance") : null;
            }
        }
    }

    /**
     * Writes a transaction row using the caller's connection, so the row is
     * committed or rolled back together with the balance update. A separate
     * connection would wait on the row lock held by the caller.
     */
    private void recordTransaction(Connection conn, String accountNumber, String type,
                                   BigDecimal amount, BigDecimal balanceAfter) throws SQLException {
        try (PreparedStatement pstmt = conn.prepareStatement(
                "INSERT INTO transactions (account_number, transaction_type, amount, balance_after) VALUES (?, ?, ?, ?)")) {
            pstmt.setString(1, accountNumber);
            pstmt.setString(2, type);
            pstmt.setBigDecimal(3, amount);
            pstmt.setBigDecimal(4, balanceAfter);
            pstmt.executeUpdate();
        }
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Show splash screen and initialize database in background
        SwingUtilities.invokeLater(() -> {
            SplashScreen splash = new SplashScreen();
            splash.setVisible(true);

            // Initialize database in background thread
            new Thread(() -> {
                try {
                    splash.updateStatus("Connecting to MySQL server...");
                    Thread.sleep(500);

                    splash.updateStatus("Creating database and tables...");
                    DatabaseManager.initializeDatabase();
                    Thread.sleep(500);

                    splash.updateStatus("Loading application...");
                    Thread.sleep(500);

                    // Close splash and show login
                    SwingUtilities.invokeLater(() -> {
                        splash.close();
                        new LoginFrame().setVisible(true);
                    });

                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        splash.close();
                        System.exit(1);
                    });
                }
            }).start();
        });
    }
}