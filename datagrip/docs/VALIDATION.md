# Validation: Server Management 0.5.0

Validated locally on 2026-11-05 against DataGrip 2026.2.6.1, build 262.11879.103, Java 25 and Gradle 9.8.2.

115 tests passed, zero failures. New regressions cover combined global and scoped reviews, applying explicit global changes followed by FLUSH, keeping overlapping global/schema choices independent, loading the inline editor from an existing table grant, parsing quoted identifiers, ignoring dynamic privileges in static checkboxes, and generating one targeted revoke when clearing one privilege from ALL PRIVILEGES. Restoring a checkbox to its original state produces no change. Global controls start disabled without a selected account and remain disabled for a read-only snapshot.

Overview tests cover missing optional metrics without losing core details, preserving null fields, normalized status names, and distinct checking, verified and unavailable indicators. Visual review used rendered Swing components with synthetic accounts and server data. Reviewed images are generated under build/preview as permissions.png and server-info.png. They are layout previews, not proof of connection to a live server.

The dashboard reads core identity, optional global configuration, session settings and global activity through the existing managed executor. No polling, background monitoring loop or process mutation was added. The refresh animation is visible only while a read is running. A failed refresh marks the connection unavailable while retaining the last displayed values and timestamp.

The unified Permissions page edits 30 common static global privileges plus the existing schema/table privilege set. Dynamic privileges, GRANT OPTION, inherited access and unsupported grant formats are not editable through these checkboxes; original SQL remains visible and unchanged. Global controls issue explicit GRANT or REVOKE on *.*. Scoped controls retain quoted schema/table targets and existing partial_revokes handling. No overlap suppression between global and schema grants was added.

Build and plugin structure checks passed. Plugin Verifier reported Compatible against DB-262.11879.103, with no deprecated or internal API usage. The two existing experimental ColorBunch usages for native connection colors remain unchanged.

The native Database Explorer selector, exact source binding, per-server cached pending reviews, native connection colors and SQL console builder remain in place. The previous 0.4.1 isolated native smoke check verified explorer switching without stealing focus from SQL. This iteration exercised the changed Swing views using fake backends and rendered previews; it did not repeat that native navigation smoke check.

No real database, account, credential or production endpoint was used. Actual reads, privilege application, MySQL/Aurora variations and SSH/TLS behavior still require authorized homologation. No daily-use IDE was changed.

Install artifact: artifacts/datagrip/server-management-0.5.0.zip with SHA-256 alongside it, ignored by Git. Previous ZIPs are archived. Plugin ID and vendor remain io.github.lucasbp.datagrip-toolkit and Lucas Passos. This package has not been pushed or published as a GitHub Release in this iteration.
