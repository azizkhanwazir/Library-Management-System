package com.library.ui;

import com.library.model.User;
import com.library.ui.panels.*;
import com.library.util.UITheme;
import com.library.util.AccessControl;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Main application window — sidebar navigation + content area.
 */
public class DashboardFrame extends JFrame {

    private final User            currentUser;
    private final JPanel          contentArea;
    private final CardLayout      cardLayout;

    // Panels (lazy-init)
    private HomePanel             homePanel;
    private BookPanel             bookPanel;
    private MemberPanel           memberPanel;
    private IssuePanel            issuePanel;
    private ReturnPanel           returnPanel;

    // Sidebar buttons
    private SidebarButton         activeBtn;

    public DashboardFrame(User user) {
        this.currentUser = user;
        setTitle("Library Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 680));
        setPreferredSize(new Dimension(1280, 760));

        // ── Root ─────────────────────────────────────────────────────────────
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.BG_DARK);

        // ── Content ───────────────────────────────────────────────────────────
        cardLayout  = new CardLayout();
        contentArea = new JPanel(cardLayout);
        contentArea.setBackground(UITheme.BG_DARK);
        contentArea.setBorder(new EmptyBorder(24, 24, 24, 24));
        
        // ── Sidebar ───────────────────────────────────────────────────────────
        JPanel sidebar = buildSidebar();

        homePanel   = new HomePanel(currentUser);
        bookPanel   = new BookPanel(currentUser);
        contentArea.add(homePanel,   "HOME");
        contentArea.add(bookPanel,   "BOOKS");
        if (AccessControl.canManageLibrary(currentUser)) {
            memberPanel = new MemberPanel(currentUser);
            issuePanel  = new IssuePanel(currentUser);
            returnPanel = new ReturnPanel(currentUser);
            contentArea.add(memberPanel, "MEMBERS");
            contentArea.add(issuePanel,  "ISSUE");
            contentArea.add(returnPanel, "RETURN");
        }

        root.add(sidebar,     BorderLayout.WEST);
        root.add(contentArea, BorderLayout.CENTER);
        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
    }

