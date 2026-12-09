package io.github.lucasbp.datagriptoolkit.ui;

import io.github.lucasbp.datagriptoolkit.mysql.SqlExecutor;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;

final class ServerOverviewView extends JPanel {
    private final JLabel host = label("Server overview", 26, true);
    private final JLabel version = label("Connection details and server activity", 13, false);
    private final JLabel state = label("Not checked", 12, true);
    private final JLabel checked = label("Refresh to verify availability", 12, false);
    private final JPanel metrics = new JPanel(new GridLayout(1, 4, 12, 0));
    private final JPanel details = new JPanel(new GridLayout(0, 2, 12, 12));
    private final JLabel notice = label(" ", 12, false);
    private final JProgressBar progress = new JProgressBar();

    ServerOverviewView() {
        super(new BorderLayout(0, 18));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        var hero = new JPanel(new BorderLayout(18, 0));
        var glyph = new JLabel(new ServerGlyph());
        hero.add(glyph, BorderLayout.WEST);
        var identity = new JPanel(new GridLayout(2, 1, 0, 5));
        identity.add(host);
        identity.add(version);
        hero.add(identity, BorderLayout.CENTER);
        var health = new JPanel(new GridLayout(2, 1, 0, 5));
        health.add(state);
        health.add(checked);
        hero.add(health, BorderLayout.EAST);
        progress.setIndeterminate(true);
        progress.setPreferredSize(new Dimension(100, 3));
        progress.setVisible(false);
        var top = new JPanel(new BorderLayout(0, 16));
        top.add(hero, BorderLayout.CENTER);
        top.add(progress, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        var body = new JPanel(new BorderLayout(0, 18));
        metrics.setOpaque(false);
        details.setOpaque(false);
        body.add(metrics, BorderLayout.NORTH);
        body.add(details, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);
        add(notice, BorderLayout.SOUTH);
        display(new SqlExecutor.QueryResult(java.util.List.of(), java.util.List.of()));
    }

    void loading() {
        state.setText("●  Checking connection…");
        state.setForeground(accent());
        progress.setVisible(true);
    }

    void failed() {
        failed("Could not refresh server information. Check the connection and refresh again.");
    }

    void failed(String message) {
        progress.setVisible(false);
        state.setText("●  Connection unavailable");
        state.setForeground(new Color(210, 100, 90));
        notice.setText(message);
    }

    void canceled() {
        progress.setVisible(false);
        state.setText("●  Refresh canceled");
        state.setForeground(muted());
        notice.setText("Refresh canceled. Previously loaded values and their timestamp are unchanged.");
    }

    void display(SqlExecutor.QueryResult result) {
        var data = new LinkedHashMap<String, String>();
        for (var row : result.rows()) if (row.size() >= 2 && row.getFirst() != null) data.put(row.getFirst(), row.get(1));
        boolean available = !data.isEmpty();
        host.setText(value(data, "server hostname", "Server overview"));
        version.setText(available ? "MySQL " + value(data, "version", "--") + "  ·  " + value(data, "edition", "Server") : "Connection details and server activity");
        state.setText(available ? "●  Connection verified" : "●  Not checked");
        state.setForeground(available ? new Color(75, 165, 110) : muted());
        if (available) checked.setText("Checked " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")));
        progress.setVisible(false);
        metrics.removeAll();
        metrics.add(metric("UPTIME", uptime(data.get("uptime")), "Since the server last started"));
        String connections = value(data, "threads connected", "--");
        metrics.add(metric("CONNECTIONS", connections, "Limit " + value(data, "max connections", "--") + " · peak " + value(data, "max used connections", "--")));
        metrics.add(metric("RUNNING QUERIES", value(data, "threads running", "--"), "Threads active at the last check"));
        String readOnly = data.get("read only");
        metrics.add(metric("SERVER MODE", readOnly == null ? "--" : java.util.Set.of("1", "ON", "YES").contains(readOnly.toUpperCase(java.util.Locale.ROOT)) ? "Read-only" : "Read / write", "Server setting at the last check"));
        details.removeAll();
        details.add(group("Server identity", data, new String[][]{{"Version", "version"}, {"Edition", "edition"}, {"Platform", "version compile os"}, {"Architecture", "version compile machine"}, {"Port", "server port"}}));
        details.add(group("Current session", data, new String[][]{{"Account", "authenticated account"}, {"Schema", "current schema"}, {"Connection ID", "connection id"}, {"Autocommit", "autocommit"}, {"Isolation", data.containsKey("transaction isolation") ? "transaction isolation" : "tx isolation"}}));
        details.add(group("Configuration", data, new String[][]{{"Character set", "character set server"}, {"Collation", "collation server"}, {"Time zone", "time zone"}, {"System time zone", "system time zone"}, {"SQL mode", "sql mode"}}));
        details.add(group("Activity totals", data, new String[][]{{"Queries", "questions"}, {"Connections", "connections"}, {"Slow queries", "slow queries"}, {"Bytes received", "bytes received"}, {"Bytes sent", "bytes sent"}}));
        notice.setText(data.keySet().stream().anyMatch(key -> key.endsWith(" status")) ? "Some metrics are unavailable with this connection. Core server details are still shown." : "Values reflect the last refresh. Select Refresh to check the server again.");
        revalidate();
        repaint();
    }

    private static JPanel metric(String title, String value, String hint) {
        var content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        var heading = label(title, 11, true);
        heading.setForeground(muted());
        var number = label(value, 24, true);
        number.setForeground(accent());
        var description = label(hint, 11, false);
        description.setForeground(muted());
        content.add(heading, BorderLayout.NORTH);
        content.add(number, BorderLayout.CENTER);
        content.add(description, BorderLayout.SOUTH);
        outline(content);
        return content;
    }

    private static JPanel group(String title, Map<String, String> data, String[][] fields) {
        var rows = new JPanel(new GridBagLayout());
        int row = 0;
        for (var field : fields) {
            var constraints = new GridBagConstraints();
            constraints.gridx = 0;
            constraints.gridy = row++;
            constraints.anchor = GridBagConstraints.NORTHWEST;
            constraints.insets = new Insets(6, 0, 6, 16);
            var name = label(field[0], 12, false);
            name.setForeground(muted());
            rows.add(name, constraints);
            constraints.gridx = 1;
            constraints.weightx = 1;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.insets = new Insets(6, 0, 6, 0);
            var text = new JTextArea(value(data, field[1], "--"));
            text.setEditable(false);
            text.setOpaque(false);
            text.setFont(UIManager.getFont("Label.font"));
            text.setLineWrap(true);
            text.setWrapStyleWord(true);
            text.setRows(field[1].equals("sql mode") ? 2 : 1);
            text.setMinimumSize(new Dimension(0, 18));
            text.setToolTipText(value(data, field[1], "Not available"));
            rows.add(text, constraints);
        }
        return Forms.section(title, "", rows);
    }

    private static void outline(JPanel panel) {
        var color = UIManager.getColor("Component.borderColor");
        if (color == null) color = muted();
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(color), panel.getBorder()));
    }

