# Bank Management System

A desktop banking application built with Java Swing and MySQL. Customers can sign up, open bank accounts, deposit, withdraw and transfer money, and view their transaction history. An administrator account is created automatically on first run.

## Features

- Login and sign up with hashed passwords
- Separate customer and administrator roles
- Open Savings, Current and Fixed Deposit accounts with an initial deposit
- Deposit and withdraw money with a live balance check
- Transfer money between two accounts
- View account details by account number
- Transaction history (latest 50 entries per account)
- Database, tables and the default administrator are created automatically on first start

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| User interface | Java Swing |
| Database | MySQL 8 or newer |
| Database access | JDBC with MySQL Connector/J 9.5.0 |
| IDE | IntelliJ IDEA |

## Prerequisites

- JDK 21 or newer
- MySQL server running on `localhost:3306`
- [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) jar file

## Setup

1. Clone the repository:

   ```bash
   git clone https://github.com/aarvnd/Bank-Management-System.git
   cd Bank-Management-System
   ```

2. Start your MySQL server.

3. Open `src/BankManagementSystem.java` and set your MySQL username and password in the `DatabaseManager` class:

   ```java
   private static final String USER = "root";
   private static final String PASSWORD = "your-mysql-password";
   ```

4. Compile and run, with the Connector/J jar on the classpath:

   ```bash
   javac -d out src/BankManagementSystem.java
   java -cp "out:path/to/mysql-connector-j-9.5.0.jar" BankManagementSystem
   ```

   On Windows use `;` instead of `:` in the classpath.

   In IntelliJ IDEA: open the project, add the Connector/J jar under **File > Project Structure > Libraries**, then run `BankManagementSystem`.

The application creates the `bank_db` database and all tables by itself the first time it starts.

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

## Screenshots

Screenshots of the login screen, dashboard and transaction screens will be added in `docs/screenshots/`.

## Project Structure

```
Bank-Management-System/
├── src/
│   └── BankManagementSystem.java   # Database manager, login, sign up and main application
├── Bank Project.iml                # IntelliJ IDEA module file
├── LICENSE
└── README.md
```

## License

Released under the [MIT License](LICENSE).
