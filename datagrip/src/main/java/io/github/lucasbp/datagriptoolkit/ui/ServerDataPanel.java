package io.github.lucasbp.datagriptoolkit.ui;

import io.github.lucasbp.datagriptoolkit.mysql.ServerMonitor;
import io.github.lucasbp.datagriptoolkit.mysql.SqlExecutor;
import java.awt.BorderLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

final class ServerDataPanel extends JPanel {
    interface Session { SqlExecutor open() throws Exception; }
    private final Session session;
    private final boolean processes;
    private final JTable table = new JTable();
    private final JLabel status = new JLabel("Ready");
    private final JButton refresh = new JButton("Refresh");
    private final JButton cancel = new JButton("Cancel refresh");
    private final JTextField filter = new JTextField(24);
    private final JCheckBox autoRefresh = new JCheckBox("Auto refresh");
    private final JSpinner interval = new JSpinner(new SpinnerNumberModel(10, 5, 300, 5));
    private final Timer autoTimer = new Timer(10_000, event -> autoRefreshTick());
    private final java.util.function.BooleanSupplier visible;
    private SwingWorker<SqlExecutor.QueryResult, Void> worker;
    private boolean disposed;

    ServerDataPanel(Session session, boolean processes) {
        this(session, processes, null);
    }

    ServerDataPanel(Session session, boolean processes, java.util.function.BooleanSupplier visible) {
        super(new BorderLayout(8, 8));
        this.session = session;
        this.processes = processes;
        this.visible = visible == null ? this::isShowing : visible;
        autoTimer.setRepeats(false);
        interval.setEnabled(false);
        autoRefresh.setToolTipText("Refresh only while this Processes page is visible. No overlapping queries.");
        interval.setToolTipText("Refresh interval in seconds (5 to 300)");
        autoRefresh.addActionListener(event -> scheduleRefresh());
        interval.addChangeListener(event -> scheduleRefresh());
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) scheduleRefresh();
        });
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        var toolbar = new JPanel(new BorderLayout(8, 0));
        var buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 4, 0));
        buttons.add(refresh);
        buttons.add(cancel);
        cancel.setEnabled(false);
        cancel.addActionListener(event -> cancelLoad());
        toolbar.add(buttons, BorderLayout.WEST);
        if (processes) {
            var automatic = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 6, 0));
            automatic.add(autoRefresh);
            automatic.add(interval);
            automatic.add(new JLabel("sec"));
            toolbar.add(automatic, BorderLayout.EAST);
            filter.putClientProperty("JTextField.placeholderText", "Filter processes");
            filter.getAccessibleContext().setAccessibleName("Filter processes");
            toolbar.add(filter, BorderLayout.CENTER);
            filter.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                public void insertUpdate(javax.swing.event.DocumentEvent event) { filter(); }
                public void removeUpdate(javax.swing.event.DocumentEvent event) { filter(); }
                public void changedUpdate(javax.swing.event.DocumentEvent event) { filter(); }
            });
        }
        refresh.addActionListener(event -> load());
        var renderer = new javax.swing.table.DefaultTableCellRenderer();
        renderer.putClientProperty("html.disable", Boolean.TRUE);
        table.setDefaultRenderer(Object.class, renderer);
        table.setRowHeight(28);
        add(toolbar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);
        SwingUtilities.invokeLater(this::load);
    }

    private void load() {
        if (disposed || worker != null) return;
        autoTimer.stop();
        refresh.setEnabled(false);
        cancel.setEnabled(true);
        status.setText("Loading...");
        worker = new SwingWorker<>() {
            @Override protected SqlExecutor.QueryResult doInBackground() throws Exception {
                try (var executor = session.open()) { return processes ? ServerMonitor.processes(executor) : ServerMonitor.overview(executor); }
            }
            @Override protected void done() {
                if (disposed || worker != this) return;
                worker = null;
                refresh.setEnabled(true);
                cancel.setEnabled(false);
                try {
                    var result = get();
                    var model = new DefaultTableModel(result.columns().toArray(String[]::new), 0) {
                        @Override public boolean isCellEditable(int row, int column) { return false; }
                    };
                    result.rows().forEach(row -> model.addRow(row.toArray()));
                    table.setModel(model);
                    table.setRowSorter(new TableRowSorter<>(model));
                    filter();
                    status.setText(processes ? result.rows().size() + " processes returned. Visibility depends on your server privileges." : "Server information loaded.");
                } catch (Exception problem) {
                    autoRefresh.setSelected(false);
                    autoTimer.stop();
                    table.setRowSorter(null);
                    table.setModel(new DefaultTableModel());
                    status.setText(OperationErrors.message(problem, "Could not load server data. Check the connection and your privileges, then refresh."));
                }
                scheduleRefresh();
            }
        };
        worker.execute();
    }

    private void filter() {
        if (table.getRowSorter() instanceof TableRowSorter<?> sorter) sorter.setRowFilter(filter.getText().isBlank() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(filter.getText())));
    }

    private void cancelLoad() {
        autoRefresh.setSelected(false);
        autoTimer.stop();
        var pending = worker;
        worker = null;
        if (pending != null) pending.cancel(true);
        refresh.setEnabled(true);
        cancel.setEnabled(false);
        status.setText("Refresh canceled. Previously loaded results are unchanged.");
        scheduleRefresh();
    }

    private void scheduleRefresh() {
        autoTimer.stop();
        interval.setEnabled(autoRefresh.isSelected());
        if (!disposed && processes && visible.getAsBoolean() && autoRefresh.isSelected() && worker == null) {
            autoTimer.setInitialDelay(((Number) interval.getValue()).intValue() * 1000);
            autoTimer.restart();
        }
    }

    private void autoRefreshTick() {
        if (!disposed && processes && visible.getAsBoolean() && autoRefresh.isSelected() && worker == null) load();
    }

    void dispose() { disposed = true; cancelLoad(); }
}
