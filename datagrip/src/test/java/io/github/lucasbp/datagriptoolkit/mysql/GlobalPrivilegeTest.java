package io.github.lucasbp.datagriptoolkit.mysql;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GlobalPrivilegeTest {
    @Test void readsOnlyDirectGlobalPrivileges() {
        assertEquals(Set.of(GlobalPrivilege.PROCESS, GlobalPrivilege.CREATE_USER), GlobalPrivilege.granted(List.of(
            "GRANT PROCESS, CREATE USER, BACKUP_ADMIN ON *.* TO 'u'@'%'",
            "GRANT SELECT ON `data`.* TO 'u'@'%'",
            "GRANT 'admin'@'%' TO 'u'@'%'")));
    }

    @Test void allPrivilegesExpandsWithoutIncludingUsage() {
        assertEquals(GlobalPrivilege.values().length, GlobalPrivilege.granted(List.of("GRANT ALL PRIVILEGES ON *.* TO 'u'@'%'")).size());
        assertTrue(GlobalPrivilege.granted(List.of("GRANT USAGE ON *.* TO 'u'@'%'")).isEmpty());
    }

    @Test void permissionTargetsKeepQuotedWildcardsAndEscapedIdentifiers() {
        assertEquals(new GrantSummary.Target("a`b", "c`d"), GrantSummary.target("`a``b`.`c``d`"));
        assertEquals(new GrantSummary.Target("*", null), GrantSummary.target("`*`.*"));
        assertEquals(new GrantSummary.Target("data", "*"), GrantSummary.target("`data`.`*`"));
        assertNull(GrantSummary.target("*.*"));
    }
}
