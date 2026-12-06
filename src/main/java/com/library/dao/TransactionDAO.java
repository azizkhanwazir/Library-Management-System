package com.library.dao;

import com.library.model.Transaction;
import com.library.model.User;
import com.library.util.AccessControl;
import com.library.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TransactionDAO {
    private final User actor;

    public TransactionDAO() { this(null); }
    public TransactionDAO(User actor) { this.actor = actor; }

    public boolean issueBook(Transaction t) {
        return t != null && t.getIssuedBy() > 0 && issueBook(
                t.getMemberId(), t.getBookId(), t.getIssueDate(), t.getDueDate(), t.getIssuedBy());
    }

    /** Inserts the issue record and reserves a copy atomically. */
    public boolean issueBook(int memberId, int bookId, LocalDate issueDate, LocalDate dueDate, int userId) {
        AccessControl.requireLibraryStaff(actor);
        if (userId != actor.getId()) throw new SecurityException("Issuing user mismatch.");
        return issueBookAuthorized(memberId, bookId, issueDate, dueDate, userId);
    }

    public boolean issueBook(int memberId, int bookId, LocalDate issueDate, LocalDate dueDate, User user) {
        AccessControl.requireLibraryStaff(user);
        if (actor != null && actor.getId() != user.getId()) throw new SecurityException("User mismatch.");
        return issueBookAuthorized(memberId, bookId, issueDate, dueDate, user.getId());
    }

    private boolean issueBookAuthorized(int memberId, int bookId, LocalDate issueDate, LocalDate dueDate, int userId) {
        if (memberId <= 0 || bookId <= 0 || userId <= 0 || issueDate == null || dueDate == null
                || dueDate.isBefore(issueDate)) return false;
        String insert = "INSERT INTO transactions (member_id, book_id, issue_date, due_date, status, issued_by) "
                      + "VALUES (?,?,?,?,'ISSUED',?)";
        String reserve = "UPDATE books SET available_copies=available_copies-1 "
                       + "WHERE id=? AND available_copies>0 AND total_copies>0 AND available_copies<=total_copies";
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement member = c.prepareStatement(
                         "SELECT id FROM members WHERE id=? AND active=1 FOR UPDATE");
                 PreparedStatement stock = c.prepareStatement(reserve);
                 PreparedStatement tx = c.prepareStatement(insert)) {
                member.setInt(1, memberId);
                try (ResultSet rs = member.executeQuery()) {
                    if (!rs.next()) { c.rollback(); return false; }
                }
                stock.setInt(1, bookId);
                if (stock.executeUpdate() != 1) { c.rollback(); return false; }
                tx.setInt(1, memberId);
                tx.setInt(2, bookId);
                tx.setDate(3, Date.valueOf(issueDate));
                tx.setDate(4, Date.valueOf(dueDate));
                tx.setInt(5, userId);
                if (tx.executeUpdate() != 1) { c.rollback(); return false; }
                c.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** Return status, fine, and inventory are committed as one operation. */
    public boolean returnBook(int transactionId, LocalDate returnDate) {
        AccessControl.requireLibraryStaff(actor);
        return returnBookAuthorized(transactionId, returnDate);
    }

    public boolean returnBook(int transactionId, LocalDate returnDate, User user) {
        AccessControl.requireLibraryStaff(user);
        if (actor != null && actor.getId() != user.getId()) throw new SecurityException("User mismatch.");
        return returnBookAuthorized(transactionId, returnDate);
    }

    private boolean returnBookAuthorized(int transactionId, LocalDate returnDate) {
        if (transactionId <= 0 || returnDate == null) return false;
        String find = "SELECT book_id,issue_date,due_date FROM transactions WHERE id=? AND status='ISSUED' FOR UPDATE";
        String updateTx = "UPDATE transactions SET return_date=?, fine_amount=?, status='RETURNED' "
                        + "WHERE id=? AND status='ISSUED'";
        String restore = "UPDATE books SET available_copies=available_copies+1 "
                       + "WHERE id=? AND available_copies<total_copies";
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement findTx = c.prepareStatement(find)) {
                findTx.setInt(1, transactionId);
                int bookId;
                LocalDate issueDate;
                LocalDate dueDate;
                try (ResultSet rs = findTx.executeQuery()) {
                    if (!rs.next()) { c.rollback(); return false; }
                    bookId = rs.getInt("book_id");
                    issueDate = rs.getDate("issue_date").toLocalDate();
                    dueDate = rs.getDate("due_date").toLocalDate();
                }
                if (returnDate.isBefore(issueDate)) { c.rollback(); return false; }
                double fine = Transaction.calculateFine(dueDate, returnDate);
                try (PreparedStatement update = c.prepareStatement(updateTx)) {
                    update.setDate(1, Date.valueOf(returnDate));
                    update.setDouble(2, fine);
                    update.setInt(3, transactionId);
                    if (update.executeUpdate() != 1) { c.rollback(); return false; }
                }
                try (PreparedStatement stock = c.prepareStatement(restore)) {
                    stock.setInt(1, bookId);
                    if (stock.executeUpdate() != 1) { c.rollback(); return false; }
                }
                c.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    /** Compatibility overload; the database computes the authoritative fine. */
    public boolean returnBook(int transactionId, LocalDate returnDate, double ignoredFine) {
        return returnBook(transactionId, returnDate);
    }

    public List<Transaction> getActiveTransactions() {
        AccessControl.requireLibraryStaff(actor);
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT t.id,m.name AS member_name,b.title AS book_title,t.member_id,t.book_id,"
                   + "t.issue_date,t.due_date FROM transactions t JOIN members m ON t.member_id=m.id "
                   + "JOIN books b ON t.book_id=b.id WHERE t.status='ISSUED' ORDER BY t.due_date";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<Transaction> getAllTransactions() {
        AccessControl.requireLibraryStaff(actor);
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT t.*,m.name AS member_name,b.title AS book_title FROM transactions t "
                   + "JOIN members m ON t.member_id=m.id JOIN books b ON t.book_id=b.id ORDER BY t.id DESC";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Transaction tx = map(rs);
                Date returned = rs.getDate("return_date");
                if (returned != null) tx.setReturnDate(returned.toLocalDate());
                tx.setFineAmount(rs.getDouble("fine_amount"));
                tx.setStatus(rs.getString("status"));
                list.add(tx);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    private Transaction map(ResultSet rs) throws SQLException {
        Transaction tx = new Transaction();
        tx.setId(rs.getInt("id"));
        tx.setMemberName(rs.getString("member_name"));
        tx.setBookTitle(rs.getString("book_title"));
        tx.setMemberId(rs.getInt("member_id"));
        tx.setBookId(rs.getInt("book_id"));
        tx.setIssueDate(rs.getDate("issue_date").toLocalDate());
        tx.setDueDate(rs.getDate("due_date").toLocalDate());
        tx.setStatus("ISSUED");
        return tx;
    }

    public int getIssuedCount() {
        AccessControl.requireLibraryStaff(actor);
        return count("SELECT COUNT(*) FROM transactions WHERE status='ISSUED'");
    }
    public int getOverdueCount() {
        AccessControl.requireLibraryStaff(actor);
        return count("SELECT COUNT(*) FROM transactions WHERE status='ISSUED' AND due_date<CURDATE()");
    }
    private int count(String sql) {
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) { return rs.next() ? rs.getInt(1) : 0; }
        catch (SQLException e) { e.printStackTrace(); return 0; }
    }
}
