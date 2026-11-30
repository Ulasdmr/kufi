# Week 8 — Development and reporting log

**Date:** 30 November 2026
**Branch under development:** `week8-development`
**Publication state:** Not independently confirmed pushed at document preparation time.

## Six required development tasks

1. **Complete existing report:** This consolidated Week 1–8 report revises the earlier consolidated report and updates it for implemented staff, availability, rescheduling, reviews, UI V2 and post-V2 27/27 JUnit result. Its evidence boundaries are explicit.
2. **Verify technical consistency:** Requirement-to-module and test statuses in `REQUIREMENTS_TRACEABILITY.csv`; incomplete NFRs are labeled partial/not tested.
3. **Finalize visual evidence:** Source-generated Graphviz diagrams plus six **illustrative UI previews using example/mock data**. Real user-machine browser screenshots remain outstanding, not falsely claimed.
4. **Professional README:** Root README describes authentication, roles, architecture, setup, test commands, usage and current limitations; no obsolete claim that frontend is missing.
5. **Organize GitHub:** Proposed commit contains only code, documentation and useful evidence; excludes secrets and personal how-to-chat notes. Actual push must be done from the user's Mac.
6. **Prepare Week 9:** The remaining work is demo rehearsal, final real screenshots, post-V2 HTTP retest, load testing if assessed, git/secrets audit and final paper revisions.

## Important verified observations

- Java/JUnit on Mac **after UI V2**: 27/27, zero errors/failures, BUILD SUCCESS.
- Week 8 feature API smoke on Docker PostgreSQL **before UI V2**: 20/20 PASS, zero failures.
- UI V2: student reported it opens and functions; manual assessment only.
- JPA/Hibernate errors during initial Week 8 development were fixed and regression tests re-run.

## Git references

Week 7 baseline commit `d18ab7a` was successfully pushed to `week7-integration`; Week 8 branch commit SHA requires confirmation after push.

## Not completed / for Week 9

Load test p95, real browser screenshot files, production migration, real notification/payment integrations, independent clean-room deployment. Any future changes to evidence results must be based on actual terminal output.
