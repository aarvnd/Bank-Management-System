import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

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
        mainPanel.add(createChangePasswordPanel(), "PASSWORD");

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

        JButton passwordBtn = new JButton("Change Password");
        passwordBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        passwordBtn.setBackground(secondaryColor);
        passwordBtn.setForeground(Color.WHITE);
        passwordBtn.setFocusPainted(false);
        passwordBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        passwordBtn.addActionListener(e -> cardLayout.show(mainPanel, "PASSWORD"));

        userPanel.add(userLabel);
        userPanel.add(passwordBtn);
        userPanel.add(logoutBtn);

        headerPanel.add(titleLabel, BorderLayout.WEST);
        headerPanel.add(userPanel, BorderLayout.EAST);

        // Center panel with buttons
        JPanel centerPanel = new JPanel(new GridBagLayout());
        centerPanel.setBackground(Color.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 15, 10, 15);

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

        // Accounts of the logged-in user (every account for an administrator),
        // so that account numbers do not have to be remembered or written down
        DefaultTableModel accountsModel = new DefaultTableModel(
                new String[]{"Account Number", "Account Holder", "Type", "Balance (₹)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable accountsTable = new JTable(accountsModel);
        accountsTable.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        accountsTable.setRowHeight(26);
        accountsTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
        JScrollPane accountsScroll = new JScrollPane(accountsTable);
        accountsScroll.setPreferredSize(new Dimension(1100, 150));

        JLabel accountsTitle = new JLabel(currentUser.isAdmin() ? "All Accounts" : "My Accounts");
        accountsTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        accountsTitle.setForeground(secondaryColor);

        JPanel accountsHeader = new JPanel(new BorderLayout());
        accountsHeader.setBackground(Color.WHITE);
        accountsHeader.add(accountsTitle, BorderLayout.WEST);

        // Administrators can narrow the list down by the account holder's name
        JTextField holderSearchField = FormUtils.createTextField();
        holderSearchField.setPreferredSize(new Dimension(220, 30));
        if (currentUser.isAdmin()) {
            JButton holderSearchBtn = createStyledButton("Search", primaryColor);
            holderSearchBtn.setPreferredSize(new Dimension(100, 30));
            holderSearchBtn.addActionListener(e -> loadAccounts(accountsModel, holderSearchField.getText()));
            holderSearchField.addActionListener(e -> holderSearchBtn.doClick());

            JPanel holderSearchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            holderSearchPanel.setBackground(Color.WHITE);
            holderSearchPanel.add(new JLabel("Account holder:"));
            holderSearchPanel.add(holderSearchField);
            holderSearchPanel.add(holderSearchBtn);
            accountsHeader.add(holderSearchPanel, BorderLayout.EAST);
        }

        JPanel accountsPanel = new JPanel(new BorderLayout(0, 8));
        accountsPanel.setBackground(Color.WHITE);
        accountsPanel.setBorder(new EmptyBorder(0, 40, 20, 40));
        accountsPanel.add(accountsHeader, BorderLayout.NORTH);
        accountsPanel.add(accountsScroll, BorderLayout.CENTER);

        // Reload every time the dashboard is shown again, so that new accounts
        // and changed balances appear without logging out
        panel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                loadAccounts(accountsModel, holderSearchField.getText());
            }
        });
        loadAccounts(accountsModel, "");

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(centerPanel, BorderLayout.CENTER);
        panel.add(accountsPanel, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * Fills the dashboard table: own accounts for a customer, the latest 200
     * accounts for an administrator. An administrator can pass part of an
     * account holder's name to see only the matching accounts.
     */
    private void loadAccounts(DefaultTableModel model, String holderName) {
        boolean admin = currentUser.isAdmin();
        String filter = (admin && holderName != null) ? holderName.trim() : "";

        String sql = "SELECT account_number, name, account_type, balance FROM accounts";
        if (!admin) {
            sql += " WHERE user_id = ? ORDER BY created_date, account_number";
        } else if (!filter.isEmpty()) {
            sql += " WHERE name LIKE ? ORDER BY name, account_number LIMIT 200";
        } else {
            sql += " ORDER BY created_date DESC, account_number LIMIT 200";
        }

        model.setRowCount(0);
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            if (!admin) {
                pstmt.setInt(1, currentUser.getUserId());
            } else if (!filter.isEmpty()) {
                pstmt.setString(1, "%" + escapeLike(filter) + "%");
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    model.addRow(new Object[]{
                            rs.getString("account_number"),
                            rs.getString("name"),
                            rs.getString("account_type"),
                            String.format("%.2f", rs.getBigDecimal("balance"))
                    });
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /** Makes %, _ and the backslash in a search text match themselves instead of acting as LIKE wildcards. */
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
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

        JTextField nameField = FormUtils.createTextField();
        JTextField emailField = FormUtils.createTextField();
        JTextField phoneField = FormUtils.createTextField();
        JTextField initialDepositField = FormUtils.createTextField();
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

        FormUtils.addFormField(formPanel, gbc, 0, "Full Name:", nameField);
        FormUtils.addFormField(formPanel, gbc, 1, "Email:", emailField);
        FormUtils.addFormField(formPanel, gbc, 2, "Phone:", phoneField);
        FormUtils.addFormField(formPanel, gbc, 3, "Initial Deposit:", initialDepositField);
        FormUtils.addFormField(formPanel, gbc, 4, "Account Type:", accountTypeBox);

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

        JTextField accountField = FormUtils.createTextField();
        JTextField amountField = FormUtils.createTextField();
        JLabel balanceLabel = new JLabel("Current Balance: ₹0.00");
        balanceLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        balanceLabel.setForeground(primaryColor);

        FormUtils.addFormField(formPanel, gbc, 0, "Account Number:", accountField);
        FormUtils.addFormField(formPanel, gbc, 1, "Amount:", amountField);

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

        JTextField fromAccountField = FormUtils.createTextField();
        JTextField toAccountField = FormUtils.createTextField();
        JTextField amountField = FormUtils.createTextField();

        FormUtils.addFormField(formPanel, gbc, 0, "From Account:", fromAccountField);
        FormUtils.addFormField(formPanel, gbc, 1, "To Account:", toAccountField);
        FormUtils.addFormField(formPanel, gbc, 2, "Amount:", amountField);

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

                // Show who is going to receive the money and ask before anything
                // is moved, so that a mistyped account number can still be caught.
                // The checks below run again inside the database transaction.
                String recipientName;
                try (Connection conn = DatabaseManager.getConnection()) {
                    if (!canAccess(conn, fromAccount)) {
                        JOptionPane.showMessageDialog(this, "You can only transfer money out of your own accounts!");
                        return;
                    }
                    if (findHolderName(conn, fromAccount) == null) {
                        JOptionPane.showMessageDialog(this, "From account not found!");
                        return;
                    }
                    recipientName = findHolderName(conn, toAccount);
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, "Transfer failed: " + ex.getMessage());
                    return;
                }

                if (recipientName == null) {
                    JOptionPane.showMessageDialog(this, "To account not found!");
                    return;
                }

                int answer = JOptionPane.showConfirmDialog(this,
                        "Transfer ₹" + String.format("%.2f", amount) + " to " + recipientName
                                + " (" + toAccount + ")?",
                        "Confirm Transfer", JOptionPane.YES_NO_OPTION);
                if (answer != JOptionPane.YES_OPTION) {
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

        JTextField searchField = FormUtils.createTextField();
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

        JTextField searchField = FormUtils.createTextField();
        searchField.setPreferredSize(new Dimension(300, 35));
        JButton searchBtn = createStyledButton("View History", primaryColor);
        JButton exportBtn = createStyledButton("Export CSV", accentColor);
        JButton backBtn = createStyledButton("Back", secondaryColor);

        searchPanel.add(new JLabel("Account Number:"));
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);
        searchPanel.add(exportBtn);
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

        exportBtn.addActionListener(e -> {
            String accountNumber = searchField.getText().trim();
            if (accountNumber.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter account number!");
                return;
            }

            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Export Transaction History");
            chooser.setSelectedFile(new File(accountNumber + "_transactions.csv"));
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return;
            }

            File file = chooser.getSelectedFile();
            try {
                int count = exportTransactions(accountNumber, file);
                if (count < 0) {
                    JOptionPane.showMessageDialog(this, "Account not found or it is not your account!");
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Exported " + count + " transactions to\n" + file.getAbsolutePath(),
                            "Success", JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Could not write the file: " + ex.getMessage());
            }
        });

        backBtn.addActionListener(e -> cardLayout.show(mainPanel, "DASHBOARD"));

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(searchPanel, BorderLayout.CENTER);
        panel.add(scrollPane, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * Writes the complete transaction history of an account, oldest first, to a CSV file.
     *
     * @return the number of transactions written, or -1 when the account does
     *         not exist or the current user may not access it
     */
    int exportTransactions(String accountNumber, File file) throws SQLException, IOException {
        List<String[]> rows = new ArrayList<>();

        try (Connection conn = DatabaseManager.getConnection()) {
            try (PreparedStatement exists = conn.prepareStatement(
                    "SELECT 1 FROM accounts WHERE account_number = ?")) {
                exists.setString(1, accountNumber);
                try (ResultSet rs = exists.executeQuery()) {
                    if (!rs.next()) {
                        return -1;
                    }
                }
            }
            if (!canAccess(conn, accountNumber)) {
                return -1;
            }

            try (PreparedStatement pstmt = conn.prepareStatement(
                    "SELECT * FROM transactions WHERE account_number = ? ORDER BY transaction_date, transaction_id")) {
                pstmt.setString(1, accountNumber);
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        rows.add(new String[]{
                                String.valueOf(rs.getInt("transaction_id")),
                                rs.getString("transaction_type"),
                                rs.getBigDecimal("amount").toPlainString(),
                                rs.getBigDecimal("balance_after").toPlainString(),
                                String.valueOf(rs.getTimestamp("transaction_date"))
                        });
                    }
                }
            }
        }

        CsvExporter.write(file.toPath(),
                new String[]{"Transaction ID", "Type", "Amount", "Balance After", "Date"}, rows);
        return rows.size();
    }

    private JPanel createChangePasswordPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);

        JPanel headerPanel = createHeaderPanel("Change Password", "🔒");

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(50, 100, 50, 100));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 15, 15, 15);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JPasswordField currentField = createPasswordField();
        JPasswordField newField = createPasswordField();
        JPasswordField confirmField = createPasswordField();

        FormUtils.addFormField(formPanel, gbc, 0, "Current Password:", currentField);
        FormUtils.addFormField(formPanel, gbc, 1, "New Password:", newField);
        FormUtils.addFormField(formPanel, gbc, 2, "Confirm New Password:", confirmField);

        JButton updateBtn = createStyledButton("Update Password", accentColor);
        updateBtn.setPreferredSize(new Dimension(180, 35));
        JButton backBtn = createStyledButton("Back", secondaryColor);

        updateBtn.addActionListener(e -> {
            String currentPassword = new String(currentField.getPassword());
            String newPassword = new String(newField.getPassword());
            String confirmPassword = new String(confirmField.getPassword());

            if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill all three fields!");
                return;
            }

            if (newPassword.length() < 6) {
                JOptionPane.showMessageDialog(this, "New password must be at least 6 characters!");
                return;
            }

            if (!newPassword.equals(confirmPassword)) {
                JOptionPane.showMessageDialog(this, "New passwords do not match!");
                return;
            }

            if (newPassword.equals(currentPassword)) {
                JOptionPane.showMessageDialog(this, "New password must be different from the current password!");
                return;
            }

            try (Connection conn = DatabaseManager.getConnection()) {
                String storedHash = null;
                try (PreparedStatement select = conn.prepareStatement(
                        "SELECT password FROM users WHERE user_id = ?")) {
                    select.setInt(1, currentUser.getUserId());
                    try (ResultSet rs = select.executeQuery()) {
                        if (rs.next()) {
                            storedHash = rs.getString("password");
                        }
                    }
                }

                if (!PasswordHasher.verify(currentPassword, storedHash)) {
                    JOptionPane.showMessageDialog(this, "Current password is incorrect!");
                    return;
                }

                try (PreparedStatement update = conn.prepareStatement(
                        "UPDATE users SET password = ? WHERE user_id = ?")) {
                    update.setString(1, PasswordHasher.hash(newPassword));
                    update.setInt(2, currentUser.getUserId());
                    update.executeUpdate();
                }

                JOptionPane.showMessageDialog(this,
                        "Password changed successfully!",
                        "Success", JOptionPane.INFORMATION_MESSAGE);

                currentField.setText("");
                newField.setText("");
                confirmField.setText("");

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
            }
        });

        backBtn.addActionListener(e -> {
            currentField.setText("");
            newField.setText("");
            confirmField.setText("");
            cardLayout.show(mainPanel, "DASHBOARD");
        });

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.add(updateBtn);
        buttonPanel.add(backBtn);

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(25, 15, 15, 15);
        formPanel.add(buttonPanel, gbc);

        panel.add(headerPanel, BorderLayout.NORTH);
        panel.add(formPanel, BorderLayout.CENTER);

        return panel;
    }

    private JPasswordField createPasswordField() {
        JPasswordField field = new JPasswordField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setPreferredSize(new Dimension(200, 35));
        return field;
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

    /** Returns the account holder's name, or null when the account does not exist. */
    private String findHolderName(Connection conn, String accountNumber) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
                "SELECT name FROM accounts WHERE account_number = ?")) {
            stmt.setString(1, accountNumber);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getString("name") : null;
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

                } catch (Throwable t) {
                    // An unexpected failure here used to close the splash screen
                    // and exit without a word, and an Error (for example a missing
                    // class) left the splash screen open forever. Tell the user instead.
                    t.printStackTrace();
                    String reason = t.getClass().getSimpleName()
                            + (t.getMessage() != null ? ": " + t.getMessage() : "");
                    SwingUtilities.invokeLater(() -> {
                        splash.close();
                        JOptionPane.showMessageDialog(null,
                                "The application could not start.\n\n" + reason,
                                "Startup Error", JOptionPane.ERROR_MESSAGE);
                        System.exit(1);
                    });
                }
            }).start();
        });
    }
}
