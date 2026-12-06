package com.library.ui.panels;

import com.library.dao.BookDAO;
import com.library.dao.MemberDAO;
import com.library.dao.TransactionDAO;
import com.library.model.User;
import com.library.util.UITheme;
import com.library.util.AccessControl;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Dashboard home panel with stat cards.
 */
public class HomePanel extends JPanel {

    private final User           user;
    private final BookDAO        bookDAO        = new BookDAO();
    private final MemberDAO      memberDAO      = new MemberDAO();
    private final TransactionDAO txDAO;

    private JLabel lblTotalBooks, lblAvailable, lblIssued, lblMembers, lblOverdue;

    public HomePanel(User user) {
        this.user = user;
        this.txDAO = new TransactionDAO(user);
        setOpaque(false);
        setLayout(new BorderLayout(0, 24));
        build();
    }

    private void build() {
        // ── Header ────────────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = UITheme.label("Dashboard", UITheme.FONT_TITLE, UITheme.TEXT_PRIMARY);
        JLabel sub   = UITheme.label(
            "Welcome back, " + user.getFullName() + "  ·  "
            + LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")),
            UITheme.FONT_BODY, UITheme.TEXT_MUTED);
        JPanel hLeft = new JPanel();
        hLeft.setOpaque(false);
        hLeft.setLayout(new BoxLayout(hLeft, BoxLayout.Y_AXIS));
        hLeft.add(title);
        hLeft.add(Box.createVerticalStrut(4));
        hLeft.add(sub);
        header.add(hLeft, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        // ── Stat cards ────────────────────────────────────────────────────────
        boolean staff = AccessControl.canManageLibrary(user);
        JPanel cards = new JPanel(new GridLayout(1, staff ? 5 : 2, 16, 16));
        cards.setOpaque(false);

        lblTotalBooks = new JLabel("—");
        lblAvailable  = new JLabel("—");
        lblIssued     = new JLabel("—");
        lblMembers    = new JLabel("—");
        lblOverdue    = new JLabel("—");

        cards.add(statCard("📚", "Total Books",      lblTotalBooks, UITheme.ACCENT));
        cards.add(statCard("✅", "Available",         lblAvailable,  UITheme.SUCCESS));
        if (staff) {
            cards.add(statCard("📤", "Currently Issued",  lblIssued,     UITheme.WARNING));
            cards.add(statCard("👤", "Members",           lblMembers,    new Color(0x8B8FFF)));
            cards.add(statCard("⚠️", "Overdue",           lblOverdue,    UITheme.DANGER));
        }

        add(cards, BorderLayout.CENTER);

        // ── Quick actions ─────────────────────────────────────────────────────
        JPanel qa = buildQuickActions();
        add(qa, BorderLayout.SOUTH);

        refresh();
    }

    public void refresh() {
        int[] bookStats = bookDAO.getStats();
        lblTotalBooks.setText(String.valueOf(bookStats[0]));
        lblAvailable.setText(String.valueOf(bookStats[2]));
        if (AccessControl.canManageLibrary(user)) {
            lblIssued.setText(String.valueOf(txDAO.getIssuedCount()));
            lblMembers.setText(String.valueOf(memberDAO.getMemberCount(user)));
            lblOverdue.setText(String.valueOf(txDAO.getOverdueCount()));
        }
    }

    private JPanel statCard(String icon, String label, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.BG_CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                // top accent bar
                g2.setColor(accent);
                g2.fillRoundRect(0, 0, getWidth(), 4, 4, 4);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel icoLabel = new JLabel(icon);
        icoLabel.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 28));
        icoLabel.setAlignmentX(LEFT_ALIGNMENT);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 36));
        valueLabel.setForeground(accent);
        valueLabel.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lbl = UITheme.label(label, UITheme.FONT_SMALL, UITheme.TEXT_MUTED);
        lbl.setAlignmentX(LEFT_ALIGNMENT);

        card.add(icoLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(lbl);
        return card;
    }

    private JPanel buildQuickActions() {
        JPanel outer = new JPanel();
        outer.setOpaque(false);
        outer.setLayout(new BoxLayout(outer, BoxLayout.Y_AXIS));

        JLabel heading = UITheme.label("Quick Info", UITheme.FONT_HEADING, UITheme.TEXT_PRIMARY);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        outer.add(heading);
        outer.add(Box.createVerticalStrut(12));

        JPanel infoRow = new JPanel(new GridLayout(1, 2, 16, 16));
        infoRow.setOpaque(false);
        infoRow.setAlignmentX(LEFT_ALIGNMENT);

        // System info card
        JPanel sysCard = UITheme.card();
        sysCard.setLayout(new BoxLayout(sysCard, BoxLayout.Y_AXIS));
        JLabel sysTitle = UITheme.label("ℹ️  System Info", UITheme.FONT_HEADING, UITheme.TEXT_PRIMARY);
        sysTitle.setAlignmentX(LEFT_ALIGNMENT);
        sysCard.add(sysTitle);
        sysCard.add(Box.createVerticalStrut(12));
        sysCard.add(infoRow("Logged in as:", user.getUsername() + " (" + user.getRole() + ")"));
        sysCard.add(Box.createVerticalStrut(6));
        sysCard.add(infoRow("Fine rate:", "Rs. " + String.format("%.0f", com.library.model.Transaction.FINE_PER_DAY) + " / overdue day"));
        sysCard.add(Box.createVerticalStrut(6));
        sysCard.add(infoRow("Loan period:", "14 days (default)"));
        sysCard.add(Box.createVerticalStrut(6));
        sysCard.add(infoRow("Storage:", "MySQL"));

        // Tips card
        JPanel tipsCard = UITheme.card();
        tipsCard.setLayout(new BoxLayout(tipsCard, BoxLayout.Y_AXIS));
        JLabel tipsTitle = UITheme.label("💡  How to use", UITheme.FONT_HEADING, UITheme.TEXT_PRIMARY);
        tipsTitle.setAlignmentX(LEFT_ALIGNMENT);
        tipsCard.add(tipsTitle);
        tipsCard.add(Box.createVerticalStrut(12));
        String[] tips = AccessControl.canManageLibrary(user)
                ? new String[]{"📚 Books → Add, update, and search catalogue",
                    "👤 Members → Register and update members",
                    "📤 Issue Book → Lend a book to a member",
                    "📥 Return Book → Process returns & calculate fines"}
                : new String[]{"📚 Books → Browse and search the catalogue"};
        for (String tip : tips) {
            JLabel t = UITheme.label(tip, UITheme.FONT_BODY, UITheme.TEXT_MUTED);
            t.setAlignmentX(LEFT_ALIGNMENT);
            tipsCard.add(t);
            tipsCard.add(Box.createVerticalStrut(6));
        }

        infoRow.add(sysCard);
        infoRow.add(tipsCard);
        outer.add(infoRow);
        return outer;
    }

    private JPanel infoRow(String key, String value) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        JLabel k = UITheme.label(key + "  ", UITheme.FONT_BODY, UITheme.TEXT_MUTED);
        JLabel v = UITheme.label(value, UITheme.FONT_BODY, UITheme.ACCENT);
        row.add(k); row.add(v);
        return row;
    }
}
