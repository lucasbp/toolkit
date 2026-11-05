# Server Management

DataGrip plugin by **Lucas Passos** for managing MySQL/Aurora servers and building everyday SELECT statements. This module belongs to the public [lucasbp/toolkit](https://github.com/lucasbp/toolkit) monorepo. Nuria/RSD integrations are maintained separately.

## Server workspace

Open Server Management from the Database Explorer toolbar or the context menu directly below Properties. The submenu provides Server Info, Processes and User Accounts shortcuts. Management uses one central editor tab and the native Database Explorer as its only connection selector. There is no second connection list in the management view. While the management tab is selected, choosing a different MySQL/Aurora connection, schema or table in Database Explorer switches the central view to that server and preserves each server's pending review. The explorer selection takes priority over an open SQL console. With no valid target, the page directs you to Database Explorer. While a SQL editor is selected, explorer clicks do not activate management.

The workspace has three pages: Overview, Processes and Users & Access. Overview highlights uptime, connections, active threads and server mode, followed by grouped server identity, current session, configuration and activity totals. A server icon, refresh animation and timestamp distinguish checking, verified and unavailable states. Data is refreshed manually, with an initial read when the page opens. Optional metrics can fail independently without hiding core server details. Session settings come from SHOW SESSION VARIABLES; configuration and activity come from SHOW GLOBAL VARIABLES and SHOW GLOBAL STATUS. Processes reads SHOW FULL PROCESSLIST and supports local filtering and manual refresh. It does not kill sessions. Process visibility follows the authenticated account's server privileges, as documented in the [MySQL manual](https://dev.mysql.com/doc/refman/8.4/en/show-processlist.html).

Connections reuse their DataGrip colors in the list, workspace header and editor tab. Active-tab highlighting still follows the IDE theme. Services is collapsed while management is selected and restored on exit when previously visible. Existing SQL consoles stay open.

Returning from SQL to the management tab synchronizes the currently selected Database Explorer connection. Each server retains its own initialized pages and pending reviews while the management editor stays open. Failed page initialization offers Retry opening page and can recover on a later visit instead of remaining blank. Closing management disposes its pages; reopening creates a fresh workspace.

Overview and Processes include Cancel refresh. Cancellation stops waiting in the UI, requests worker interruption and rejects late results from that read. It does not issue KILL or promise immediate server-side cancellation. Refresh remains available for retry after a canceled or failed read. The process filter is retained across refreshes and tab changes.

## Users and access

Users & Access loads accounts for the chosen connection. Search by user or host. One Permissions page combines editable global checkboxes at the top with existing schema/table grants and an inline scoped editor below. Selecting a scoped grant fills its schema, table and privilege controls. Checkboxes represent 30 common static global privileges and generate only changed GRANT or REVOKE statements on *.*. They show direct grants, without expanding inherited role access. Dynamic privileges, GRANT OPTION and unsupported formats remain unchanged and can be inspected in SQL Grants. Roles have their own page. See the [MySQL privilege scope documentation](https://dev.mysql.com/doc/refman/8.4/en/grant.html).

Global and scoped choices are independent. The editor does not suppress a schema grant because the account also has the same privilege globally. Unchanged checkboxes generate no statements, and clearing one privilege does not issue REVOKE ALL. Existing quoting, exact account identity and review safeguards apply to both scopes.

Edit user prepares identity, login-lock and server-generated password changes. External authentication methods are preserved. Role changes are explicit and default roles are reviewed separately. Changes are reviewed before Apply, then the account state is read again to detect concurrent changes. Statements execute sequentially without a promise of atomic DCL rollback. Partial failures report confirmed progress and do not retry automatically.

Run FLUSH PRIVILEGES after applying changes is selected by default. A flush failure is reported separately from confirmed account changes. Generated passwords are displayed once and are not written to SQL history by the plugin. Server-generated passwords require MySQL 8.0.18 or a compatible Aurora version.

## Build SELECT inside the SQL console

Use Build SELECT on a connected MySQL/Aurora console toolbar or editor context menu. The form opens inside the SQL editor and uses that console's exact connection. Search and select a table from DataGrip metadata, choose columns, an optional typed equality filter, ordering and a limit (1000 by default, maximum 2000). Count also respects the filter. Insert SELECT into console appends and selects the generated statement without executing it or replacing existing SQL. Close restores the original editor header.

Refresh DataGrip introspection if tables or columns are missing. Identifiers are quoted; text filters use hexadecimal UTF-8 literals. A changed or removed console connection blocks insertion until the form is reopened.

## Build and install

Target: DataGrip 2026.2.6.1, build 262.11879.103, Java 25, Gradle Wrapper 9.8.2 and IntelliJ Platform Gradle Plugin 2.19.0. The declared compatibility range is the 262 line starting at 262.11879.

Run build.ps1 with optional LocalIdePath, JdkPath and ArtifactDirectory arguments. Tests, structural checks and packaging run before the script copies the exact current ZIP and SHA-256 to artifacts/datagrip in the main checkout, including when building from a worktree. That folder is Git-ignored. Current package: server-management-0.5.1.zip. Older install packages are archived.

Install the ZIP without extracting it using Settings > Plugins > gear > Install Plugin from Disk, then restart when requested. The plugin ID remains io.github.lucasbp.datagrip-toolkit, so this updates the previous installation. The display name and vendor are Server Management and Lucas Passos. The package is not Marketplace-signed.

The workflow tests, packages and verifies compatibility. A matching datagrip-v* tag publishes the installable ZIP and checksum as a prerelease asset. This 0.5.1 package is currently local; it has not been published to GitHub in this iteration. See [validation](docs/VALIDATION.md) for current evidence and limits.
