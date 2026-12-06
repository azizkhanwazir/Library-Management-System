package com.library.ui.panels;

import com.library.dao.BookDAO;
import com.library.dao.MemberDAO;
import com.library.dao.TransactionDAO;
import com.library.model.Book;
import com.library.model.Member;
import com.library.model.User;
import com.library.util.UITheme;
import com.library.util.AccessControl;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Issue a book to a member.
 */
public class IssuePanel extends JPanel {

    private final User           currentUser;
    private final BookDAO        bookDAO   = new BookDAO();
    private final MemberDAO      memberDAO = new MemberDAO();
    private final TransactionDAO txDAO;

    // form
    private JComboBox<Member> cbMember;
    private JComboBox<Book>   cbBook;
    private JLabel            lblIssueDate, lblDueDate;
    private JSpinner          spinDays;

    // table
    private DefaultTableModel tableModel;

    public IssuePanel(User user) {
        AccessControl.requireLibraryStaff(user);
        this.currentUser = user;
        this.txDAO = new TransactionDAO(user);
        setOpaque(false);
        setLayout(new BorderLayout(0, 20));
        build();
    }

    private void build() {
        // ── Page title ────────────────────────────────────────────────────────
        JLabel title = UITheme.label("📤  Issue Book", UITheme.FONT_TITLE, UITheme.TEXT_PRIMARY);

        // ── Issue form card ────────────────────────────────────────────────────
        JPanel formCard = UITheme.card();
        formCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill   = GridBagConstraints.HORIZONTAL;

        // Row 0: labels
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        formCard.add(UITheme.label("SELECT MEMBER", UITheme.FONT_SMALL, UITheme.TEXT_MUTED), gbc);
        gbc.gridx = 1;
        formCard.add(UITheme.label("SELECT BOOK", UITheme.FONT_SMALL, UITheme.TEXT_MUTED), gbc);
        gbc.gridx = 2;
        formCard.add(UITheme.label("LOAN DAYS", UITheme.FONT_SMALL, UITheme.TEXT_MUTED), gbc);
        gbc.gridx = 3;
        formCard.add(UITheme.label("ISSUE DATE", UITheme.FONT_SMALL, UITheme.TEXT_MUTED), gbc);
        gbc.gridx = 4;
        formCard.add(UITheme.label("DUE DATE", UITheme.FONT_SMALL, UITheme.TEXT_MUTED), gbc);

        // Row 1: inputs
        cbMember = new JComboBox<>();
        cbMember.setFont(UITheme.FONT_BODY);
        cbMember.setBackground(UITheme.BG_INPUT);
        cbMember.setForeground(UITheme.TEXT_PRIMARY);
        cbMember.setPreferredSize(new Dimension(200, 36));

        cbBook = new JComboBox<>();
        cbBook.setFont(UITheme.FONT_BODY);
        cbBook.setBackground(UITheme.BG_INPUT);
        cbBook.setForeground(UITheme.TEXT_PRIMARY);
        cbBook.setPreferredSize(new Dimension(220, 36));

        spinDays = new JSpinner(new SpinnerNumberModel(14, 1, 90, 1));
        spinDays.setFont(UITheme.FONT_BODY);
        spinDays.setPreferredSize(new Dimension(80, 36));

        lblIssueDate = UITheme.label(today(), UITheme.FONT_BODY, UITheme.ACCENT);
        lblDueDate   = UITheme.label(todayPlus(14), UITheme.FONT_BODY, UITheme.WARNING);

        spinDays.addChangeListener(e -> {
            int days = (int) spinDays.getValue();
            lblDueDate.setText(todayPlus(days));
        });

        gbc.gridy = 1;
        gbc.gridx = 0; gbc.weightx = 1; formCard.add(cbMember,     gbc);
        gbc.gridx = 1; gbc.weightx = 1; formCard.add(cbBook,       gbc);
        gbc.gridx = 2; gbc.weightx = 0; formCard.add(spinDays,     gbc);
        gbc.gridx = 3;                   formCard.add(lblIssueDate, gbc);
        gbc.gridx = 4;                   formCard.add(lblDueDate,   gbc);

        // Row 2: button
        gbc.gridy = 2; gbc.gridx = 0; gbc.gridwidth = 5;
        JButton btnIssue = UITheme.primaryButton("  📤  Issue Book  ");
        btnIssue.addActionListener(e -> doIssue());
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(btnIssue);
        formCard.add(btnRow, gbc);

        // ── Currently issued table ─────────────────────────────────────────────
        String[] cols = {"Txn #", "Member", "Book", "Issue Date", "Due Date", "Status"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(tableModel);
        UITheme.styleTable(table);
        int[] widths = {60, 180, 220, 100, 100, 90};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        // Overdue highlight
        table.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, focus, row, col);
                String dueStr = (String) t.getValueAt(row, 4);
                LocalDate due = LocalDate.parse(dueStr);
                if (!sel) {
                    if (due.isBefore(LocalDate.now())) {
                        setBackground(new Color(UITheme.DANGER.getRed(),
                                UITheme.DANGER.getGreen(), UITheme.DANGER.getBlue(), 40));
                        setForeground(UITheme.DANGER);
                    } else {
                        setBackground(row % 2 == 0 ? UITheme.BG_CARD : UITheme.ROW_ALT);
                        setForeground(UITheme.TEXT_PRIMARY);
                    }
                }
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return this;
            }
        });

        JLabel tableTitle = UITheme.label("Currently Issued Books", UITheme.FONT_HEADING, UITheme.TEXT_PRIMARY);

        // ── Assemble: title + form on top, issued-books table fills the rest ──
        JPanel topSec = new JPanel(new BorderLayout(0, 12));
        topSec.setOpaque(false);
        topSec.add(title, BorderLayout.NORTH);
        topSec.add(formCard, BorderLayout.CENTER);
        add(topSec, BorderLayout.NORTH);

        JPanel botSec = new JPanel(new BorderLayout(0, 8));
        botSec.setOpaque(false);
        botSec.add(tableTitle, BorderLayout.NORTH);
        botSec.add(UITheme.scrollPane(table), BorderLayout.CENTER);
        add(botSec, BorderLayout.CENTER);

        refresh();
    }

    public void refresh() {
        // Reload combos
        List<Member> members = memberDAO.getActiveMembers(currentUser);
        cbMember.removeAllItems();
        for (Member m : members) cbMember.addItem(m);

        List<Book> books = bookDAO.getAvailableBooks();
        cbBook.removeAllItems();
        for (Book b : books) cbBook.addItem(b);

        // Reload table
        tableModel.setRowCount(0);
        for (var tx : txDAO.getActiveTransactions()) {
            tableModel.addRow(new Object[]{
                tx.getId(), tx.getMemberName(), tx.getBookTitle(),
                tx.getIssueDate().toString(), tx.getDueDate().toString(), "ISSUED"
            });
        }
    }

    private void doIssue() {
        Member member = (Member) cbMember.getSelectedItem();
        Book   book   = (Book)   cbBook.getSelectedItem();
        if (member == null) { UITheme.showError(this, "No members available. Register a member first."); return; }
        if (book   == null) { UITheme.showError(this, "No available books. All copies may be issued."); return; }

        int days = (int) spinDays.getValue();
        LocalDate issueDate = LocalDate.now();
        LocalDate dueDate   = issueDate.plusDays(days);

        int confirm = JOptionPane.showConfirmDialog(this,
            "<html>Issue <b>" + book.getTitle() + "</b> to <b>" + member.getName() + "</b>?<br>"
            + "Due: " + dueDate + "</html>",
            "Confirm Issue", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        if (txDAO.issueBook(member.getId(), book.getId(), issueDate, dueDate, currentUser)) {
            UITheme.showSuccess(this, "Book issued successfully! Due: " + dueDate);
            refresh();
        } else {
            UITheme.showError(this, "Could not issue book. Check inventory, member status, and database connection.");
        }
    }

    private String today()          { return LocalDate.now().toString(); }
    private String todayPlus(int d) { return LocalDate.now().plusDays(d).toString(); }
}
