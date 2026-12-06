package com.library.dao;

import com.library.model.User;
import com.library.util.AccessControl;
import com.library.util.DatabaseConnection;
import com.library.util.PasswordHashing;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;

public class UserDAO {

    /**
     * Checks a username and password.
     *
     * @return the signed-in user, or {@code null} when the credentials are wrong
     * @throws SQLException when the database cannot be reached or queried, so callers can
     *                      tell a configuration/connection problem apart from a bad password
     */
    public User authenticate(String username, char[] password) throws SQLException {
        String sql = "SELECT id, username, password_hash, role, full_name FROM users WHERE username = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username == null ? "" : username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && PasswordHashing.verify(password, rs.getString("password_hash"))) {
                    User user = new User();
                    user.setId(rs.getInt("id"));
                    user.setUsername(rs.getString("username"));
                    user.setRole(rs.getString("role"));
                    user.setFullName(rs.getString("full_name"));
                    return user;
                }
            }
        }
        return null;
    }

    /** Admin-only account creation for future account-management screens. */
    public boolean createUser(User actor, String username, char[] password, String role, String fullName)
            throws SQLException {
        AccessControl.requireAdmin(actor);
        validateIdentity(username, fullName);
        if (!"ADMIN".equals(role) && !"LIBRARIAN".equals(role) && !"STUDENT".equals(role)) {
            throw new IllegalArgumentException("Unsupported role.");
        }
        String hash = PasswordHashing.hash(password);
        String sql = "INSERT INTO users (username, password_hash, role, full_name) VALUES (?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, hash);
            ps.setString(3, role);
            ps.setString(4, fullName.trim());
            return ps.executeUpdate() == 1;
        }
    }

    /** Creates the first administrator only, serialized with a MySQL named lock. */
    public boolean createFirstAdmin(String username, char[] password, String fullName) throws SQLException {
        validateIdentity(username, fullName);
        String hash = PasswordHashing.hash(password);
        try (Connection c = DatabaseConnection.getConnection();
             Statement lock = c.createStatement()) {
            try (ResultSet rs = lock.executeQuery("SELECT GET_LOCK('library_ms_first_admin', 10)")) {
                if (!rs.next() || rs.getInt(1) != 1) throw new SQLException("Could not acquire setup lock.");
            }
            try {
                c.setAutoCommit(false);
                try (Statement check = c.createStatement();
                     ResultSet rs = check.executeQuery("SELECT COUNT(*) FROM users")) {
                    rs.next();
                    if (rs.getLong(1) != 0) {
                        c.rollback();
                        return false;
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO users (username, password_hash, role, full_name) VALUES (?,?,'ADMIN',?)")) {
                    ps.setString(1, username.trim());
                    ps.setString(2, hash);
                    ps.setString(3, fullName.trim());
                    boolean created = ps.executeUpdate() == 1;
                    c.commit();
                    return created;
                } catch (SQLException e) {
                    c.rollback();
                    throw e;
                }
            } finally {
                try (ResultSet ignored = lock.executeQuery("SELECT RELEASE_LOCK('library_ms_first_admin')")) {
                    // Release named lock even when setup fails.
                }
            }
        }
    }

    /**
     * One-time in-place migration for the original plaintext `password` column.
     * Existing user rows and IDs are retained; only the credential representation changes.
     */
    public void migrateLegacyPlaintextPasswords() throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            DatabaseMetaData metadata = c.getMetaData();
            boolean hasPlain = hasColumn(metadata, "password");
            if (!hasPlain) {
                try (Statement st = c.createStatement()) {
                    st.execute("ALTER TABLE users MODIFY role ENUM('ADMIN','LIBRARIAN','STUDENT') NOT NULL");
                }
                return;
            }

            boolean hasHash = hasColumn(metadata, "password_hash");
            if (!hasHash) {
                try (Statement st = c.createStatement()) {
                    st.execute("ALTER TABLE users ADD COLUMN password_hash VARCHAR(60) NULL");
                }
            }

            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT id, password, password_hash FROM users")) {
                while (rs.next()) {
                    String existingHash = rs.getString("password_hash");
                    if (existingHash != null && !existingHash.isEmpty()) continue;
                    String oldPassword = rs.getString("password");
                    if (oldPassword == null) throw new SQLException("A legacy user has no password to migrate.");
                    String bcrypt = oldPassword.matches("^\\$2[aby]\\$.*")
                            ? oldPassword : BCrypt.hashpw(oldPassword, BCrypt.gensalt(12));
                    try (PreparedStatement update = c.prepareStatement(
                            "UPDATE users SET password_hash=? WHERE id=? AND (password_hash IS NULL OR password_hash='')")) {
                        update.setString(1, bcrypt);
                        update.setInt(2, rs.getInt("id"));
                        update.executeUpdate();
                    }
                }
            }
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users WHERE password_hash IS NULL OR password_hash=''")) {
                rs.next();
                if (rs.getLong(1) != 0) throw new SQLException("Password migration incomplete; plaintext column was retained.");
            }
            try (Statement st = c.createStatement()) {
                st.execute("ALTER TABLE users MODIFY password_hash VARCHAR(60) NOT NULL");
                st.execute("ALTER TABLE users DROP COLUMN password");
                st.execute("ALTER TABLE users MODIFY role ENUM('ADMIN','LIBRARIAN','STUDENT') NOT NULL");
            }
        }
    }

    private boolean hasColumn(DatabaseMetaData metadata, String column) throws SQLException {
        try (ResultSet rs = metadata.getColumns(null, null, "users", column)) {
            if (rs.next()) return true;
        }
        try (ResultSet rs = metadata.getColumns(null, null, "USERS", column)) {
            return rs.next();
        }
    }

    private void validateIdentity(String username, String fullName) {
        if (username == null || username.trim().isEmpty() || username.trim().length() > 50) {
            throw new IllegalArgumentException("Username must contain 1 to 50 characters.");
        }
        if (fullName == null || fullName.trim().isEmpty() || fullName.trim().length() > 100) {
            throw new IllegalArgumentException("Full name must contain 1 to 100 characters.");
        }
    }
}
