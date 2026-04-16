# Policy Gates Report (Initial)

Date: 2026-04-14
Mode: report_only

## Rule Set (Initial)
- SAST findings: report only
- Dependency/CVE findings: report only
- Build compile check: mandatory visibility (non-blocking in this stage)

## Escalation Path
1. report_only
2. warn
3. block_critical

## Blocking Candidates (Future)
- Confirmed critical vulnerabilities with known exploitability.
- Build/compile failure on protected branch pipeline.
