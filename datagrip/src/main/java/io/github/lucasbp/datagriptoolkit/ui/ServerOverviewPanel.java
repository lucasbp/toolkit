package io.github.lucasbp.datagriptoolkit.ui;

import io.github.lucasbp.datagriptoolkit.mysql.ServerMonitor;
import io.github.lucasbp.datagriptoolkit.mysql.SqlExecutor;
import java.awt.BorderLayout;
import javax.swing.*;

final class ServerOverviewPanel extends JPanel {
    private final ServerOverviewView view = new ServerOverviewView();
    private final JButton refresh = new JButton("Refresh server info");
    private final ServerDataPanel.Session session;
    private SwingWorker<SqlExecutor.QueryResult, Void> worker;
    private boolean disposed;

    ServerOverviewPanel(ServerDataPanel.Session session) {
        super(new BorderLayout());
        this.session = session;
        var tools = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 20, 10));
        refresh.addActionListener(event -> load());
        tools.add(refresh);
        add(tools, BorderLayout.NORTH);
        var scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
        SwingUtilities.invokeLater(this::load);
    }

    private void load() {
        if (disposed || worker != null) return;
        refresh.setEnabled(false);
        view.loading();
        worker = new SwingWorker<>() {
            @Override protected SqlExecutor.QueryResult doInBackground() throws Exception {
                try (var executor = session.open()) { return ServerMonitor.overview(executor); }
            }
            @Override protected void done() {
                if (disposed) return;
                worker = null;
                refresh.setEnabled(true);
                try { view.display(get()); }
                catch (Exception problem) { view.failed(); }
            }
        };
        worker.execute();
    }

    void dispose() { disposed = true; if (worker != null) worker.cancel(true); }
}
