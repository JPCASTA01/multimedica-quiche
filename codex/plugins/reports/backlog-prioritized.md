# Security and Quality Backlog (Prioritized) - Updated with Definitive CVE Scan

Date: 2026-04-14
Mode: report_only

## P1 - Immediate
1. Completed: upgrade `spring-boot-starter-parent` `3.3.0 -> 3.5.13` and rerun definitive CVE scan.
2. Completed: no remaining CRITICAL/HIGH CVEs in `dependency-check-report.json` post-upgrade.
3. Completed: baseline CVE now clean (`0` findings) after validated suppressions for iText false positives.

## P2 - Next
1. Evaluate iText modernization as technical-debt workstream (non-blocking security item).
2. Completed: suppression file added for confirmed iText false positives (`CVE-2022-24196`, `CVE-2022-24197`) with owner and expiration in `codex/plugins/policies/dependency-check-suppressions.xml`.
3. Add weekly report-only CVE run and monthly remediation cadence.

## P3 - Hardening
1. Migrate inline JS hotspots to support stricter CSP over time.
2. Escalate policy gates: `report_only` -> `warn` after two stable runs.
3. Move to `block_critical` only after validated baseline and rollback playbook.

## Sources
- `dependency-check-report.json`
- `dependency-check-report.html`
- `sast-report.md`
