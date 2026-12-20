# Mango implementation ledger

Planning 2026-12-20. Baseline 422f361. Host analysis checks test_compare.py (five cases including expected mismatches) and test_timeline.py (two tests) passed. No new Android implementation or release. See [order](03-DELIVERY.md).

| ID | State | Missing proof |
|---|---|---|
| E0 | Pending | Standalone lab and real shader |
| E1 | Pending | Controller, frame and mapping |
| E2 | Pending | Pilot menu, component proof and first pin |
| E3 | Pending | Rail, Search, edges |
| E4 | Pending | Controls, sheets and transition |
| E5 | Pending | Isolation during asset swap |
| E6 | Pending | Video conformance |
| E7 | Pending | Reproducible package and fresh independent consumer |

After GO fetch both heads, read both ledgers, run the two Python checks then gradle :glass:testDebugUnitTest :glass:assembleRelease :glass:lintDebug in a compatible SDK environment. For each step append UTC date, SHA, mode, run URL, artifact ID, measurement, negative control, issues, published pin, matching Player batch, rollback pin and exact resume command. Keep compiled, rendered, inspected and verified separate.
