package io.github.lucasbp.datagriptoolkit.mysql;

import java.util.ArrayList;
import java.util.List;

public final class ServerMonitor {
    private ServerMonitor() {}

    public static SqlExecutor.QueryResult overview(SqlExecutor executor) throws Exception {
        var server = executor.query("SELECT @@hostname AS server_hostname, @@port AS server_port, VERSION() AS version, @@version_comment AS edition, DATABASE() AS current_schema, CURRENT_USER() AS authenticated_account, CONNECTION_ID() AS connection_id, @@read_only AS read_only, @@max_connections AS max_connections");
        if (server.rows().size() != 1 || server.rows().getFirst().size() != server.columns().size()) throw new IllegalStateException("The server returned incomplete information.");
        var rows = new ArrayList<List<String>>();
        for (int i = 0; i < server.columns().size(); i++) {
            rows.add(java.util.Arrays.asList(server.columns().get(i).replace('_', ' '), server.rows().getFirst().get(i)));
        }
        append(executor, rows, "SHOW GLOBAL VARIABLES WHERE Variable_name IN ('version_compile_os', 'version_compile_machine', 'character_set_server', 'collation_server', 'time_zone', 'system_time_zone', 'sql_mode')", "Configuration");
        append(executor, rows, "SHOW SESSION VARIABLES WHERE Variable_name IN ('autocommit', 'transaction_isolation', 'tx_isolation')", "Session settings");
        append(executor, rows, "SHOW GLOBAL STATUS WHERE Variable_name IN ('Uptime', 'Threads_connected', 'Threads_running', 'Max_used_connections', 'Connections', 'Questions', 'Slow_queries', 'Bytes_received', 'Bytes_sent')", "Activity metrics");
        return new SqlExecutor.QueryResult(List.of("Property", "Value"), rows);
    }

    private static void append(SqlExecutor executor, List<List<String>> rows, String sql, String section) {
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
        try {
            for (var row : executor.query(sql).rows()) {
                if (row.size() < 2 || row.getFirst() == null) throw new IllegalStateException("Incomplete server metrics.");
                rows.add(java.util.Arrays.asList(row.getFirst().toLowerCase(java.util.Locale.ROOT).replace('_', ' '), row.get(1)));
            }
        } catch (java.util.concurrent.CancellationException problem) { throw problem; }
        catch (Exception problem) {
            if (problem instanceof InterruptedException) Thread.currentThread().interrupt();
            if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
            rows.add(List.of(section.toLowerCase(java.util.Locale.ROOT) + " status", "Unavailable with this connection"));
        }
    }

    public static SqlExecutor.QueryResult processes(SqlExecutor executor) throws Exception {
        return executor.query("SHOW FULL PROCESSLIST");
    }
}
