# Validation: Server Management 0.5.2

Validated locally on 2026-11-05 against DataGrip 2026.2.6.1, build 262.11879.103, Java 25 and Gradle 9.8.2.

130 tests passed, zero failures. The new permission regressions select SELECT, INSERT and UPDATE together, confirm immediate draft SQL without executing anything, require Review before Apply, then apply three statements and one FLUSH using a fake backend. A blank table and the default * target the schema; a named table remains explicitly quoted for multiple revokes. Existing account, role, global-grant, identity, concurrency and partial-failure checks passed.

Automatic process refresh is off by default, starts with a ten-second interval and accepts five to 300 seconds. A non-repeating Swing timer schedules the next read only after completion and only while the page is showing. Tests cover interval changes, hidden-page suppression, no overlapping reads, pausing on timeout, safe error messages and stopping on disposal. Existing process filtering and cancellation regressions passed.

Connection-opening tests verify that a timed-out opening is canceled, a connection returned late is closed, and a successful connection stays owned by its caller. Production connection creation uses the same helper with a five-second wait budget and cancels its SDK progress indicator on timeout/interruption. Monitoring statements request a five-second JDBC query timeout; account-management statements keep their 30-second setting. The saved data-source, credentials, SSH and TLS configuration is reused without modification. Authentication dialogs count toward the opening budget. The client wait limit is not a promise that every driver immediately terminates network activity.

Management now creates one virtual editor file per exact source ID and reuses that file for subsequent opens. A file's source ID is immutable, and its editor rejects rebinding to a different source. The explorer-follow listener from 0.5.1 was removed deliberately: clicking another source does not change an open server tab. The toolbar action implements the SDK right-alignment marker and retains its last anchor in the Database Explorer toolbar group.

Rendered Swing preview inspection confirmed the multi-checkbox editor, Schema and optional Table fields, removal of Scope, and the SQL review area. Native smoke reached a separate named Server tab for the blue synthetic source in an isolated IDE. Further automated mouse checks were interrupted by detected user input and inconsistent background captures, so two-source tab reuse and final toolbar pixel position were not confirmed through Computer Use in this iteration. No daily-use IDE or real database was changed. The isolated IDE is no longer running.

Build and plugin structure checks passed. Plugin Verifier reported Compatible for the final package against DB-262.11879.103, with no deprecated or internal API usage. The two existing experimental ColorBunch usages remain for native source colors. The public right-alignment marker introduced no additional warnings.

The previous navigation suite remains in place: 50 cycles of management pages, 20 cycles of nested account tabs with a pending review, recovery after construction/read failures, stale-result rejection and idempotent disposal. The SELECT builder is unchanged and its existing tests passed.

AWS IAM login integration was discussed and clarified as database authentication, rather than S3 or other service permissions. It is not implemented in this package and no AWS policy or database authentication method was changed. The existing AWS Toolkit supports IAM/Secrets Manager connections; a future management flow can review rds-db:connect access alongside MySQL grants. Table grants continue to be MySQL permissions.

Install artifact: artifacts/datagrip/server-management-0.5.2.zip and its SHA-256 file, ignored by Git. Previous packages are archived. Plugin ID remains io.github.lucasbp.datagrip-toolkit and vendor remains Lucas Passos. No push or GitHub Release was made in this iteration. Real-server reads, TCP/SSH/TLS variations, authentication prompts and privilege application require authorized homologation.
