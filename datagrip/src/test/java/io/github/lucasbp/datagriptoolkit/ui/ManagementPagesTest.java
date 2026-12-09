package io.github.lucasbp.datagriptoolkit.ui;

import java.awt.Container;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ManagementPagesTest {
    @Test void repeatedNavigationRetainsEachPageAndItsEdits() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var created = new AtomicInteger();
            var disposed = new AtomicInteger();
            var tabs = new ManagementPages(List.of(page("Overview", created, disposed), page("Processes", created, disposed), page("Users & Access", created, disposed)));
            assertEquals(1, created.get());
            tabs.setSelectedIndex(2);
            var account = (JTextField) tabs.getSelectedComponent();
            account.setText("pending permissions");
            for (int cycle = 0; cycle < 50; cycle++) for (int index : new int[]{0, 1, 2, 1, 0, 2}) tabs.setSelectedIndex(index);
            assertSame(account, tabs.getSelectedComponent());
            assertEquals("pending permissions", account.getText());
            assertEquals(3, created.get());
            assertEquals(0, disposed.get());
            tabs.getModel().clearSelection();
            tabs.setSelectedIndex(1);
            assertTrue(tabs.getSelectedComponent().isEnabled());
            tabs.dispose();
            tabs.dispose();
            assertEquals(3, disposed.get());
        });
    }

    @Test void failedPageCreationRecoversOnReturnInsteadOfStayingBlank() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var attempts = new AtomicInteger();
            var tabs = new ManagementPages(List.of(new ManagementPages.Page("Overview", () -> new ConnectionWorkspace.View(new JPanel(), () -> {})),
                new ManagementPages.Page("Users & Access", () -> {
                    if (attempts.incrementAndGet() == 1) throw new IllegalArgumentException("Connection temporarily unavailable");
                    return new ConnectionWorkspace.View(new JTextField("Recovered"), () -> {});
                })));
            tabs.setSelectedIndex(1);
            assertNotNull(retry((Container) tabs.getSelectedComponent()));
            tabs.setSelectedIndex(0);
            tabs.setSelectedIndex(1);
            assertEquals("Recovered", ((JTextField) tabs.getSelectedComponent()).getText());
            assertEquals(2, attempts.get());
            tabs.dispose();
        });
    }

    @Test void failedFirstPageCanBeRetriedWithoutChangingTabs() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var attempts = new AtomicInteger();
            var tabs = new ManagementPages(List.of(new ManagementPages.Page("Overview", () -> {
                if (attempts.incrementAndGet() == 1) throw new IllegalStateException("Not ready");
                return new ConnectionWorkspace.View(new JTextField("Ready"), () -> {});
            })));
            retry((Container) tabs.getSelectedComponent()).doClick(0);
            assertEquals("Ready", ((JTextField) tabs.getSelectedComponent()).getText());
            tabs.dispose();
        });
    }

    private static ManagementPages.Page page(String title, AtomicInteger created, AtomicInteger disposed) {
        return new ManagementPages.Page(title, () -> {
            created.incrementAndGet();
            return new ConnectionWorkspace.View(new JTextField(), disposed::incrementAndGet);
        });
    }

    private static JButton retry(Container parent) {
        for (var child : parent.getComponents()) {
            if (child instanceof JButton button) return button;
            if (child instanceof Container container) {
                var found = retry(container);
                if (found != null) return found;
            }
        }
        return null;
    }
}
