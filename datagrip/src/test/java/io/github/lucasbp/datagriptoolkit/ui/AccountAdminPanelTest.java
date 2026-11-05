package io.github.lucasbp.datagriptoolkit.ui;

import io.github.lucasbp.datagriptoolkit.mysql.MySqlAccount;
import io.github.lucasbp.datagriptoolkit.mysql.MySqlAccountService;
import io.github.lucasbp.datagriptoolkit.mysql.SqlExecutor;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class AccountAdminPanelTest {
    private final MySqlAccount user = new MySqlAccount("dev/exemplo", "%");
    private final MySqlAccount role = new MySqlAccount("leitura/relatorios", "%");

    @Test
    void selectingMultiplePrivilegesCreatesADraftImmediatelyAndRequiresReviewBeforeApply() throws Exception {
        var backend = new FakeBackend();
        var panel = panel(backend);
        try {
            loadUser(panel);
            onEdt(() -> {
                field(panel, "schemas", JComboBox.class).setSelectedItem("nuria_data");
                assertEquals("*", field(panel, "tables", JComboBox.class).getSelectedItem());
                field(panel, "privilege", PrivilegeChoices.class).select(java.util.Set.of(MySqlAccountService.Privilege.SELECT, MySqlAccountService.Privilege.INSERT, MySqlAccountService.Privilege.UPDATE));
                click(panel, "Grant privilege");
                var sql = field(panel, "preview", JTextArea.class).getText();
                assertTrue(sql.contains("Draft"));
                for (var privilege : List.of("SELECT", "INSERT", "UPDATE")) assertTrue(sql.contains("GRANT " + privilege + " ON `nuria\\_data`.* TO " + user.sql()));
                assertFalse(button(panel, "Apply changes").isEnabled());
                assertTrue(backend.executed.isEmpty());
                click(panel, "Review changes");
                return null;
            });
            awaitIdle(panel);
            onEdt(() -> {
                assertTrue(button(panel, "Apply changes").isEnabled());
                click(panel, "Apply changes");
                return null;
            });
            awaitIdle(panel);
            assertEquals(4, backend.executed.size());
            assertEquals("FLUSH PRIVILEGES;", backend.executed.getLast());
        } finally { onEdt(() -> { panel.dispose(); return null; }); }
    }

    @Test
    void blankTableMeansSchemaAndMultipleRevokesKeepAnExplicitTable() throws Exception {
        var backend = new FakeBackend();
        var panel = panel(backend);
        try {
            loadUser(panel);
            onEdt(() -> {
                field(panel, "schemas", JComboBox.class).setSelectedItem("nuria_data");
                field(panel, "tables", JComboBox.class).setSelectedItem("");
                click(panel, "Grant privilege");
                assertTrue(field(panel, "preview", JTextArea.class).getText().contains("ON `nuria\\_data`.*"));
                click(panel, "Discard changes");
                field(panel, "tables", JComboBox.class).setSelectedItem("users");
                field(panel, "privilege", PrivilegeChoices.class).select(java.util.Set.of(MySqlAccountService.Privilege.SELECT, MySqlAccountService.Privilege.INSERT));
                click(panel, "Revoke privilege");
                var sql = field(panel, "preview", JTextArea.class).getText();
                assertTrue(sql.contains("REVOKE SELECT ON `nuria_data`.`users` FROM " + user.sql()));
                assertTrue(sql.contains("REVOKE INSERT ON `nuria_data`.`users` FROM " + user.sql()));
                assertFalse(button(panel, "Apply changes").isEnabled());
                return null;
            });
            assertTrue(backend.executed.isEmpty());
        } finally { onEdt(() -> { panel.dispose(); return null; }); }
    }

    @Test
    void failedUserReadKeepsTabsUsableAndCanBeRetried() throws Exception {
        var backend = new FakeBackend();
        backend.denyUsers = true;
        var panel = panel(backend);
        try {
            onEdt(() -> {
                field(panel, "connections", JComboBox.class).setSelectedIndex(0);
                click(panel, "Load users");
                return null;
            });
            awaitIdle(panel);
            onEdt(() -> {
                var tabs = descendants(panel, JTabbedPane.class).getFirst();
                assertTrue(tabs.isEnabled());
                for (int index : new int[]{2, 1, 0}) tabs.setSelectedIndex(index);
                assertTrue(button(panel, "Load users").isEnabled());
                for (var checkbox : descendants(field(panel, "globalPermissions", GlobalPrivilegesPanel.class), javax.swing.JCheckBox.class)) assertFalse(checkbox.isEnabled());
                backend.denyUsers = false;
                click(panel, "Load users");
                return null;
            });
            awaitIdle(panel);
            onEdt(() -> {
                assertEquals(2, field(panel, "accountModel", javax.swing.DefaultListModel.class).getSize());
                field(panel, "accounts", JList.class).setSelectedIndex(0);
                return null;
            });
            awaitIdle(panel);
            onEdt(() -> {
                assertTrue(field(panel, "identity", JLabel.class).getText().contains(user.name()));
                assertTrue(button(panel, "Review changes").isEnabled());
                return null;
            });
        } finally { onEdt(() -> { panel.dispose(); return null; }); }
    }

    @Test
    void allTabsRemainUsableAndKeepPermissionReviewAfterRepeatedReturns() throws Exception {
        var backend = new FakeBackend();
        var panel = panel(backend);
        var pages = onEdt(() -> new ManagementPages(List.of(
            new ManagementPages.Page("Overview", () -> new ConnectionWorkspace.View(new javax.swing.JPanel(), () -> {})),
            new ManagementPages.Page("Processes", () -> new ConnectionWorkspace.View(new javax.swing.JPanel(), () -> {})),
            new ManagementPages.Page("Users & Access", () -> new ConnectionWorkspace.View(panel, panel::dispose)))));
        try {
            loadUser(panel);
            onEdt(() -> {
                pages.setSelectedIndex(2);
                table(panel).setValueAt(true, 0, 1);
                for (int cycle = 0; cycle < 20; cycle++) {
                    for (int index : new int[]{2, 1, 0, 2}) descendants(panel, JTabbedPane.class).getFirst().setSelectedIndex(index);
                    for (int index : new int[]{0, 1, 2}) pages.setSelectedIndex(index);
                }
                assertTrue(table(panel).isCellEditable(0, 1));
                assertTrue(Boolean.TRUE.equals(table(panel).getValueAt(0, 1)));
                assertTrue(button(panel, "Review changes").isEnabled());
                click(panel, "Review changes");
                return null;
            });
            awaitIdle(panel);
            onEdt(() -> {
                for (int index : new int[]{0, 1, 2}) pages.setSelectedIndex(index);
                assertTrue(button(panel, "Apply changes").isEnabled());
                assertTrue(field(panel, "preview", JTextArea.class).getText().contains("GRANT " + role.sql()));
                click(panel, "Apply changes");
                return null;
            });
            awaitIdle(panel);
            assertEquals(List.of("GRANT " + role.sql() + " TO " + user.sql() + ";", "FLUSH PRIVILEGES;"), backend.executed);
        } finally { onEdt(() -> { pages.dispose(); return null; }); }
    }

    @Test
    void unifiedPermissionsReviewsGlobalAndScopedChangesTogether() throws Exception {
        var backend = new FakeBackend();
        var panel = panel(backend);
        try {
            loadUser(panel);
            onEdt(() -> {
                var tabs = descendants(panel, JTabbedPane.class).getFirst();
                assertEquals(List.of("Permissions", "Roles", "SQL Grants"), java.util.stream.IntStream.range(0, tabs.getTabCount()).mapToObj(tabs::getTitleAt).toList());
                var global = field(panel, "globalPermissions", GlobalPrivilegesPanel.class);
                var select = descendants(global, javax.swing.JCheckBox.class).stream().filter(box -> box.getText().equals("SELECT")).findFirst().orElseThrow();
                assertTrue(select.isEnabled());
                select.doClick(0);
                field(panel, "schemas", JComboBox.class).setSelectedItem("nuria_data");
                click(panel, "Grant privilege");
                click(panel, "Review changes");
                return null;
            });
            awaitIdle(panel);
            onEdt(() -> {
                var sql = field(panel, "preview", JTextArea.class).getText();
                assertTrue(sql.contains("GRANT SELECT ON *.* TO " + user.sql()));
                assertTrue(sql.contains("GRANT SELECT ON `nuria\\_data`.* TO " + user.sql()));
                assertFalse(sql.contains("REVOKE"));
                click(panel, "Apply changes");
                return null;
            });
            awaitIdle(panel);
            assertEquals(3, backend.executed.size());
            assertEquals("FLUSH PRIVILEGES;", backend.executed.getLast());
        } finally { onEdt(() -> { panel.dispose(); return null; }); }
    }

    @Test
    void selectingExistingScopedGrantFillsTheInlineEditor() throws Exception {
        var backend = new FakeBackend();
        backend.grants.add("GRANT UPDATE ON `nuria_data`.`users` TO " + user.sql());
        var panel = panel(backend);
        try {
            loadUser(panel);
            onEdt(() -> {
                field(panel, "currentPermissions", JTable.class).setRowSelectionInterval(0, 0);
                assertEquals("nuria_data", field(panel, "schemas", JComboBox.class).getSelectedItem());
                assertEquals("users", field(panel, "tables", JComboBox.class).getSelectedItem());
                assertEquals(List.of(MySqlAccountService.Privilege.UPDATE), field(panel, "privilege", PrivilegeChoices.class).selected());
                return null;
            });
        } finally { onEdt(() -> { panel.dispose(); return null; }); }
    }

    @Test
    void contextOpeningLoadsOnlyTheSelectedConnectionWithoutMutations() throws Exception {
        var backend = new FakeBackend();
        var panel = onEdt(() -> new AccountAdminPanel(backend, "production"));
        try {
            onEdt(() -> null);
            awaitIdle(panel);
            onEdt(() -> {
                var selector = field(panel, "connections", JComboBox.class);
                assertFalse(selector.isEnabled());
                assertEquals(1, selector.getItemCount());
                assertEquals("production", ((AccountAdminPanel.ConnectionChoice) selector.getSelectedItem()).id());
                assertTrue(field(panel, "accountModel", javax.swing.DefaultListModel.class).getSize() > 0);
                return null;
            });
            assertEquals(List.of("production"), backend.opened);
            assertTrue(backend.executed.isEmpty());
        } finally { onEdt(() -> { panel.dispose(); return null; }); }
    }

    @Test
    void missingContextConnectionNeverFallsBackToAnotherServer() throws Exception {
        var backend = new FakeBackend();
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
            () -> onEdt(() -> new AccountAdminPanel(backend, "deleted-connection")));
        assertTrue(backend.opened.isEmpty());
    }

    @Test
    void loadsAccountReviewsRoleThenAppliesAndFlushes() throws Exception {
        var backend = new FakeBackend();
        var panel = panel(backend);
        try {
            loadUser(panel);
            onEdt(() -> {
                table(panel).setValueAt(true, 0, 1);
                click(panel, "Review changes");
                return null;
            });
            awaitIdle(panel);
            onEdt(() -> {
                assertTrue(button(panel, "Apply changes").isEnabled());
                assertTrue(field(panel, "preview", JTextArea.class).getText().contains("GRANT " + role.sql() + " TO " + user.sql()));
                click(panel, "Apply changes");
                return null;
            });
            awaitIdle(panel);
            assertEquals(List.of("GRANT " + role.sql() + " TO " + user.sql() + ";", "FLUSH PRIVILEGES;"), backend.executed);
            onEdt(() -> {
                assertTrue(Boolean.TRUE.equals(table(panel).getValueAt(0, 1)));
                assertFalse(button(panel, "Apply changes").isEnabled());
                assertTrue(field(panel, "status", javax.swing.JTextArea.class).getText().contains("FLUSH completed"));
                return null;
            });
        } finally {
            onEdt(() -> { panel.dispose(); return null; });
        }
    }

    @Test
    void changingConnectionClearsReviewedSqlAndSelectedAccount() throws Exception {
        var backend = new FakeBackend();
        var panel = panel(backend);
        try {
            loadUser(panel);
            onEdt(() -> {
                table(panel).setValueAt(true, 0, 1);
                click(panel, "Review changes");
                return null;
            });
            awaitIdle(panel);
            onEdt(() -> {
                field(panel, "connections", JComboBox.class).setSelectedIndex(1);
                assertFalse(button(panel, "Apply changes").isEnabled());
                assertEquals("", field(panel, "preview", JTextArea.class).getText());
                assertEquals(0, field(panel, "accounts", JList.class).getModel().getSize());
                return null;
            });
            assertTrue(backend.executed.isEmpty());
        } finally {
            onEdt(() -> { panel.dispose(); return null; });
        }
    }

    @Test
    void unknownRolesAndReadOnlySnapshotsKeepApplyBlocked() throws Exception {
        for (boolean readOnly : List.of(true, false)) {
            var backend = new FakeBackend();
            backend.readOnly = readOnly;
            backend.denyRoles = !readOnly;
            var panel = panel(backend);
            try {
                loadUser(panel);
                onEdt(() -> {
                    assertFalse(table(panel).isCellEditable(0, 1));
                    assertFalse(button(panel, "Apply changes").isEnabled());
                    assertTrue(field(panel, "status", javax.swing.JTextArea.class).getText().contains("blocked"));
                    return null;
                });
                assertTrue(backend.executed.isEmpty());
            } finally {
                onEdt(() -> { panel.dispose(); return null; });
            }
        }
    }

    @Test
    void permissionFormTargetsExplicitTableAndDoesNotRevokeExistingRole() throws Exception {
        var backend = new FakeBackend();
        var panel = panel(backend);
        try {
            loadUser(panel);
            onEdt(() -> {
                field(panel, "schemas", JComboBox.class).setSelectedItem("nuria_data");
                field(panel, "tables", JComboBox.class).setSelectedItem("users");
                click(panel, "Grant privilege");
                click(panel, "Review changes");
                return null;
            });
            awaitIdle(panel);
            onEdt(() -> {
                String sql = field(panel, "preview", JTextArea.class).getText();
                assertTrue(sql.contains("GRANT SELECT ON `nuria_data`.`users` TO " + user.sql()));
                assertFalse(sql.contains("REVOKE"));
                return null;
            });
        } finally {
            onEdt(() -> { panel.dispose(); return null; });
        }
    }

    @Test
    void rendersLoadedRoleEditorForVisualReview() throws Exception {
        var previousLookAndFeel = javax.swing.UIManager.getLookAndFeel();
        onEdt(() -> { javax.swing.UIManager.setLookAndFeel(new javax.swing.plaf.nimbus.NimbusLookAndFeel()); return null; });
        var panel = panel(new FakeBackend());
        try {
            loadUser(panel);
            onEdt(() -> {
                table(panel).setValueAt(true, 0, 1);
                descendants(panel, JTabbedPane.class).getFirst().setSelectedIndex(1);
                click(panel, "Review changes");
                return null;
            });
            awaitIdle(panel);
            onEdt(() -> {
                panel.setSize(1440, 1180);
                panel.addNotify();
                layout(panel);
                var image = new BufferedImage(1440, 1180, BufferedImage.TYPE_INT_ARGB);
                var graphics = image.createGraphics();
                graphics.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                panel.paint(graphics);
                graphics.dispose();
                Path output = Path.of("build", "preview", "admin.png");
                Files.createDirectories(output.getParent());
                assertTrue(ImageIO.write(image, "png", output.toFile()));
                descendants(panel, JTabbedPane.class).getFirst().setSelectedIndex(0);
                layout(panel);
                var permissionsImage = new BufferedImage(1440, 1180, BufferedImage.TYPE_INT_ARGB);
                var permissionsGraphics = permissionsImage.createGraphics();
                panel.paint(permissionsGraphics);
                permissionsGraphics.dispose();
                assertTrue(ImageIO.write(permissionsImage, "png", output.resolveSibling("permissions.png").toFile()));
                panel.removeNotify();
                return null;
            });
        } finally {
            onEdt(() -> { panel.dispose(); javax.swing.UIManager.setLookAndFeel(previousLookAndFeel); return null; });
        }
    }

    private AccountAdminPanel panel(FakeBackend backend) throws Exception {
        return onEdt(() -> new AccountAdminPanel(backend));
    }

    private void loadUser(AccountAdminPanel panel) throws Exception {
        onEdt(() -> {
            field(panel, "connections", JComboBox.class).setSelectedIndex(0);
            click(panel, "Load users");
            return null;
        });
        awaitIdle(panel);
        onEdt(() -> {
            field(panel, "accounts", JList.class).setSelectedIndex(0);
            return null;
        });
        awaitIdle(panel);
    }

    private void awaitIdle(AccountAdminPanel panel) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (System.nanoTime() < deadline) {
            if (onEdt(() -> field(panel, "worker", javax.swing.SwingWorker.class) == null)) return;
            Thread.sleep(10);
        }
        fail("Panel operation did not finish within eight seconds");
    }

    private static JTable table(AccountAdminPanel panel) {
        try { return field(panel, "roles", JTable.class); }
        catch (Exception problem) { throw new AssertionError(problem); }
    }

    private static JButton button(AccountAdminPanel panel, String text) {
        return descendants(panel, JButton.class).stream().filter(button -> button.getText().equals(text)).findFirst().orElseThrow();
    }

    private static void click(AccountAdminPanel panel, String text) {
        button(panel, text).doClick(0);
    }

    private static <T> T field(Object owner, String name, Class<T> type) throws Exception {
        var field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return type.cast(field.get(owner));
    }

    private static <T> T onEdt(Callable<T> action) throws Exception {
        var result = new AtomicReference<T>();
        var problem = new AtomicReference<Throwable>();
        SwingUtilities.invokeAndWait(() -> {
            try { result.set(action.call()); } catch (Throwable error) { problem.set(error); }
        });
        if (problem.get() instanceof Exception error) throw error;
        if (problem.get() instanceof Error error) throw error;
        return result.get();
    }

    private static <T> List<T> descendants(Container parent, Class<T> type) {
        var result = new ArrayList<T>();
        for (var component : parent.getComponents()) {
            if (type.isInstance(component)) result.add(type.cast(component));
            if (component instanceof Container child) result.addAll(descendants(child, type));
        }
        return result;
    }

    private static void layout(Container container) {
        container.doLayout();
        for (var child : container.getComponents()) if (child instanceof Container nested) layout(nested);
    }

    private final class FakeBackend implements AccountAdminPanel.Backend {
        boolean readOnly;
        boolean denyRoles;
        boolean denyUsers;
        final List<String> grants = new ArrayList<>(List.of("GRANT USAGE ON *.* TO " + user.sql()));
        final List<MySqlAccount> assigned = new ArrayList<>();
        final List<String> executed = new ArrayList<>();
        final List<String> opened = new ArrayList<>();

        @Override
        public List<AccountAdminPanel.ConnectionChoice> connections() {
            return List.of(new AccountAdminPanel.ConnectionChoice("testing", "MySQL de homologação"),
                    new AccountAdminPanel.ConnectionChoice("production", "MySQL de produção"));
        }

        @Override
        public List<AccountAdminPanel.TableChoice> tables(AccountAdminPanel.ConnectionChoice connection) {
            return List.of(new AccountAdminPanel.TableChoice("nuria_data", "users"));
        }

        @Override
        public SqlExecutor open(AccountAdminPanel.ConnectionChoice connection) {
            opened.add(connection.id());
            return new SqlExecutor() {
                @Override
                public QueryResult query(String sql) throws Exception {
                    if (sql.startsWith("SELECT VERSION()")) return result(List.of(List.of("8.0.40", "0")));
                    if (sql.startsWith("SELECT @@partial_revokes")) return result(List.of(List.of("0")));
                    if (sql.contains("FROM mysql.user")) {
                        if (denyUsers) throw new SQLException("Permission denied", "42000", 1142);
                        return result(List.of(List.of(user.name(), user.host(), "N"), List.of(role.name(), role.host(), "Y")));
                    }
                    if (sql.startsWith("SHOW GRANTS")) return result(grants.stream().map(List::of).toList());
                    if (sql.contains("FROM mysql.role_edges")) {
                        if (denyRoles) throw new SQLException("Permission denied", "42000", 1142);
                        return result(assigned.stream().map(account -> List.of(account.name(), account.host())).toList());
                    }
                    if (sql.contains("FROM mysql.default_roles")) return result(List.of());
                    throw new IllegalStateException("Unexpected query");
                }

                @Override
                public void execute(String sql) {
                    executed.add(sql);
                    if (sql.startsWith("GRANT " + role.sql())) {
                        assigned.add(role);
                        grants.add(sql);
                    }
                }

                @Override
                public boolean isReadOnly() {
                    return readOnly;
                }

                private QueryResult result(List<List<String>> rows) {
                    return new QueryResult(List.of(), rows);
                }
            };
        }
    }
}
