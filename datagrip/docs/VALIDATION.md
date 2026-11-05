# Validation: Server Management 0.5.1

Validated locally on 2026-11-05 against DataGrip 2026.2.6.1, build 262.11879.103, Java 25 and Gradle 9.8.2.

124 tests passed, zero failures. Navigation regressions exercise 50 cycles of the three management pages, 20 cycles through account tabs and outer pages with a pending role edit, review and fake Apply after returning, retry after user-read failure, and recovery from page-construction failures without blank cached pages. Disposal is idempotent and deselecting all tabs is safe. Existing global/scoped privilege, identity, quoting, concurrency, partial-failure and SELECT-builder tests passed.

Monitoring regressions cover a filtered process list followed by refresh failure, retry and a tab round trip; a canceled slow read finishing after newer results; and Overview retry after failure and cancellation. All executor reads in these tests assert that they run outside the Swing event thread. No server page issues mutations. Responsive privilege layout preserves every checkbox when narrowing and widening the editor.

Overview tests retain missing optional metrics without losing core details, preserve null fields and normalized status names, and distinguish checking, verified, canceled and unavailable indicators. Rendered Swing previews with synthetic accounts and server data are generated under build/preview. Native dark-theme inspection found and corrected low-contrast secondary text and horizontal overflow of privilege checkboxes. The schema/table controls were confirmed reachable by vertical scrolling in a 1386-pixel-wide isolated IDE window.

The dashboard reads core identity, optional global configuration, session settings and global activity through the existing managed executor. No polling, background monitoring loop or process mutation was added. The refresh animation is visible only while a read is running. A failed refresh marks the connection unavailable while retaining the last displayed values and timestamp.

The unified Permissions page edits 30 common static global privileges plus the existing schema/table privilege set. Dynamic privileges, GRANT OPTION, inherited access and unsupported grant formats are not editable through these checkboxes; original SQL remains visible and unchanged. Global controls issue explicit GRANT or REVOKE on *.*. Scoped controls retain quoted schema/table targets and existing partial_revokes handling. No overlap suppression between global and schema grants was added.

Build and plugin structure checks passed. Plugin Verifier reported Compatible against DB-262.11879.103, with no deprecated or internal API usage. The two existing experimental ColorBunch usages for native connection colors remain unchanged.

Native smoke checks used an isolated DataGrip profile, safe mode and a local fixture with two synthetic MySQL sources pointing to loopback port 9, without credentials. Driver downloads were canceled. Overview, Processes, Users & Access, Permissions, Roles and SQL Grants were opened and revisited after read failures. SQL stayed active when changing explorer selection. Closing management returned to the existing SQL console; reopening displayed the selected source in a fresh management view.

Reproduced and fixed: choose blue in management, return to SQL, select purple in Database Explorer, return to management. Previously the header and management context stayed blue. With the final build, the existing management editor follows purple after the selection debounce, updating the header and native color. Source-specific page caches and pending reviews remain independent. The SQL builder implementation is unchanged and its existing unit regressions passed; no SELECT was executed during native smoke checks.

No real database, account, credential or production endpoint was used. Actual reads, privilege application, MySQL/Aurora variations and SSH/TLS behavior still require authorized homologation. No daily-use IDE was changed.

Install artifact: artifacts/datagrip/server-management-0.5.1.zip with SHA-256 alongside it, ignored by Git. Previous ZIPs are archived. Plugin ID and vendor remain io.github.lucasbp.datagrip-toolkit and Lucas Passos. This package has not been pushed or published as a GitHub Release in this iteration. The isolated IDE was stopped.
