package io.github.lucasbp.datagriptoolkit.mysql;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public enum GlobalPrivilege {
    SELECT, INSERT, UPDATE, DELETE, EXECUTE, CREATE, ALTER, DROP, INDEX, REFERENCES,
    CREATE_VIEW, SHOW_VIEW, CREATE_ROUTINE, ALTER_ROUTINE, CREATE_TEMPORARY_TABLES,
    LOCK_TABLES, EVENT, TRIGGER, PROCESS, RELOAD, SHOW_DATABASES, CREATE_USER,
    CREATE_ROLE, DROP_ROLE, REPLICATION_CLIENT, REPLICATION_SLAVE, CREATE_TABLESPACE,
    FILE, SHUTDOWN, SUPER;

    public String sql() { return name().replace('_', ' '); }

    public static Set<GlobalPrivilege> granted(List<String> grants) {
        var result = EnumSet.noneOf(GlobalPrivilege.class);
        for (var entry : GrantSummary.summarize(grants)) {
            if (!entry.global()) continue;
            for (var token : entry.privileges().split(",")) {
                String privilege = token.strip().toUpperCase(Locale.ROOT).replaceAll("\\s+", "_");
                if (privilege.equals("ALL_PRIVILEGES") || privilege.equals("ALL")) result.addAll(EnumSet.allOf(GlobalPrivilege.class));
                else {
                    try { result.add(valueOf(privilege)); }
                    catch (IllegalArgumentException ignored) {}
                }
            }
        }
        return Set.copyOf(result);
    }
}
