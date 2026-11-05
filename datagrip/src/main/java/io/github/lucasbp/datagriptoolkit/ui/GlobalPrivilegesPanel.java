package io.github.lucasbp.datagriptoolkit.ui;

import io.github.lucasbp.datagriptoolkit.mysql.GlobalPrivilege;
import io.github.lucasbp.datagriptoolkit.mysql.MySqlAccountService;
import java.awt.GridLayout;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import javax.swing.*;

final class GlobalPrivilegesPanel extends JPanel {
    private final EnumMap<GlobalPrivilege, JCheckBox> choices = new EnumMap<>(GlobalPrivilege.class);
    private Set<GlobalPrivilege> baseline = Set.of();
    private boolean updating;

    GlobalPrivilegesPanel(Runnable changed) {
        super(new GridLayout(0, 4, 12, 6));
        setOpaque(false);
        for (var privilege : GlobalPrivilege.values()) {
            var checkbox = new JCheckBox(privilege.sql());
            checkbox.setOpaque(false);
            checkbox.setEnabled(false);
            checkbox.setToolTipText(privilege.sql() + " on all schemas and tables (*.*)");
            checkbox.addActionListener(event -> { if (!updating) changed.run(); });
            choices.put(privilege, checkbox);
            add(checkbox);
        }
    }

    void snapshot(MySqlAccountService.Snapshot snapshot) {
        updating = true;
        try {
            baseline = snapshot == null ? Set.of() : GlobalPrivilege.granted(snapshot.grants());
            choices.forEach((privilege, checkbox) -> {
                checkbox.setSelected(baseline.contains(privilege));
                checkbox.setEnabled(snapshot != null && !snapshot.serverInfo().readOnly());
            });
        } finally { updating = false; }
    }

    List<MySqlAccountService.Action> actions() {
        return choices.entrySet().stream().filter(item -> item.getValue().isSelected() != baseline.contains(item.getKey()))
            .map(item -> MySqlAccountService.Action.globalPrivilege(item.getKey(), item.getValue().isSelected())).toList();
    }

    void editable(boolean enabled) { choices.values().forEach(checkbox -> checkbox.setEnabled(enabled)); }
}
