package io.github.lucasbp.datagriptoolkit.ui;

final class OperationErrors {
    private OperationErrors() {}
    static String message(Throwable problem, String fallback) {
        for (int depth = 0; problem != null && depth < 8; depth++, problem = problem.getCause()) {
            if (problem instanceof java.sql.SQLTimeoutException timeout) return "08001".equals(timeout.getSQLState())
                ? "Connection timed out after 5 seconds. Check your VPN, network and DataGrip connection, then retry."
                : "The database operation timed out. Check the connection and reload the state before retrying.";
        }
        return fallback;
    }
}
