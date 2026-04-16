# PR Gates Policy

## Goal
Improve quality and security without stopping operations abruptly.

## Modes
1. report_only
2. warn
3. block_critical

## Blocking criteria (recommended)
- Critical security findings with clear remediation.
- Build broken in main branch path.

## Non-blocking at first
- Medium/low findings.
- Style-only warnings.

## Output format
- Finding
- Severity
- Affected area
- Recommended action
- Owner
