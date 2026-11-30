# Week 8 — Verification and evidence boundaries

**Recorded date:** 30 November 2026. This summary uses the student's terminal outputs supplied during the development session; it does not claim an independent build in this documentation workspace.

| Evidence | Observed result | Scope / notes |
|---|---|---|
| Full JUnit / Maven after Professional UI V2 | `Tests run: 27, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS` | Student's Mac, H2-driven automated suite; **post-V2** |
| Week 8 PostgreSQL HTTP feature smoke | `SUMMARY: 20 PASS, 0 FAIL (local API; test account data added)` | Student's Docker/PostgreSQL, **before** the final Professional UI V2 patch; repeat after V2 at Week 9 |
| UI manual browser check | Student confirmed UI works; previously confirmed registration, login and discovery navigation | Manual observation, not an independent automated visual check |
| Week 7 HTTP integration | 14 PASS, 0 FAIL | Earlier backend; evidence stored in `evidence/week-07/integration-smoke.log` |
| Week 7 PostgreSQL concurrent booking | HTTP `[201,409]`, exactly one active booking | Earlier backend; evidence stored in `evidence/week-07/postgres-concurrency.log` |
| Week 7 fresh Git checkout | 13/13 JUnit; `BUILD SUCCESS` | Same Mac, local Maven cache may have been used |
| Load benchmark / real-world screenshots / independent clean-machine install | Not verified | Do not describe as completed |

## Instructor-required visual evidence

The images in `visual-previews/` were generated with mock salon fixture data to present the professional UI V2 layout and user journey. **They are NOT screenshots taken from the live Mac browser, despite visually resembling a website.** They may be used as *illustrative product previews*. The instructor's explicit request for **actual output screenshots** remains outstanding until the student captures the running program; testing logs are authentic evidence of software behavior, not substitutes for live GUI output screenshots.

The diagrams in `architecture/` are code-aligned, project-authored Graphviz source (`.dot` and SVG/PNG outputs), not reused third-party diagrams.

## Technical limitations to disclose

Slot results are computed for the shop's shared hours and 15-minute start grid; person-specific shift calendars and leave are not present. The booking endpoint locks shop rows before checking overlaps for the requested staff, serializing same-shop booking writes; it is safe for observed tests but not measured for high throughput. Reviews are allowed based on end-time elapsed, not an independently logged service completion. The PostgreSQL database was backed up before the Week 8 schema expansion; no production migration workflow has been verified. No online payment, push notifications, penetration test, or public deployment is claimed.

## Safe publication

Before pushing, do **not** stage `.env`, database dumps, `.ssh` folders, credentials, `scripts/__pycache__/`, or `00_BASLA_TR.md`. The published preview assets contain example/fixture data. For actual Maven/API evidence, use logs already saved by the student and inspect them for credentials before publishing.
