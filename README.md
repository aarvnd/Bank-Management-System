# Bank Management System

A desktop banking application built with Java Swing and MySQL. Customers can sign up, open bank accounts, deposit, withdraw and transfer money, and view their transaction history. An administrator account is created automatically on first run.

## Features

- Login and sign up with salted PBKDF2 password hashes
- Separate customer and administrator roles
- Open Savings, Current and Fixed Deposit accounts with an initial deposit
- Deposit and withdraw money with a live balance check
- Transfer money between two accounts, with the recipient's name shown for confirmation first
- Dashboard table of your own accounts with current balances (all accounts for an administrator)
- Administrators can search accounts by the account holder's name
- Change your password from the dashboard
- View account details by account number
- Transaction history (latest 50 entries per account)
- Export the full transaction history of an account to a CSV file
- Database, tables and the default administrator are created automatically on first start

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| User interface | Java Swing |
| Database | MySQL 8 or newer |
| Database access | JDBC with MySQL Connector/J 9.5.0 |
| Build tool | Apache Maven |
| IDE | IntelliJ IDEA |

## Prerequisites

- JDK 21 or newer
- Apache Maven 3.9 or newer
- MySQL server (by default on `localhost:3306`)

## Setup

1. Clone the repository:

   ```bash
   git clone https://github.com/aarvnd/Bank-Management-System.git
   cd Bank-Management-System
   ```

2. Start your MySQL server.

3. Tell the application how to reach MySQL through environment variables. No password is stored in the source code.

   | Variable | Default | Meaning |
   |---|---|---|
   | `BANK_DB_HOST` | `localhost` | MySQL host |
   | `BANK_DB_PORT` | `3306` | MySQL port |
   | `BANK_DB_USER` | `root` | MySQL username |
   | `BANK_DB_PASSWORD` | empty | MySQL password |

   Linux and macOS:

   ```bash
   export BANK_DB_USER=root
   export BANK_DB_PASSWORD=your-mysql-password
   ```

   Windows (Command Prompt):

   ```bat
   set BANK_DB_USER=root
   set BANK_DB_PASSWORD=your-mysql-password
   ```

   In IntelliJ IDEA set them under **Run > Edit Configurations > Environment variables**.

4. Build and run with Maven. The MySQL driver is downloaded automatically:

   ```bash
   mvn compile exec:java
   ```

   In IntelliJ IDEA: open the project folder, let it import `pom.xml`, then run `BankManagementSystem`.

The application creates the `bank_db` database and all tables by itself the first time it starts.

## Running the Tests

The unit tests cover input validation, password hashing, CSV export and account number generation, and do not need a database:

```bash
mvn test
```

## Default Administrator

| Username | Password |
|---|---|
| `admin` | `admin123` |

Change this password before using the application with real data.

## Database Schema

| Table | Purpose | Key columns |
|---|---|---|
| `users` | Login accounts | `user_id`, `username`, `password`, `full_name`, `user_type` |
| `accounts` | Bank accounts owned by a user | `account_number`, `user_id`, `name`, `balance`, `account_type` |
| `transactions` | Every deposit, withdrawal and transfer | `transaction_id`, `account_number`, `transaction_type`, `amount`, `balance_after` |

The full table definitions are in [`docs/schema.sql`](docs/schema.sql). The application creates the tables itself, so running that file by hand is optional.

## Screenshots

Screenshots of the login screen, dashboard and transaction screens will be added in `docs/screenshots/`.

## Project Structure

```
Bank-Management-System/
├── src/
│   ├── main/
│   │   └── java/
│   │       ├── BankManagementSystem.java   # Main window: dashboard and all account screens
│   │       ├── CsvExporter.java            # CSV writing for the transaction export
│   │       ├── DatabaseManager.java        # Connection settings and table creation
│   │       ├── FormUtils.java              # Form helpers shared by the screens
│   │       ├── InputValidator.java         # Amount, email and phone validation
│   │       ├── LoginFrame.java             # Login screen
│   │       ├── PasswordHasher.java         # PBKDF2 password hashing
│   │       ├── SignUpFrame.java            # Sign up screen
│   │       ├── SplashScreen.java           # Loading screen shown at startup
│   │       ├── Theme.java                  # Colors and button styling shared by every screen
│   │       └── User.java                   # Logged-in user model
│   └── test/
│       └── java/
│           ├── AccountNumberTest.java
│           ├── CsvExporterTest.java
│           ├── InputValidatorTest.java
│           └── PasswordHasherTest.java
├── docs/
│   └── schema.sql                          # Database schema for reference
├── pom.xml                                 # Maven build file
├── Bank Project.iml                        # IntelliJ IDEA module file
├── LICENSE
└── README.md
```

## License

Released under the [MIT License](LICENSE).
