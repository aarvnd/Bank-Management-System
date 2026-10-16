import javax.swing.JOptionPane;
import java.sql.*;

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