    // ── Sidebar construction ──────────────────────────────────────────────────

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(UITheme.BG_PANEL);
                g2.fillRect(0, 0, getWidth(), getHeight());
                // right edge shadow
                g2.setColor(UITheme.BORDER);
                g2.fillRect(getWidth()-1, 0, 1, getHeight());
                g2.dispose();
            }
        };
        sidebar.setPreferredSize(new Dimension(220, Integer.MAX_VALUE));
        sidebar.setLayout(new BorderLayout());
        sidebar.setOpaque(false);

        // Top: logo
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(28, 20, 20, 20));
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel logo = new JLabel("📚  Library MS");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 17));
        logo.setForeground(UITheme.ACCENT);
        logo.setAlignmentX(LEFT_ALIGNMENT);

        JLabel role = new JLabel(currentUser.getRole() + "  ·  " + currentUser.getFullName());
        role.setFont(UITheme.FONT_SMALL);
        role.setForeground(UITheme.TEXT_MUTED);
        role.setAlignmentX(LEFT_ALIGNMENT);

        top.add(logo);
        top.add(Box.createVerticalStrut(4));
        top.add(role);
        top.add(Box.createVerticalStrut(24));
        top.add(UITheme.separator());

        // Nav buttons
        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(new EmptyBorder(12, 10, 12, 10));

        SidebarButton btnHome    = navBtn("🏠", "Dashboard",  "HOME");
        SidebarButton btnBooks   = navBtn("📚", "Books",       "BOOKS");
        SidebarButton btnMembers = navBtn("👤", "Members",     "MEMBERS");
        SidebarButton btnIssue   = navBtn("📤", "Issue Book",  "ISSUE");
        SidebarButton btnReturn  = navBtn("📥", "Return Book", "RETURN");

        nav.add(btnHome);
        nav.add(Box.createVerticalStrut(4));
        nav.add(btnBooks);
        if (AccessControl.canManageLibrary(currentUser)) {
            nav.add(Box.createVerticalStrut(4));
            nav.add(btnMembers);
            nav.add(Box.createVerticalStrut(4));
            nav.add(btnIssue);
            nav.add(Box.createVerticalStrut(4));
            nav.add(btnReturn);
        }

        // Bottom: logout
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(8, 10, 20, 10));

        JButton logout = new JButton("🚪  Logout") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (getModel().isRollover()) {
                    g2.setColor(new Color(UITheme.DANGER.getRed(), UITheme.DANGER.getGreen(), UITheme.DANGER.getBlue(), 30));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logout.setFont(UITheme.FONT_BTN);
        logout.setForeground(UITheme.DANGER);
        logout.setContentAreaFilled(false);
        logout.setBorderPainted(false);
        logout.setFocusPainted(false);
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.setHorizontalAlignment(SwingConstants.LEFT);
        logout.addActionListener(e -> {
            int r = JOptionPane.showConfirmDialog(this, "Logout from Library MS?",
                    "Confirm Logout", JOptionPane.YES_NO_OPTION);
            if (r == JOptionPane.YES_OPTION) {
                dispose();
                new LoginFrame().setVisible(true);
            }
        });
        bottom.add(logout, BorderLayout.CENTER);

        sidebar.add(top,       BorderLayout.NORTH);
        sidebar.add(nav,       BorderLayout.CENTER);
        sidebar.add(bottom,    BorderLayout.SOUTH);

        // Select home by default
        selectPanel(btnHome, "HOME");
        return sidebar;
    }

    private SidebarButton navBtn(String icon, String label, String card) {
        SidebarButton btn = new SidebarButton(icon + "  " + label);
        btn.addActionListener(e -> selectPanel(btn, card));
        return btn;
    }

    private void selectPanel(SidebarButton btn, String card) {
        if (!"HOME".equals(card) && !"BOOKS".equals(card)
                && !AccessControl.canManageLibrary(currentUser)) return;
        if (activeBtn != null) activeBtn.setActive(false);
        activeBtn = btn;
        btn.setActive(true);
        // refresh data when switching
        if ("HOME".equals(card) && homePanel != null)       homePanel.refresh();
        if ("ISSUE".equals(card) && issuePanel != null)     issuePanel.refresh();
        if ("RETURN".equals(card) && returnPanel != null)   returnPanel.refresh();
        if ("BOOKS".equals(card) && bookPanel != null)      bookPanel.refresh();
        if ("MEMBERS".equals(card) && memberPanel != null)  memberPanel.refresh();
        cardLayout.show(contentArea, card);
    }

    // ── Inner: sidebar button ─────────────────────────────────────────────────

    static class SidebarButton extends JButton {
        private boolean active;

        SidebarButton(String text) {
            super(text);
            setFont(UITheme.FONT_BTN);
            setForeground(UITheme.TEXT_MUTED);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setHorizontalAlignment(SwingConstants.LEFT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            setPreferredSize(new Dimension(200, 44));
            setBorder(new EmptyBorder(0, 12, 0, 12));
        }

        void setActive(boolean a) {
            this.active = a;
            setForeground(a ? UITheme.ACCENT : UITheme.TEXT_MUTED);
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (active) {
                g2.setColor(new Color(UITheme.ACCENT.getRed(), UITheme.ACCENT.getGreen(),
                        UITheme.ACCENT.getBlue(), 25));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                // left indicator
                g2.setColor(UITheme.ACCENT);
                g2.fillRoundRect(0, 8, 4, getHeight()-16, 4, 4);
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(UITheme.TEXT_MUTED.getRed(), UITheme.TEXT_MUTED.getGreen(),
                        UITheme.TEXT_MUTED.getBlue(), 15));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