    private static JLabel label(String text, int size, boolean bold) {
        var label = new JLabel(text);
        label.putClientProperty("html.disable", Boolean.TRUE);
        label.setFont(label.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size));
        return label;
    }

    private static String value(Map<String, String> data, String key, String fallback) {
        String value = data.get(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String uptime(String seconds) {
        try {
            long value = Long.parseLong(seconds);
            return value / 86400 > 0 ? value / 86400 + "d " + value / 3600 % 24 + "h" : value / 3600 + "h " + value / 60 % 60 + "m";
        } catch (RuntimeException ignored) { return "--"; }
    }

    private static Color muted() { return Forms.secondaryForeground(); }
    private static Color accent() { var color = UIManager.getColor("Component.focusColor"); return color == null ? new Color(75, 130, 215) : color; }

    private static final class ServerGlyph implements Icon {
        public int getIconWidth() { return 56; }
        public int getIconHeight() { return 56; }
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            var g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(accent());
            g.setStroke(new BasicStroke(2));
            for (int i = 0; i < 3; i++) {
                g.drawRoundRect(x + 3, y + 4 + i * 17, 46, 12, 5, 5);
                g.fillOval(x + 9, y + 8 + i * 17, 4, 4);
                g.drawLine(x + 31, y + 10 + i * 17, x + 42, y + 10 + i * 17);
            }
            g.dispose();
        }
    }
}
