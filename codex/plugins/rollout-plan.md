# Plugins Rollout Plan

## Stage 1 - Report Only
- SAST
- CVE
- Observability baseline
- Load smoke baseline

## Stage 2 - Warn
- Policy gates in PR (non-blocking)

## Stage 3 - Blocking (critical only)
- Block only critical findings with known exploitability.
- Keep manual override path for urgent clinical operations.

## Rules
- No plugin enables blocking mode without baseline period.
- Every plugin must publish concise backlog prioritized by severity.
