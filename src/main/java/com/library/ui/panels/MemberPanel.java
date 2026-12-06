package com.library.ui.panels;

import com.library.dao.MemberDAO;
import com.library.model.Member;
import com.library.model.User;
import com.library.util.UITheme;
import com.library.util.AccessControl;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class MemberPanel extends JPanel {

    private final MemberDAO memberDAO = new MemberDAO();
    private final User currentUser;
    private DefaultTableModel tableModel;
    private JTextField searchField;
    private JTable table;
    private final Map<Integer, Member> visibleMembers = new HashMap<>();

    public MemberPanel(User currentUser) {
        AccessControl.requireLibraryStaff(currentUser);
        this.currentUser = currentUser;
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        build();
    }

    private void build() {
        // Header
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        JLabel title = UITheme.label("👤  Member Management", UITheme.FONT_TITLE, UITheme.TEXT_PRIMARY);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnEdit = UITheme.secondaryButton("Edit");
        JButton btnDelete = UITheme.dangerButton("Delete");
        JButton btnAdd = UITheme.primaryButton("＋  Register Member");
        btnEdit.addActionListener(e -> showEditDialog());
        btnDelete.addActionListener(e -> deleteSelectedMember());
        btnAdd.addActionListener(e -> showAddDialog());
        header.add(title, BorderLayout.WEST);
        if (AccessControl.canManageLibrary(currentUser)) {
            actions.add(btnEdit);
            actions.add(btnDelete);
            actions.add(btnAdd);
            header.add(actions, BorderLayout.EAST);
        }

        // Search
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchRow.setOpaque(false);
        searchField = UITheme.textField();
        searchField.setPreferredSize(new Dimension(280, 36));
        JButton btnSearch = UITheme.secondaryButton("🔍 Search");
        btnSearch.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh());
        searchRow.add(UITheme.label("Filter:", UITheme.FONT_BODY, UITheme.TEXT_MUTED));
        searchRow.add(searchField);
        searchRow.add(btnSearch);

        top.add(header,    BorderLayout.NORTH);
        top.add(searchRow, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        // Table
        String[] cols = {"ID", "Name", "Email", "Phone", "Address", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UITheme.styleTable(table);

        int[] widths = {40, 160, 200, 120, 260, 70};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        // Color status
        table.getColumnModel().getColumn(5).setCellRenderer(
            new javax.swing.table.DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable t, Object val,
                        boolean sel, boolean focus, int row, int col) {
                    super.getTableCellRendererComponent(t, val, sel, focus, row, col);
                    if (!sel) setForeground("Active".equals(val) ? UITheme.SUCCESS : UITheme.DANGER);
                    setBorder(new EmptyBorder(0, 10, 0, 10));
                    return this;
                }
            });

        add(UITheme.scrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        String kw = searchField != null ? searchField.getText().trim() : "";
        List<Member> members = kw.isEmpty() ? memberDAO.getAllMembers(currentUser) : memberDAO.searchMembers(kw, currentUser);
        visibleMembers.clear();
        tableModel.setRowCount(0);
        for (Member m : members) {
            visibleMembers.put(m.getId(), m);
            tableModel.addRow(new Object[]{
                m.getId(), m.getName(), m.getEmail(), m.getPhone(),
                m.getAddress(), m.isActive() ? "Active" : "Inactive"
            });
        }
    }

    private void showAddDialog() { showMemberDialog(null); }

    private void showEditDialog() {
        Member selected = selectedMember();
        if (selected == null) { UITheme.showError(this, "Select a member to edit."); return; }
        showMemberDialog(selected);
    }

    private void deleteSelectedMember() {
        Member selected = selectedMember();
        if (selected == null) { UITheme.showError(this, "Select a member to delete."); return; }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete '" + selected.getName() + "'? Members with circulation history cannot be deleted.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            if (memberDAO.deleteMember(selected.getId(), currentUser)) refresh();
            else UITheme.showError(this, "Member was not deleted. They may have transaction history.");
        }
    }

    private Member selectedMember() {
        if (table == null || table.getSelectedRow() < 0) return null;
        int row = table.convertRowIndexToModel(table.getSelectedRow());
        return visibleMembers.get((Integer) tableModel.getValueAt(row, 0));
    }

    private void showMemberDialog(Member existing) {
        JDialog dlg = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                existing == null ? "Register Member" : "Edit Member", true);
        dlg.setSize(440, 420);
        dlg.setLocationRelativeTo(this);
        dlg.setResizable(false);

        JPanel panel = new JPanel();
        panel.setBackground(UITheme.BG_PANEL);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(28, 32, 28, 32));

        JLabel head = UITheme.label(existing == null ? "👤  Register New Member" : "👤  Edit Member",
                UITheme.FONT_HEADING, UITheme.ACCENT);
        head.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(head);
        panel.add(Box.createVerticalStrut(20));

        JTextField fName    = field(panel, "Full Name *");
        JTextField fEmail   = field(panel, "Email");
        JTextField fPhone   = field(panel, "Phone");
        JTextField fAddress = field(panel, "Address");

        if (existing != null) {
            fName.setText(existing.getName());
            fEmail.setText(existing.getEmail() == null ? "" : existing.getEmail());
            fPhone.setText(existing.getPhone() == null ? "" : existing.getPhone());
            fAddress.setText(existing.getAddress() == null ? "" : existing.getAddress());
        }

        panel.add(Box.createVerticalStrut(20));
        JButton btnSave = UITheme.primaryButton(existing == null ? "  Register  " : "  Save Changes  ");
        btnSave.setAlignmentX(CENTER_ALIGNMENT);

        btnSave.addActionListener(e -> {
            String name = fName.getText().trim();
            if (name.isEmpty()) { UITheme.showError(dlg, "Name is required."); return; }
            String email = fEmail.getText().trim();
            if (!email.isEmpty() && !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                UITheme.showError(dlg, "Enter a valid email address."); return;
            }
            Member m = new Member();
            if (existing != null) m.setId(existing.getId());
            m.setName(name);
            m.setEmail(fEmail.getText().trim());
            m.setPhone(fPhone.getText().trim());
            m.setAddress(fAddress.getText().trim());
            boolean saved = existing == null ? memberDAO.addMember(m, currentUser)
                    : memberDAO.updateMember(m, currentUser);
            if (saved) {
                UITheme.showSuccess(dlg, existing == null ? "Member registered successfully!" : "Member updated successfully!");
                dlg.dispose(); refresh();
            } else {
                UITheme.showError(dlg, "Member could not be saved. Email may already be registered.");
            }
        });

        panel.add(btnSave);
        dlg.setContentPane(panel);
        dlg.setVisible(true);
    }

    private JTextField field(JPanel panel, String labelText) {
        JLabel lbl = UITheme.label(labelText, UITheme.FONT_SMALL, UITheme.TEXT_MUTED);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(4));
        JTextField tf = UITheme.textField();
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        tf.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(tf);
        panel.add(Box.createVerticalStrut(10));
        return tf;
    }
}
