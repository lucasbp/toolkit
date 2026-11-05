package io.github.lucasbp.datagriptoolkit.ui;

import io.github.lucasbp.datagriptoolkit.mysql.MySqlAccountService.Privilege;
import java.awt.GridLayout;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import javax.swing.*;

final class PrivilegeChoices extends JPanel {
    private final EnumMap<Privilege, JCheckBox> choices = new EnumMap<>(Privilege.class);

    PrivilegeChoices() {
        super(new GridLayout(0, 3, 10, 4));
        for (var privilege : Privilege.values()) {
            var checkbox = new JCheckBox(privilege.name().replace('_', ' '));
            checkbox.setSelected(privilege == Privilege.SELECT);
            choices.put(privilege, checkbox);
            add(checkbox);
        }
    }

    List<Privilege> selected() { return choices.entrySet().stream().filter(entry -> entry.getValue().isSelected()).map(java.util.Map.Entry::getKey).toList(); }
    void select(Set<Privilege> privileges) { choices.forEach((privilege, checkbox) -> checkbox.setSelected(privileges.contains(privilege))); }
}
