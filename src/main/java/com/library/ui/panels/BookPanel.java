package com.library.ui.panels;

import com.library.dao.BookDAO;
import com.library.model.Book;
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

public class BookPanel extends JPanel {

    private final BookDAO bookDAO = new BookDAO();
    private final User currentUser;
    private DefaultTableModel tableModel;
    private JTextField searchField;
    private JCheckBox cbAvailableOnly;
    private JTable table;
    private final Map<Integer, Book> visibleBooks = new HashMap<>();

    public BookPanel(User currentUser) {
        this.currentUser = currentUser;
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        build();
    }

    private void build() {
        // ── Header ────────────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);

        JLabel title = UITheme.label("📚  Book Management", UITheme.FONT_TITLE, UITheme.TEXT_PRIMARY);
        header.add(title, BorderLayout.WEST);

        if (AccessControl.canManageLibrary(currentUser)) {
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            actions.setOpaque(false);
            JButton btnEdit = UITheme.secondaryButton("Edit");
            JButton btnDelete = UITheme.dangerButton("Delete");
            JButton btnAdd = UITheme.primaryButton("＋  Add Book");
            btnEdit.addActionListener(e -> showEditDialog());
            btnDelete.addActionListener(e -> deleteSelectedBook());
            btnAdd.addActionListener(e -> showAddDialog());
            actions.add(btnEdit);
            actions.add(btnDelete);
            actions.add(btnAdd);
            header.add(actions, BorderLayout.EAST);
        }

        // ── Search bar ────────────────────────────────────────────────────────
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchRow.setOpaque(false);

        searchField = UITheme.textField();
        searchField.setPreferredSize(new Dimension(280, 36));
        searchField.putClientProperty("JTextField.placeholderText", "Search by title, author, ISBN…");

        JButton btnSearch = UITheme.secondaryButton("🔍 Search");
        cbAvailableOnly   = new JCheckBox("Available only");
        cbAvailableOnly.setOpaque(false);
        cbAvailableOnly.setForeground(UITheme.TEXT_MUTED);
        cbAvailableOnly.setFont(UITheme.FONT_BODY);

        btnSearch.addActionListener(e -> refresh());
        cbAvailableOnly.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh());

        searchRow.add(UITheme.label("Filter:", UITheme.FONT_BODY, UITheme.TEXT_MUTED));
        searchRow.add(searchField);
        searchRow.add(btnSearch);
        searchRow.add(cbAvailableOnly);

