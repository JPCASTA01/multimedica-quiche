# Load Smoke Baseline (Report-Only)

Date: 2026-04-14
Status: scaffolded

## Critical Endpoint Candidates
- `/login` (auth throughput + lock/rate-limit behavior)
- report/export endpoints (latency and memory pressure)
- heavy list views with date filters

## Initial SLO Targets (proposed)
- p95 < 800ms for standard list/filter endpoints under smoke load
- error rate < 1%

## Next Execution Step
- Add a k6 smoke script and run in staging replica (not production first).
