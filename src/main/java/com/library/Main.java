package com.library;

import com.library.ui.LoginFrame;
import com.library.util.UITheme;
import com.library.dao.UserDAO;
import com.library.util.PasswordHashing;

import javax.swing.*;
import java.io.Console;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * Entry point for the Library Management System.
 *
 * Run without arguments to open the Swing login screen. Setup commands are
 * --migrate-passwords and --create-admin.
 */
public class Main {
    public static void main(String[] args) {
        if (args.length > 0) {
            runCommand(args[0]);
            return;
        }
        // Apply theme before any UI is created
        UITheme.applyTheme();

        SwingUtilities.invokeLater(() -> {
            try {
                // Try system L&F fallback for rendering hints
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {}

            LoginFrame login = new LoginFrame();
            login.setVisible(true);
        });
    }

    private static void runCommand(String command) {
        UserDAO users = new UserDAO();
        try {
            if ("--migrate-passwords".equals(command)) {
                users.migrateLegacyPlaintextPasswords();
                System.out.println("Legacy user passwords were migrated to BCrypt hashes.");
                return;
            }
            if ("--create-admin".equals(command)) {
                createFirstAdmin(users);
                return;
            }
            System.err.println("Unknown option. Supported options: --migrate-passwords, --create-admin");
            System.exit(2);
        } catch (Exception e) {
            System.err.println("Setup failed: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void createFirstAdmin(UserDAO users) throws SQLException {
        Console console = System.console();
        if (console == null) {
            throw new IllegalStateException("Run --create-admin from a terminal that supports hidden password input.");
        }
        String username = console.readLine("Administrator username: ").trim();
        String fullName = console.readLine("Administrator full name: ").trim();
        char[] password = console.readPassword("Password (minimum 12 characters): ");
        char[] confirm = console.readPassword("Confirm password: ");
        try {
            if (password == null || confirm == null) throw new IllegalStateException("Password input was cancelled.");
            if (!Arrays.equals(password, confirm)) throw new IllegalArgumentException("Passwords do not match.");
            PasswordHashing.validate(password);
            if (!users.createFirstAdmin(username, password, fullName)) {
                throw new IllegalStateException("An account already exists; first-admin setup is disabled.");
            }
            System.out.println("Initial administrator created. You may now sign in.");
        } finally {
            if (password != null) Arrays.fill(password, '\0');
            if (confirm != null) Arrays.fill(confirm, '\0');
        }
    }
}
