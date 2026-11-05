package io.github.lucasbp.datagriptoolkit.ui;

import io.github.lucasbp.datagriptoolkit.mysql.SqlExecutor;
import java.awt.Container;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServerPanelsTest {
    @Test void automaticRefreshWaitsForCompletionPausesWhenHiddenAndStopsAfterFailure() throws Exception {
        var visible = new AtomicBoolean(true);
        var fail = new AtomicBoolean();
        var calls = new AtomicInteger();
        var panel = edt(() -> new ServerDataPanel(() -> executor(sql -> {
            calls.incrementAndGet();
            if (fail.get()) throw new java.sql.SQLTimeoutException("private host", "08001");
            return new SqlExecutor.QueryResult(List.of("Id"), List.of(List.of("1")));
        }), true, visible::get));
        try {
            idle(panel);
            edt(() -> {
                var automatic = field(panel, "autoRefresh", JCheckBox.class);
                var timer = field(panel, "autoTimer", Timer.class);
                assertFalse(automatic.isSelected());
                assertFalse(timer.isRunning());
                automatic.doClick(0);
                field(panel, "interval", JSpinner.class).setValue(5);
                assertEquals(5000, timer.getInitialDelay());
                assertTrue(timer.isRunning());
                visible.set(false);
                tick(timer);
                assertEquals(1, calls.get());
                visible.set(true);
                tick(timer);
                tick(timer);
                return null;
            });
            idle(panel);
            assertEquals(2, calls.get());
            edt(() -> {
                fail.set(true);
                tick(field(panel, "autoTimer", Timer.class));
                return null;
            });
            idle(panel);
            edt(() -> {
                assertFalse(field(panel, "autoRefresh", JCheckBox.class).isSelected());
                assertFalse(field(panel, "autoTimer", Timer.class).isRunning());
                assertTrue(field(panel, "status", JLabel.class).getText().contains("VPN"));
                assertFalse(field(panel, "status", JLabel.class).getText().contains("private host"));
                panel.dispose();
                tick(field(panel, "autoTimer", Timer.class));
                return null;
            });
            assertEquals(3, calls.get());
        } finally { edt(() -> { panel.dispose(); return null; }); }
    }

    private static void tick(Timer timer) {
        for (var listener : timer.getActionListeners()) listener.actionPerformed(new java.awt.event.ActionEvent(timer, 0, "tick"));
    }

    @Test void filteredProcessesRecoverAfterFailedRefreshAndTabRoundTrip() throws Exception {
        var fail = new AtomicBoolean();
        var panel = edt(() -> new ServerDataPanel(() -> executor(sql -> {
            if (fail.get()) throw new java.sql.SQLException("Denied");
            return new SqlExecutor.QueryResult(List.of("Id", "Info"), List.of(List.of("1", "SELECT sample"), List.of("2", "Sleep")));
        }), true));
        try {
            idle(panel);
            edt(() -> {
                field(panel, "filter", JTextField.class).setText("SELECT");
                assertEquals(1, field(panel, "table", JTable.class).getRowCount());
                fail.set(true);
                button(panel, "Refresh").doClick(0);
                return null;
            });
            idle(panel);
            edt(() -> {
                assertTrue(button(panel, "Refresh").isEnabled());
                assertEquals(0, field(panel, "table", JTable.class).getRowCount());
                fail.set(false);
                var tabs = new JTabbedPane();
                tabs.addTab("Processes", panel);
                tabs.addTab("Other", new JPanel());
                tabs.setSelectedIndex(1);
                tabs.setSelectedIndex(0);
                button(panel, "Refresh").doClick(0);
                return null;
            });
            idle(panel);
            edt(() -> { assertEquals(1, field(panel, "table", JTable.class).getRowCount()); return null; });
        } finally { edt(() -> { panel.dispose(); return null; }); }
    }

    @Test void canceledProcessReadCannotReplaceNewerResults() throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var generation = new AtomicInteger();
        var panel = edt(() -> new ServerDataPanel(() -> {
            int current = generation.incrementAndGet();
            return executor(sql -> {
                if (current == 1) {
                    entered.countDown();
                    boolean ready = false;
                    while (!ready) try { ready = release.await(5, TimeUnit.SECONDS); if (!ready) throw new IllegalStateException("Read timed out"); }
                    catch (InterruptedException ignored) {}
                }
                return new SqlExecutor.QueryResult(List.of("Id"), List.of(List.of(String.valueOf(current))));
            });
        }, true));
        try {
            assertTrue(entered.await(5, TimeUnit.SECONDS));
            edt(() -> {
                button(panel, "Cancel refresh").doClick(0);
                assertTrue(button(panel, "Refresh").isEnabled());
                button(panel, "Refresh").doClick(0);
                return null;
            });
            idle(panel);
            release.countDown();
            edt(() -> { assertEquals("2", field(panel, "table", JTable.class).getValueAt(0, 0)); return null; });
        } finally { release.countDown(); edt(() -> { panel.dispose(); return null; }); }
    }

    @Test void overviewCanRefreshAfterFailureAndCancellation() throws Exception {
        var fail = new AtomicBoolean(true);
        var panel = edt(() -> new ServerOverviewPanel(() -> executor(sql -> {
            if (fail.get()) throw new java.sql.SQLException("Unavailable");
            return sql.startsWith("SELECT") ? new SqlExecutor.QueryResult(List.of("server_hostname"), List.of(List.of("sample"))) : new SqlExecutor.QueryResult(List.of(), List.of());
        })));
        try {
            idle(panel);
            edt(() -> {
                assertTrue(button(panel, "Refresh server info").isEnabled());
                fail.set(false);
                button(panel, "Refresh server info").doClick(0);
                return null;
            });
            idle(panel);
            edt(() -> {
                assertTrue(labels(panel).contains("●  Connection verified"));
                button(panel, "Refresh server info").doClick(0);
                button(panel, "Cancel refresh").doClick(0);
                assertTrue(button(panel, "Refresh server info").isEnabled());
                assertTrue(labels(panel).contains("●  Refresh canceled"));
                button(panel, "Refresh server info").doClick(0);
                return null;
            });
            idle(panel);
            edt(() -> { assertTrue(labels(panel).contains("●  Connection verified")); return null; });
        } finally { edt(() -> { panel.dispose(); return null; }); }
    }

    interface Query { SqlExecutor.QueryResult read(String sql) throws Exception; }
    private static SqlExecutor executor(Query query) {
        return new SqlExecutor() {
            public QueryResult query(String sql) throws Exception { assertFalse(SwingUtilities.isEventDispatchThread()); return query.read(sql); }
            public void execute(String sql) { fail("Server pages must not execute mutations"); }
        };
    }

    private static void idle(Object panel) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        edt(() -> null);
        while (System.nanoTime() < deadline) {
            if (edt(() -> field(panel, "worker", SwingWorker.class) == null)) return;
            Thread.sleep(10);
        }
        fail("Server page did not become idle");
    }

    private static <T> T field(Object target, String name, Class<T> type) throws Exception {
        var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return type.cast(field.get(target));
    }

    private static JButton button(Container parent, String title) {
        for (var child : parent.getComponents()) {
            if (child instanceof JButton button && title.equals(button.getText())) return button;
            if (child instanceof Container container) { var button = button(container, title); if (button != null) return button; }
        }
        return null;
    }

    private static List<String> labels(Container parent) {
        var result = new java.util.ArrayList<String>();
        for (var child : parent.getComponents()) {
            if (child instanceof JLabel label) result.add(label.getText());
            if (child instanceof Container container) result.addAll(labels(container));
        }
        return result;
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        var result = new AtomicReference<T>();
        var failure = new AtomicReference<Throwable>();
        SwingUtilities.invokeAndWait(() -> { try { result.set(action.call()); } catch (Throwable problem) { failure.set(problem); } });
        if (failure.get() instanceof Exception problem) throw problem;
        if (failure.get() instanceof Error problem) throw problem;
        return result.get();
    }
}
