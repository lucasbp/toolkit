# Server Management

DataGrip plugin by **Lucas Passos** for managing MySQL/Aurora servers and building everyday SELECT statements. This module belongs to the public [lucasbp/toolkit](https://github.com/lucasbp/toolkit) monorepo. Nuria/RSD integrations are maintained separately.

## Server workspace

Open Server Management from the Database Explorer toolbar action immediately after Data Source (Properties) or the context menu directly below Properties. The submenu provides Server Info, Processes and User Accounts shortcuts. Each connection opens its own central editor tab using Server [source]. Names longer than 36 Unicode characters are abbreviated in the middle, preserving their beginning and final 12 characters. Hover shows the complete name; source identity is never truncated. Opening the same source again reuses its tab. Source identifiers, rather than display names, determine tab identity. Selecting another connection in Database Explorer does not change an already open management tab; invoke Server Management to open that connection's tab. There is no duplicate connection picker. With no valid target, the page directs you to Database Explorer.

The workspace has three pages: Overview, Processes and Users & Access. Overview highlights uptime, connections, active threads and server mode, followed by grouped server identity, current session, configuration and activity totals. A server icon, refresh animation and timestamp distinguish checking, verified and unavailable states. Data is refreshed manually, with an initial read when the page opens. Optional metrics can fail independently without hiding core server details. Session settings come from SHOW SESSION VARIABLES; configuration and activity come from SHOW GLOBAL VARIABLES and SHOW GLOBAL STATUS. Processes reads SHOW FULL PROCESSLIST and supports local filtering and manual refresh. It does not kill sessions. Process visibility follows the authenticated account's server privileges, as documented in the [MySQL manual](https://dev.mysql.com/doc/refman/8.4/en/show-processlist.html).

Connections reuse their DataGrip colors in the list, workspace header and editor tab. Active-tab highlighting still follows the IDE theme. Services is collapsed while management is selected and restored on exit when previously visible. Existing SQL consoles stay open.

Each server retains its own initialized pages and pending reviews while its editor stays open. Failed page initialization offers Retry opening page and can recover on a later visit instead of remaining blank. Closing a server tab disposes that tab's pages; reopening creates a fresh workspace for that source. Other server tabs remain open.

Overview and Processes include Cancel refresh. Cancellation stops waiting in the UI, requests worker interruption and rejects late results from that read. It does not issue KILL or promise immediate server-side cancellation. Refresh remains available for retry after a canceled or failed read. The process filter is retained across refreshes and tab changes.

Processes also offers Auto refresh, disabled by default. The default interval is 10 seconds and can be changed from 5 to 300 seconds. The next interval begins after the previous refresh completes. Automatic reads run only while that page is showing, pause when hidden and resume when shown again. Cancel, failure and disposal stop automatic refresh. Failures require manual retry, avoiding repeated authentication or network prompts.

Opening a dedicated managed connection has a five-second wait budget, including credential/SSH/TLS setup. Timeout cancels the SDK progress indicator and closes any connection returned late. It does not change the saved data-source settings. Monitoring statements use a five-second JDBC query timeout; account-management statements retain their existing 30-second budget. Connection timeout messages suggest checking VPN, networking and the DataGrip connection. These are client wait/query limits, not a guarantee that every driver terminates its underlying network work immediately.

## Users and access

Users & Access loads accounts for the chosen connection. Search by user or host. One Permissions page combines editable global checkboxes at the top with existing schema/table grants and an inline scoped editor below. Schema is required. Table defaults to *; blank or * means all tables in that schema. Choosing a named table targets only that table. There is no separate Scope selector. Choose multiple privilege checkboxes and add all of them to the pending grant or revoke review in one click. Selecting an existing scoped grant fills the target and its recognized privileges.

Global checkboxes represent 30 common static privileges and generate only changed GRANT or REVOKE statements on *.*. They show direct grants, without expanding inherited role access. Dynamic privileges, GRANT OPTION and unsupported formats remain unchanged and can be inspected in SQL Grants. Roles have their own page. See the [MySQL privilege scope documentation](https://dev.mysql.com/doc/refman/8.4/en/grant.html).

Draft SQL appears immediately when changing global/role grants or adding/removing scoped changes. Draft generation uses the loaded snapshot without opening a connection or executing SQL. It does not enable Apply. Review changes validates the plan; Apply re-reads state before executing. Changing the draft invalidates a previously reviewed plan.

Global and scoped choices are independent. The editor does not suppress a schema grant because the account also has the same privilege globally. Unchanged checkboxes generate no statements, and clearing one privilege does not issue REVOKE ALL. Existing quoting, exact account identity and review safeguards apply to both scopes.

Edit user prepares identity, login-lock and server-generated password changes. External authentication methods are preserved. Role changes are explicit and default roles are reviewed separately. Changes are reviewed before Apply, then the account state is read again to detect concurrent changes. Statements execute sequentially without a promise of atomic DCL rollback. Partial failures report confirmed progress and do not retry automatically.

Run FLUSH PRIVILEGES after applying changes is selected by default. A flush failure is reported separately from confirmed account changes. Generated passwords are displayed once and are not written to SQL history by the plugin. Server-generated passwords require MySQL 8.0.18 or a compatible Aurora version.

## Build SELECT inside the SQL console

Use Build SELECT on a connected MySQL/Aurora console toolbar or editor context menu. The form opens inside the SQL editor and uses that console's exact connection. Search and select a table from DataGrip metadata, choose columns, an optional typed equality filter, ordering and a limit (1000 by default, maximum 2000). Count also respects the filter. Insert SELECT into console appends and selects the generated statement without executing it or replacing existing SQL. Close restores the original editor header.

Refresh DataGrip introspection if tables or columns are missing. Identifiers are quoted; text filters use hexadecimal UTF-8 literals. A changed or removed console connection blocks insertion until the form is reopened.

## Build and install

Build baseline: DataGrip 2026.2.6.1, build 262.11879.103, Java 25, Gradle Wrapper 9.8.2 and IntelliJ Platform Gradle Plugin 2.19.0. The minimum supported build remains 262.11879. There is no until-build cap, so a new IDE branch is not rejected solely by its number. This does not guarantee compatibility with unknown future APIs. The pipeline verifies the baseline and latest stable DataGrip from the official JetBrains release feed, both before packaging release assets and on a weekly schedule. It compiles against the oldest supported SDK to preserve backward compatibility.

Run build.ps1 with optional LocalIdePath, JdkPath and ArtifactDirectory arguments. Tests, structural checks and packaging run before the script copies the exact current ZIP and SHA-256 to artifacts/datagrip in the main checkout, including when building from a worktree. That folder is Git-ignored. Current package: server-management-0.5.4.zip. Older install packages are archived.

Install the ZIP without extracting it using Settings > Plugins > gear > Install Plugin from Disk, then restart when requested. The plugin ID remains io.github.lucasbp.datagrip-toolkit, so this updates the previous installation. The display name and vendor are Server Management and Lucas Passos. The package is not Marketplace-signed.

The workflow tests, packages and verifies compatibility. A matching datagrip-v* tag publishes the installable ZIP and checksum as a prerelease asset. This 0.5.4 package is currently local; it has not been published to GitHub in this iteration. See [validation](docs/VALIDATION.md) for current evidence and limits.
