package com.library.dao;

import com.library.model.Book;
import com.library.model.User;
import com.library.util.AccessControl;
import com.library.util.DatabaseConnection;
import com.library.util.InventoryPolicy;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BookDAO {
    public boolean addBook(Book book, User actor) {
        AccessControl.requireLibraryStaff(actor);
        if (!validInventory(book) || blank(book.getTitle()) || blank(book.getAuthor())) return false;
        String sql = "INSERT INTO books (title, author, isbn, category, publisher, year, total_copies, available_copies) "
                + "VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, book.getTitle().trim());
            ps.setString(2, book.getAuthor().trim());
            ps.setString(3, emptyToNull(book.getIsbn()));
            ps.setString(4, emptyToNull(book.getCategory()));
            ps.setString(5, emptyToNull(book.getPublisher()));
            setYear(ps, 6, book.getYear());
            ps.setInt(7, book.getTotalCopies());
            ps.setInt(8, book.getTotalCopies());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("Could not add book: " + e.getMessage());
            return false;
        }
    }

    /** Updates metadata and total stock while preserving copies currently on loan. */
    public boolean updateBook(Book book, User actor) {
        AccessControl.requireLibraryStaff(actor);
        if (book == null || book.getId() <= 0 || !validInventory(book)
                || blank(book.getTitle()) || blank(book.getAuthor())) return false;
        String sql = "UPDATE books SET title=?, author=?, isbn=?, category=?, publisher=?, year=?, "
                + "total_copies=?, available_copies=? WHERE id=?";
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int oldTotal;
                int oldAvailable;
                try (PreparedStatement find = c.prepareStatement(
                        "SELECT total_copies, available_copies FROM books WHERE id=? FOR UPDATE")) {
                    find.setInt(1, book.getId());
                    try (ResultSet rs = find.executeQuery()) {
                        if (!rs.next()) { c.rollback(); return false; }
                        oldTotal = rs.getInt("total_copies");
                        oldAvailable = rs.getInt("available_copies");
                    }
                }
                int newAvailable;
                try {
                    newAvailable = InventoryPolicy.availableAfterTotalChange(oldTotal, oldAvailable, book.getTotalCopies());
                } catch (IllegalArgumentException invalidInventory) {
                    c.rollback();
                    return false;
                }
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, book.getTitle().trim());
                    ps.setString(2, book.getAuthor().trim());
                    ps.setString(3, emptyToNull(book.getIsbn()));
                    ps.setString(4, emptyToNull(book.getCategory()));
                    ps.setString(5, emptyToNull(book.getPublisher()));
                    setYear(ps, 6, book.getYear());
                    ps.setInt(7, book.getTotalCopies());
                    ps.setInt(8, newAvailable);
                    ps.setInt(9, book.getId());
                    if (ps.executeUpdate() != 1) { c.rollback(); return false; }
                }
                c.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println("Could not update book: " + e.getMessage());
            return false;
        }
    }

    public boolean deleteBook(int bookId, User actor) {
        AccessControl.requireLibraryStaff(actor);
        if (bookId <= 0) return false;
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM books WHERE id=?")) {
            ps.setInt(1, bookId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            // The FK intentionally preserves book records referenced by circulation history.
            System.err.println("Could not delete book (it may have transaction history): " + e.getMessage());
            return false;
        }
    }

    public List<Book> getAllBooks() { return search("", false); }

    public List<Book> search(String keyword, boolean availableOnly) {
        List<Book> list = new ArrayList<>();
        String sql = "SELECT * FROM books WHERE (title LIKE ? OR author LIKE ? OR isbn LIKE ?)"
                + (availableOnly ? " AND available_copies > 0" : "") + " ORDER BY title";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            String kw = "%" + (keyword == null ? "" : keyword.trim()) + "%";
            ps.setString(1, kw); ps.setString(2, kw); ps.setString(3, kw);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { System.err.println("Could not search books: " + e.getMessage()); }
        return list;
    }

    public List<Book> getAvailableBooks() {
        List<Book> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM books WHERE available_copies > 0 ORDER BY title")) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { System.err.println("Could not load available books: " + e.getMessage()); }
        return list;
    }

    public int[] getStats() {
        int[] stats = {0, 0, 0, 0};
        String sql = "SELECT COUNT(*) AS cnt, COALESCE(SUM(total_copies),0) AS tc, "
                + "COALESCE(SUM(available_copies),0) AS ac FROM books";
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                stats[0] = rs.getInt("cnt");
                stats[1] = rs.getInt("tc");
                stats[2] = rs.getInt("ac");
                stats[3] = stats[1] - stats[2];
            }
        } catch (SQLException e) { System.err.println("Could not load book statistics: " + e.getMessage()); }
        return stats;
    }

    private Book map(ResultSet rs) throws SQLException {
        Book b = new Book();
        b.setId(rs.getInt("id")); b.setTitle(rs.getString("title"));
        b.setAuthor(rs.getString("author")); b.setIsbn(rs.getString("isbn"));
        b.setCategory(rs.getString("category")); b.setPublisher(rs.getString("publisher"));
        b.setYear(rs.getInt("year")); b.setTotalCopies(rs.getInt("total_copies"));
        b.setAvailableCopies(rs.getInt("available_copies"));
        return b;
    }

    /** Year 0 means "not entered": store NULL rather than a misleading year 0. */
    private static void setYear(PreparedStatement ps, int index, int year) throws SQLException {
        if (year > 0) ps.setInt(index, year);
        else ps.setNull(index, Types.INTEGER);
    }

    private boolean validInventory(Book book) {
        return book != null && InventoryPolicy.isValid(book.getTotalCopies(), book.getTotalCopies())
                && book.getYear() >= 0;
    }
    private boolean blank(String value) { return value == null || value.trim().isEmpty(); }
    private String emptyToNull(String value) { return blank(value) ? null : value.trim(); }
}
