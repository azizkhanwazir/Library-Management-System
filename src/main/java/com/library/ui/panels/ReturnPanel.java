package com.library.ui.panels;

import com.library.dao.TransactionDAO;
import com.library.model.Transaction;
import com.library.model.User;
import com.library.util.UITheme;
import com.library.util.AccessControl;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Return a book — calculates overdue fine automatically.
 */
public class ReturnPanel extends JPanel {

    private final TransactionDAO txDAO;
    private final User currentUser;

    private DefaultTableModel tableModel;
    private JLabel            lblFine;
    private JButton           btnReturn;
    private JTable            table;

    // currently selected transaction, and the rows currently shown
    private Transaction selectedTx;
    private List<Transaction> activeTransactions = new java.util.ArrayList<>();

    public ReturnPanel(User currentUser) {
        AccessControl.requireLibraryStaff(currentUser);
        this.currentUser = currentUser;
        this.txDAO = new TransactionDAO(currentUser);
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        build();
    }

    private void build() {
        JLabel title = UITheme.label("📥  Return Book", UITheme.FONT_TITLE, UITheme.TEXT_PRIMARY);
        add(title, BorderLayout.NORTH);

        // ── Table of issued books ──────────────────────────────────────────────
        String[] cols = {"Txn #", "Member", "Book Title", "Issue Date", "Due Date", "Overdue Days", "Estimated Fine"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UITheme.styleTable(table);

        int[] widths = {60, 180, 220, 100, 100, 100, 120};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        // Overdue highlight renderer
        table.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                    boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, focus, row, col);
                int overdueDays = Integer.parseInt(t.getValueAt(row, 5).toString());
                if (!sel) {
                    if (overdueDays > 0) {
                        setBackground(new Color(UITheme.DANGER.getRed(),
                                UITheme.DANGER.getGreen(), UITheme.DANGER.getBlue(), 40));
                        setForeground(col == 5 || col == 6 ? UITheme.DANGER : UITheme.TEXT_PRIMARY);
                    } else {
                        setBackground(row % 2 == 0 ? UITheme.BG_CARD : UITheme.ROW_ALT);
                        setForeground(UITheme.TEXT_PRIMARY);
                    }
                }
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return this;
            }
        });

        // Row selection → update fine display
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                int row = table.getSelectedRow();
                int id   = Integer.parseInt(tableModel.getValueAt(row, 0).toString());
                selectedTx = findTx(id);
                if (selectedTx != null) {
                    long overdue = Math.max(0,
                        ChronoUnit.DAYS.between(selectedTx.getDueDate(), LocalDate.now()));
                    double fine = Transaction.calculateFine(selectedTx.getDueDate(), LocalDate.now());
                    lblFine.setText(overdue == 0
                        ? "No fine — returned on time ✅"
                        : "Overdue: " + overdue + " days  →  Fine: Rs. " + String.format("%.0f", fine));
                    lblFine.setForeground(overdue == 0 ? UITheme.SUCCESS : UITheme.DANGER);
                    btnReturn.setEnabled(true);
                }
            }
        });

        // ── Bottom action bar ──────────────────────────────────────────────────
        JPanel actionBar = new JPanel(new BorderLayout(16, 0));
        actionBar.setOpaque(false);
        actionBar.setBorder(new EmptyBorder(12, 0, 0, 0));

        lblFine   = UITheme.label("← Select a row to see fine calculation", UITheme.FONT_BODY, UITheme.TEXT_MUTED);
        btnReturn = UITheme.primaryButton("  📥  Process Return  ");
        btnReturn.setEnabled(false);
        btnReturn.addActionListener(e -> doReturn());

        JButton btnRefresh = UITheme.secondaryButton("↻ Refresh");
        btnRefresh.addActionListener(e -> refresh());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(btnRefresh);
        right.add(btnReturn);

        actionBar.add(lblFine, BorderLayout.WEST);
        actionBar.add(right,   BorderLayout.EAST);

        add(UITheme.scrollPane(table), BorderLayout.CENTER);
        add(actionBar,                 BorderLayout.SOUTH);

        refresh();
    }

    public void refresh() {
        selectedTx = null;
        btnReturn.setEnabled(false);
        lblFine.setText("← Select a row to see fine calculation");
        lblFine.setForeground(UITheme.TEXT_MUTED);

        List<Transaction> list = txDAO.getActiveTransactions();
        activeTransactions = list;
        tableModel.setRowCount(0);
        LocalDate today = LocalDate.now();
        for (Transaction tx : list) {
            long overdue = Math.max(0, ChronoUnit.DAYS.between(tx.getDueDate(), today));
            double fine  = Transaction.calculateFine(tx.getDueDate(), today);
            tableModel.addRow(new Object[]{
                tx.getId(), tx.getMemberName(), tx.getBookTitle(),
                tx.getIssueDate(), tx.getDueDate(), overdue,
                overdue == 0 ? "None" : "Rs. " + String.format("%.0f", fine)
            });
        }
    }

    private void doReturn() {
        if (selectedTx == null) return;
        LocalDate today   = LocalDate.now();
        long overdue      = Math.max(0, ChronoUnit.DAYS.between(selectedTx.getDueDate(), today));
        double fine       = Transaction.calculateFine(selectedTx.getDueDate(), today);

        String msg = "<html>Returning: <b>" + selectedTx.getBookTitle() + "</b>"
                   + "<br>Member: " + selectedTx.getMemberName()
                   + (overdue > 0 ? "<br><font color='red'>Fine: Rs. " + String.format("%.0f", fine)
                                   + " (" + overdue + " overdue days)</font>" : "<br>No fine.")
                   + "</html>";

        int ok = JOptionPane.showConfirmDialog(this, msg, "Confirm Return", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;

        if (txDAO.returnBook(selectedTx.getId(), today, currentUser)) {
            String successMsg = overdue > 0
                ? "Book returned. Fine collected: Rs. " + String.format("%.0f", fine)
                : "Book returned on time. No fine.";
            UITheme.showSuccess(this, successMsg);
            refresh();
        } else {
            UITheme.showError(this, "Could not process return. It may already be returned or inventory needs review.");
        }
    }

    private Transaction findTx(int id) {
        for (Transaction tx : activeTransactions) {
            if (tx.getId() == id) return tx;
        }
        return null;
    }
}