        // ── Table ─────────────────────────────────────────────────────────────
        String[] cols = {"ID", "Title", "Author", "ISBN", "Category", "Publisher", "Year",
                         "Total Copies", "Available"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        UITheme.styleTable(table);

        // Column widths
        int[] widths = {40, 220, 160, 130, 100, 140, 60, 110, 80};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        // Color-code available column
        table.getColumnModel().getColumn(8).setCellRenderer(
            new javax.swing.table.DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable t, Object val,
                        boolean sel, boolean focus, int row, int col) {
                    super.getTableCellRendererComponent(t, val, sel, focus, row, col);
                    int avail = Integer.parseInt(val.toString());
                    if (!sel) setForeground(avail == 0 ? UITheme.DANGER : UITheme.SUCCESS);
                    setBorder(new EmptyBorder(0, 10, 0, 10));
                    return this;
                }
            });

        JScrollPane sp = UITheme.scrollPane(table);

        // ── Assemble: header + search row on top, table fills the rest ────────
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(header,    BorderLayout.NORTH);
        top.add(searchRow, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(sp,  BorderLayout.CENTER);

        refresh();
    }

    public void refresh() {
        String kw = searchField != null ? searchField.getText().trim() : "";
        boolean availOnly = cbAvailableOnly != null && cbAvailableOnly.isSelected();
        List<Book> books = bookDAO.search(kw, availOnly);
        visibleBooks.clear();
        tableModel.setRowCount(0);
        for (Book b : books) {
            visibleBooks.put(b.getId(), b);
            tableModel.addRow(new Object[]{
                b.getId(), b.getTitle(), b.getAuthor(), b.getIsbn(),
                b.getCategory(), b.getPublisher(), b.getYear() == 0 ? "" : b.getYear(),
                b.getTotalCopies(), b.getAvailableCopies()
            });
        }
    }

    // ── Add Book dialog ───────────────────────────────────────────────────────

    private void showAddDialog() { showBookDialog(null); }

    private void showEditDialog() {
        Book selected = selectedBook();
        if (selected == null) { UITheme.showError(this, "Select a book to edit."); return; }
        showBookDialog(selected);
    }

    private void deleteSelectedBook() {
        Book selected = selectedBook();
        if (selected == null) { UITheme.showError(this, "Select a book to delete."); return; }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete '" + selected.getTitle() + "'? Books with circulation history cannot be deleted.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            if (bookDAO.deleteBook(selected.getId(), currentUser)) refresh();
            else UITheme.showError(this, "Book was not deleted. It may be referenced by transaction history.");
        }
    }

    private Book selectedBook() {
        if (table == null || table.getSelectedRow() < 0) return null;
        int row = table.convertRowIndexToModel(table.getSelectedRow());
        return visibleBooks.get((Integer) tableModel.getValueAt(row, 0));
    }

    private void showBookDialog(Book existing) {
        JDialog dlg = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                existing == null ? "Add New Book" : "Edit Book", true);
        dlg.setSize(480, 600);
        dlg.setLocationRelativeTo(this);
        dlg.setResizable(false);

        JPanel panel = new JPanel();
        panel.setBackground(UITheme.BG_PANEL);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(28, 32, 28, 32));

        JLabel head = UITheme.label(existing == null ? "📚  Add New Book" : "📚  Edit Book",
                UITheme.FONT_HEADING, UITheme.ACCENT);
        head.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(head);
        panel.add(Box.createVerticalStrut(20));

        JTextField fTitle     = field(panel, "Title *");
        JTextField fAuthor    = field(panel, "Author *");
        JTextField fIsbn      = field(panel, "ISBN");
        JTextField fCategory  = field(panel, "Category");
        JTextField fPublisher = field(panel, "Publisher");
        JTextField fYear      = field(panel, "Year");
        JTextField fCopies    = field(panel, "Total Copies *");

        if (existing != null) {
            fTitle.setText(existing.getTitle());
            fAuthor.setText(existing.getAuthor());
            fIsbn.setText(existing.getIsbn() == null ? "" : existing.getIsbn());
            fCategory.setText(existing.getCategory() == null ? "" : existing.getCategory());
            fPublisher.setText(existing.getPublisher() == null ? "" : existing.getPublisher());
            fYear.setText(existing.getYear() == 0 ? "" : String.valueOf(existing.getYear()));
            fCopies.setText(String.valueOf(existing.getTotalCopies()));
        }

        panel.add(Box.createVerticalStrut(20));
        JButton btnSave = UITheme.primaryButton("  Save Book  ");
        btnSave.setAlignmentX(CENTER_ALIGNMENT);

        btnSave.addActionListener(e -> {
            String title = fTitle.getText().trim();
            String author = fAuthor.getText().trim();
            String copiesStr = fCopies.getText().trim();
            if (title.isEmpty() || author.isEmpty() || copiesStr.isEmpty()) {
                UITheme.showError(dlg, "Title, Author, and Copies are required.");
                return;
            }
            int copies;
            try { copies = Integer.parseInt(copiesStr); }
            catch (NumberFormatException ex) {
                UITheme.showError(dlg, "Copies must be a number.");
                return;
            }
            if (copies <= 0) { UITheme.showError(dlg, "Total copies must be greater than zero."); return; }
            int year = 0;
            if (!fYear.getText().trim().isEmpty()) {
                try { year = Integer.parseInt(fYear.getText().trim()); }
                catch (NumberFormatException ex) { UITheme.showError(dlg, "Year must be a number."); return; }
            }
            if (year < 0) { UITheme.showError(dlg, "Year cannot be negative."); return; }
            Book b = new Book();
            if (existing != null) b.setId(existing.getId());
            b.setTitle(title); b.setAuthor(author);
            b.setIsbn(fIsbn.getText().trim());
            b.setCategory(fCategory.getText().trim());
            b.setPublisher(fPublisher.getText().trim());
            b.setYear(year); b.setTotalCopies(copies);
            boolean saved = existing == null ? bookDAO.addBook(b, currentUser) : bookDAO.updateBook(b, currentUser);
            if (saved) {
                UITheme.showSuccess(dlg, existing == null ? "Book added successfully!" : "Book updated successfully!");
                dlg.dispose();
                refresh();
            } else {
                UITheme.showError(dlg, existing == null
                        ? "Failed to add book. Check the copy count and whether the ISBN already exists."
                        : "Book was not updated. Check that the ISBN is not used by another book and that "
                          + "total copies is not below the number currently issued.");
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
