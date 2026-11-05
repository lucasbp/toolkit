package io.github.lucasbp.datagriptoolkit.ui;

import io.github.lucasbp.datagriptoolkit.mysql.*;
import java.util.List;
import java.util.Arrays;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GlobalPrivilegesPanelTest {
    @Test void clearingOnePrivilegeFromAllGeneratesOnlyThatRevokeAndCanBeUndone() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var panel = new GlobalPrivilegesPanel(() -> {});
            var snapshot = new MySqlAccountService.Snapshot(new MySqlAccount("u", "%"),
                List.of("GRANT ALL PRIVILEGES ON *.* TO 'u'@'%'"), List.of(), List.of(), true,
                new MySqlAccountService.ServerInfo("8.4.0", true, true, false));
            panel.snapshot(snapshot);
            assertTrue(panel.actions().isEmpty());
            var select = Arrays.stream(panel.getComponents()).map(JCheckBox.class::cast).filter(box -> box.getText().equals("SELECT")).findFirst().orElseThrow();
            select.doClick(0);
            assertEquals(List.of(MySqlAccountService.Action.globalPrivilege(GlobalPrivilege.SELECT, false)), panel.actions());
            select.doClick(0);
            assertTrue(panel.actions().isEmpty());
            panel.snapshot(new MySqlAccountService.Snapshot(snapshot.account(), snapshot.grants(), List.of(), List.of(), true,
                new MySqlAccountService.ServerInfo("8.4.0", true, true, true)));
            assertFalse(select.isEnabled());
        });
    }

    @Test void startsDisabledWithoutAnAccount() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var panel = new GlobalPrivilegesPanel(() -> {});
            for (var component : panel.getComponents()) assertFalse(component.isEnabled());
            assertTrue(panel.actions().isEmpty());
        });
    }
}

