# Week 8 — Implemented source changes (actual revision after UI V2)

This page describes the code **as revised on 30 November 2026**, not a future proposal.

| Feature | Key source modules | Verified evidence |
|---|---|---|
| Salon name + district search | `ShopController`, `BarberShopRepository` | Week 8 PostgreSQL HTTP smoke, 20/20 pre-UI-V2 result |
| Staff creation and activation | `StaffMember`, `ShopController`, `StaffMemberRepository` | JUnit Week 8 suite + 20-case HTTP smoke |
| 15-minute staff availability | `SlotCalculator`, `AvailabilityController` | 4 calculator tests, Week 8 HTTP slots/booking checks |
| Staff-aware reservations + rescheduling | `AppointmentService`, `AppointmentRepository` | 409 conflict, cross-staff 201, reschedule 200; JUnit |
| Review eligibility after booking end | `ReviewController`, `ReviewRepository` | Future reviews 409; JUnit coverage (no real attendance confirmation) |
| Browser app with register > login > discovery > booking | `static/index.html`, `static/styles.css`, `static/app.js` | Student-confirmed UI flow; UI V2 JUnit suite 27/27 |
| Owner shop listing scoped to current BARBER | `ShopController#mine`, `BarberShopRepository#findOwnedByEmail`, `SecurityConfig` | `W8_10` in post-V2 27-case JUnit suite |

**Verification boundary:** `mvn clean verify` after the UI V2 patch yielded 27 tests, no failures, no errors, `BUILD SUCCESS` on the student's Mac. The PostgreSQL 20-case HTTP smoke passed **before** the final UI V2 patch; it was not rerun in the supplied record. The student confirmed the UI opened and worked. No measured performance benchmark is asserted.

No work was done on production deployment, online payment or notifications. Per-staff shift/leave calendars and attendance verification for reviews remain future enhancements. The `Week 8` report is the single cumulative Week 1–8 revision, and the illustrative preview images are explicitly **not** live screen captures.
