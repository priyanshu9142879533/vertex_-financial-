import java.sql.*;
import java.util.Scanner;

public class BankBackendSQL {
    private static final String DB_URL = "jdbc:sqlite:bank.db";

    public static void main(String[] args) {
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            createTables(conn);
            runCLI(conn);
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    private static void createTables(Connection conn) throws SQLException {
        String sql = """
            CREATE TABLE IF NOT EXISTS accounts (
                account_number TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                pin TEXT NOT NULL,
                balance REAL NOT NULL DEFAULT 0,
                fixed_deposit REAL NOT NULL DEFAULT 0
            );
        """;
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private static void runCLI(Connection conn) throws SQLException {
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.println("\n------ BANK SYSTEM MENU ------");
            System.out.println("1. Create Account");
            System.out.println("2. Login to Account");
            System.out.println("3. Exit");
            System.out.print("Choose Option: ");
            int choice = Integer.parseInt(scanner.nextLine());
            switch (choice) {
                case 1 -> createAccount(conn, scanner);
                case 2 -> login(conn, scanner);
                case 3 -> {
                    System.out.println("Thank you for using the bank system.");
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private static void createAccount(Connection conn, Scanner scanner) throws SQLException {
        System.out.print("Enter Account Number: ");
        String accNo = scanner.nextLine();
        System.out.print("Enter Account Holder Name: ");
        String name = scanner.nextLine();
        System.out.print("Set 4-digit PIN: ");
        String pin = scanner.nextLine();
        if (!pin.matches("\\d{4}")) {
            System.out.println("PIN must be a 4-digit number.");
            return;
        }
        String checkSql = "SELECT 1 FROM accounts WHERE account_number = ?";
        try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
            checkStmt.setString(1, accNo);
            ResultSet rs = checkStmt.executeQuery();
            if (rs.next()) {
                System.out.println("Account with this number already exists.");
                return;
            }
        }
        String sql = "INSERT INTO accounts (account_number, name, pin, balance, fixed_deposit) VALUES (?, ?, ?, 0, 0)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, accNo);
            stmt.setString(2, name);
            stmt.setString(3, pin);
            stmt.executeUpdate();
            System.out.println("Account created successfully.");
        }
    }

    private static void login(Connection conn, Scanner scanner) throws SQLException {
        System.out.print("Enter Account Number: ");
        String accNo = scanner.nextLine();
        System.out.print("Enter 4-digit PIN: ");
        String pin = scanner.nextLine();
        String sql = "SELECT * FROM accounts WHERE account_number = ? AND pin = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, accNo);
            stmt.setString(2, pin);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                userMenu(conn, scanner, accNo);
            } else {
                System.out.println("Invalid account number or PIN.");
            }
        }
    }

    private static void userMenu(Connection conn, Scanner scanner, String accNo) throws SQLException {
        while (true) {
            String name = getAccountName(conn, accNo);
            System.out.println("\n--- Welcome " + name + " ---");
            System.out.println("1. Deposit");
            System.out.println("2. Withdraw");
            System.out.println("3. Create Fixed Deposit");
            System.out.println("4. Show Account Details");
            System.out.println("5. Logout");
            System.out.print("Choose Option: ");
            int option = Integer.parseInt(scanner.nextLine());
            switch (option) {
                case 1 -> deposit(conn, scanner, accNo);
                case 2 -> withdraw(conn, scanner, accNo);
                case 3 -> createFD(conn, scanner, accNo);
                case 4 -> showDetails(conn, accNo);
                case 5 -> {
                    System.out.println("Logged out.\n");
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private static String getAccountName(Connection conn, String accNo) throws SQLException {
        String sql = "SELECT name FROM accounts WHERE account_number = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, accNo);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getString("name");
        }
        return "";
    }

    private static void deposit(Connection conn, Scanner scanner, String accNo) throws SQLException {
        System.out.print("Enter amount to deposit: ");
        double amt = Double.parseDouble(scanner.nextLine());
        if (amt <= 0) {
            System.out.println("Enter a valid amount.");
            return;
        }
        String sql = "UPDATE accounts SET balance = balance + ? WHERE account_number = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setDouble(1, amt);
            stmt.setString(2, accNo);
            stmt.executeUpdate();
            System.out.println("Deposited Rs." + amt);
        }
    }

    private static void withdraw(Connection conn, Scanner scanner, String accNo) throws SQLException {
        System.out.print("Enter amount to withdraw: ");
        double amt = Double.parseDouble(scanner.nextLine());
        double balance = getBalance(conn, accNo);
        if (amt <= 0 || amt > balance) {
            System.out.println("Invalid or insufficient balance.");
            return;
        }
        String sql = "UPDATE accounts SET balance = balance - ? WHERE account_number = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setDouble(1, amt);
            stmt.setString(2, accNo);
            stmt.executeUpdate();
            System.out.println("Withdrawn Rs." + amt);
        }
    }

    private static void createFD(Connection conn, Scanner scanner, String accNo) throws SQLException {
        System.out.print("Enter amount for FD: ");
        double amt = Double.parseDouble(scanner.nextLine());
        double balance = getBalance(conn, accNo);
        if (amt <= 0 || amt > balance) {
            System.out.println("Invalid FD amount.");
            return;
        }
        String sql = "UPDATE accounts SET balance = balance - ?, fixed_deposit = fixed_deposit + ? WHERE account_number = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setDouble(1, amt);
            stmt.setDouble(2, amt);
            stmt.setString(3, accNo);
            stmt.executeUpdate();
            System.out.println("Fixed Deposit created: Rs." + amt);
        }
    }

    private static double getBalance(Connection conn, String accNo) throws SQLException {
        String sql = "SELECT balance FROM accounts WHERE account_number = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, accNo);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getDouble("balance");
        }
        return 0.0;
    }

    private static void showDetails(Connection conn, String accNo) throws SQLException {
        String sql = "SELECT * FROM accounts WHERE account_number = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, accNo);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                System.out.println("Account Number: " + rs.getString("account_number"));
                System.out.println("Name: " + rs.getString("name"));
                System.out.println("Available Balance: Rs." + rs.getDouble("balance"));
                System.out.println("Fixed Deposit: Rs." + rs.getDouble("fixed_deposit"));
                System.out.println("Total Balance: Rs." + (rs.getDouble("balance") + rs.getDouble("fixed_deposit")));
            }
        }
    }
} 