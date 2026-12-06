package com.library.ui;

import com.library.dao.UserDAO;
import com.library.model.User;
import com.library.util.UITheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;

/**
 * Beautiful login screen — dark navy with animated teal accent.
 */
public class LoginFrame extends JFrame {

    private final JTextField     txtUser;
    private final JPasswordField txtPass;
    private final JLabel         lblStatus;
    private final JButton        btnLogin;
    private final UserDAO        userDAO = new UserDAO();

    public LoginFrame() {
        setTitle("Library MS — Sign In");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        setUndecorated(true);

        // ── Root panel with custom background ─────────────────────────────────
        JPanel root = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // gradient background
                GradientPaint gp = new GradientPaint(0, 0, UITheme.BG_DARK,
                        getWidth(), getHeight(), new Color(0x0A2540));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                // decorative circles
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.06f));
                g2.setColor(UITheme.ACCENT);
                g2.fillOval(-80, -80, 300, 300);
                g2.fillOval(getWidth()-150, getHeight()-150, 300, 300);
                g2.dispose();
            }
        };
        root.setPreferredSize(new Dimension(920, 560));

        // ── Card ──────────────────────────────────────────────────────────────
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.BG_PANEL);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                // left accent strip
                g2.setColor(UITheme.ACCENT);
                g2.fillRoundRect(0, 0, 6, getHeight(), 6, 6);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(400, 440));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 44, 40, 44));

        // ── Close button (the window is undecorated, so it needs its own) ─────
        JButton btnClose = new JButton("✕");
        btnClose.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnClose.setForeground(UITheme.TEXT_MUTED);
        btnClose.setContentAreaFilled(false);
        btnClose.setBorderPainted(false);
        btnClose.setFocusPainted(false);
        btnClose.setToolTipText("Close");
        btnClose.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnClose.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btnClose.setForeground(UITheme.DANGER); }
            @Override public void mouseExited(MouseEvent e)  { btnClose.setForeground(UITheme.TEXT_MUTED); }
        });
        btnClose.addActionListener(e -> dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING)));
        JPanel closeRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        closeRow.setOpaque(false);
        closeRow.setAlignmentX(CENTER_ALIGNMENT);
        closeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        closeRow.add(btnClose);

        // ── Logo / icon ───────────────────────────────────────────────────────
        JLabel ico = new JLabel("📚") {
            @Override public Dimension getPreferredSize() { return new Dimension(60, 60); }
        };
        ico.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 42));
        ico.setAlignmentX(CENTER_ALIGNMENT);

        JLabel appName = UITheme.label("Library MS", UITheme.FONT_TITLE, UITheme.TEXT_PRIMARY);
        appName.setAlignmentX(CENTER_ALIGNMENT);

        JLabel tagline = UITheme.label("Sign in to continue", UITheme.FONT_BODY, UITheme.TEXT_MUTED);
        tagline.setAlignmentX(CENTER_ALIGNMENT);

        // ── Fields ────────────────────────────────────────────────────────────
        JLabel lUser = UITheme.label("USERNAME", UITheme.FONT_SMALL, UITheme.TEXT_MUTED);
        lUser.setAlignmentX(LEFT_ALIGNMENT);

        txtUser = UITheme.textField();
        txtUser.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        txtUser.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lPass = UITheme.label("PASSWORD", UITheme.FONT_SMALL, UITheme.TEXT_MUTED);
        lPass.setAlignmentX(LEFT_ALIGNMENT);

        txtPass = UITheme.passwordField();
        txtPass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        txtPass.setAlignmentX(LEFT_ALIGNMENT);

        lblStatus = UITheme.label("", UITheme.FONT_SMALL, UITheme.DANGER);
        lblStatus.setAlignmentX(CENTER_ALIGNMENT);
        lblStatus.setHorizontalAlignment(SwingConstants.CENTER);
        lblStatus.setMinimumSize(new Dimension(0, 32));
        lblStatus.setPreferredSize(new Dimension(312, 32));
        lblStatus.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        btnLogin = UITheme.primaryButton("  Sign In  →  ");
        btnLogin.setAlignmentX(CENTER_ALIGNMENT);
        btnLogin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btnLogin.setFont(new Font("Segoe UI", Font.BOLD, 14));

        JLabel hint = UITheme.label("First setup: run --create-admin from a terminal",
                UITheme.FONT_SMALL, UITheme.TEXT_MUTED);
        hint.setAlignmentX(CENTER_ALIGNMENT);

        // ── Assemble card ─────────────────────────────────────────────────────
        // The labels and fields are left-aligned inside their own panel. Mixing left- and
        // center-aligned components directly in one BoxLayout shifts them sideways.
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setAlignmentX(CENTER_ALIGNMENT);
        form.add(lUser);
        form.add(Box.createVerticalStrut(6));
        form.add(txtUser);
        form.add(Box.createVerticalStrut(16));
        form.add(lPass);
        form.add(Box.createVerticalStrut(6));
        form.add(txtPass);
        form.setMaximumSize(new Dimension(Integer.MAX_VALUE, form.getPreferredSize().height));

        // ── Assemble card ─────────────────────────────────────────────────────
        card.add(closeRow);
        card.add(ico);
        card.add(Box.createVerticalStrut(10));
        card.add(appName);
        card.add(Box.createVerticalStrut(4));
        card.add(tagline);
        card.add(Box.createVerticalStrut(26));
        card.add(form);
        card.add(Box.createVerticalStrut(8));
        card.add(lblStatus);
        card.add(Box.createVerticalStrut(10));
        card.add(btnLogin);
        card.add(Box.createVerticalStrut(16));
        card.add(hint);

        // ── Left panel (branding) ─────────────────────────────────────────────
        JPanel brandPanel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, new Color(0x00C9A7, false),
                        getWidth(), getHeight(), new Color(0x004D3E, false));
                g2.setPaint(gp);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                // decorative pattern
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.10f));
                g2.setColor(Color.WHITE);
                for (int y = 0; y < getHeight(); y += 30) {
                    for (int x = 0; x < getWidth(); x += 30) {
                        g2.fillOval(x, y, 6, 6);
                    }
                }
                g2.dispose();
            }
        };
        brandPanel.setOpaque(false);
        brandPanel.setPreferredSize(new Dimension(360, 440));
        brandPanel.setLayout(new GridBagLayout());

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));

        JLabel bIcon = new JLabel("🏛️");
        bIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 56));
        bIcon.setAlignmentX(CENTER_ALIGNMENT);

        JLabel bTitle = new JLabel("<html><center>Smart Library<br>Management</center></html>");
        bTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        bTitle.setForeground(Color.WHITE);
        bTitle.setAlignmentX(CENTER_ALIGNMENT);

        JLabel bSub = new JLabel("<html><center>Books · Members<br>Issues · Returns · Fines</center></html>");
        bSub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        bSub.setForeground(new Color(0xCCF7F0));
        bSub.setAlignmentX(CENTER_ALIGNMENT);

        brandText.add(bIcon);
        brandText.add(Box.createVerticalStrut(16));
        brandText.add(bTitle);
        brandText.add(Box.createVerticalStrut(10));
        brandText.add(bSub);
        brandPanel.add(brandText);

        // ── Outer shell ───────────────────────────────────────────────────────
        JPanel shell = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UITheme.BG_PANEL);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
                g2.dispose();
            }
        };
        shell.setOpaque(false);
        shell.setLayout(new GridLayout(1, 2, 0, 0));
        shell.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        shell.add(brandPanel);
        shell.add(card);

        root.add(shell);
        setContentPane(root);

        // ── Actions ───────────────────────────────────────────────────────────
        ActionListener loginAction = e -> doLogin();
        btnLogin.addActionListener(loginAction);
        txtPass.addActionListener(loginAction);
        txtUser.addActionListener(e -> txtPass.requestFocus());

        // Draggable window
        Point[] drag = {null};
        root.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) { drag[0] = e.getPoint(); }
        });
        root.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseDragged(MouseEvent e) {
                if (drag[0] != null) {
                    Point loc = getLocation();
                    setLocation(loc.x + e.getX() - drag[0].x, loc.y + e.getY() - drag[0].y);
                }
            }
        });

        pack();
        setLocationRelativeTo(null);
        setShape(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 24, 24));
    }

    private void doLogin() {
        String user = txtUser.getText().trim();
        char[] pass = txtPass.getPassword();
        if (user.isEmpty() || pass.length == 0) {
            Arrays.fill(pass, '\0');
            showStatus("⚠  Please enter username and password.", UITheme.DANGER);
            return;
        }

        // Query the database off the UI thread so the window never freezes.
        btnLogin.setEnabled(false);
        showStatus("Signing in…", UITheme.TEXT_MUTED);
        new SwingWorker<User, Void>() {
            @Override protected User doInBackground() throws SQLException {
                try {
                    return userDAO.authenticate(user, pass);
                } finally {
                    Arrays.fill(pass, '\0');
                }
            }

            @Override protected void done() {
                btnLogin.setEnabled(true);
                try {
                    onLoginResult(get());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    System.err.println("Sign-in failed: " + cause.getMessage());
                    String msg = cause.getMessage() != null && cause.getMessage().startsWith("Missing required environment")
                            ? cause.getMessage()
                            : "Cannot reach the database. Check LIBRARY_DB_URL, LIBRARY_DB_USER and LIBRARY_DB_PASSWORD.";
                    showStatus("✘  " + msg, UITheme.DANGER);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void onLoginResult(User loggedIn) {
        if (loggedIn != null) {
            showStatus("✔  Welcome, " + loggedIn.getFullName(), UITheme.SUCCESS);
            Timer t = new Timer(600, e -> {
                dispose();
                new DashboardFrame(loggedIn).setVisible(true);
            });
            t.setRepeats(false);
            t.start();
        } else {
            showStatus("✘  Invalid username or password.", UITheme.DANGER);
            txtPass.setText("");
            txtPass.requestFocusInWindow();
        }
    }

    /** Shows a (possibly two-line) message under the password field. */
    private void showStatus(String text, Color color) {
        lblStatus.setForeground(color);
        lblStatus.setText("<html><div style='text-align:center'>" + escapeHtml(text) + "</div></html>");
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
