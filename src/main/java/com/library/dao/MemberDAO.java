package com.library.dao;

import com.library.model.Member;
import com.library.model.User;
import com.library.util.AccessControl;
import com.library.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MemberDAO {

    public boolean addMember(Member m, User actor) {
        AccessControl.requireLibraryStaff(actor);
        if (m == null || m.getName() == null || m.getName().trim().isEmpty()) return false;
        String sql = "INSERT INTO members (name, email, phone, address) VALUES (?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, m.getName().trim());
            ps.setString(2, emptyToNull(m.getEmail()));
            ps.setString(3, emptyToNull(m.getPhone()));
            ps.setString(4, emptyToNull(m.getAddress()));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); return false; }
    }

    public boolean updateMember(Member m, User actor) {
        AccessControl.requireLibraryStaff(actor);
        if (m == null || m.getId() <= 0 || m.getName() == null || m.getName().trim().isEmpty()) return false;
        String sql = "UPDATE members SET name=?, email=?, phone=?, address=? WHERE id=?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, m.getName().trim());
            ps.setString(2, emptyToNull(m.getEmail()));
            ps.setString(3, emptyToNull(m.getPhone()));
            ps.setString(4, emptyToNull(m.getAddress()));
            ps.setInt(5, m.getId());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) { System.err.println("Could not update member: " + e.getMessage()); return false; }
    }

    public boolean deleteMember(int memberId, User actor) {
        AccessControl.requireLibraryStaff(actor);
        if (memberId <= 0) return false;
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM members WHERE id=?")) {
            ps.setInt(1, memberId);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            System.err.println("Could not delete member (it may have transaction history): " + e.getMessage());
            return false;
        }
    }

    public List<Member> getAllMembers(User actor) {
        AccessControl.requireLibraryStaff(actor);
        List<Member> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM members ORDER BY name")) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public List<Member> getActiveMembers(User actor) {
        AccessControl.requireLibraryStaff(actor);
        List<Member> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM members WHERE active=1 ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) { System.err.println("Could not load active members: " + e.getMessage()); }
        return list;
    }

    public List<Member> searchMembers(String keyword, User actor) {
        AccessControl.requireLibraryStaff(actor);
        List<Member> list = new ArrayList<>();
        String sql = "SELECT * FROM members WHERE name LIKE ? OR email LIKE ? ORDER BY name";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            String kw = "%" + (keyword == null ? "" : keyword.trim()) + "%";
            ps.setString(1, kw); ps.setString(2, kw);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public int getMemberCount(User actor) {
        AccessControl.requireLibraryStaff(actor);
        try (Connection c = DatabaseConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM members WHERE active=1")) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }

    private Member map(ResultSet rs) throws SQLException {
        Member m = new Member();
        m.setId(rs.getInt("id"));
        m.setName(rs.getString("name"));
        m.setEmail(rs.getString("email"));
        m.setPhone(rs.getString("phone"));
        m.setAddress(rs.getString("address"));
        m.setActive(rs.getBoolean("active"));
        return m;
    }

    private String emptyToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
