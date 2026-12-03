# HotelEase project plan and roadmap

Updated 2026-12-03. The portfolio target is a locally verified hotel booking application with customer and admin workflows, persistent MySQL storage, and a verified free-tier deployment.

| Phase | Status | Evidence and remaining work |
| --- | --- | --- |
| 1. Planning and requirements | VERIFIED | Audited the original brief and existing architecture and API documents. Updated this roadmap and the project handoff files. |
| 2. Environment and initialization | VERIFIED | Maven 3.9.11 ran with Temurin Java 21.0.13.1. Node 22.15.0, MySQL 8.0.42 and Git were used. React and Spring Boot started locally. |
| 3. Database design and entities | VERIFIED | Flyway applied V1–V7 to a fresh MySQL schema. Hibernate validated the six entity mappings at startup. The initial database service was kept separate from the test instance. |
| 4. Authentication and authorization | VERIFIED | Registration, BCrypt hashing, login, session cookies, CSRF checks, role protection, JWT type checks and logout passed local checks. Added a Postman collection. |
| 5. Hotels and rooms backend | VERIFIED | Backend catalog tests passed. The live API returned the correct hotel search and room capacity and price filters. |
| 6. Booking and simulated payment | VERIFIED | MySQL tested competing requests and dated room capacity. Local API and browser tests covered booking, decline, approval, cancellation and simulated refund. |
| 7. Reviews and admin backend | VERIFIED | Service tests covered review eligibility, visibility, ownership, moderation and ratings. Live API checks covered administrator sign-in, dashboard revenue and customer search. |
| 8. Frontend foundation | VERIFIED | The Vite build passed. Playwright checked mobile catalog layout, protected routes and integration through the local API proxy. |
| 9. Customer frontend | VERIFIED | React routes support catalog search, room selection, availability, booking, payment, history, cancellation, profile and review submission. Playwright exercised the main reservation workflow. |
| 10. Admin frontend | IMPLEMENTED | Admin routes and customer management use the API. Admin login, dashboard and customer search were verified over HTTP. Remaining browser coverage includes all admin management screens. |
| 11. Full stack integration | VERIFIED | The frontend, backend and MySQL ran together. The local smoke checks covered cookies, business workflows and role checks. |
| 12. Complete testing | IN PROGRESS | All 76 Maven tests and both Playwright tests passed. A Postman collection is available for interactive use. The collection itself has not been run in Postman. |
| 13. Security and quality review | IN PROGRESS | Reviewed row locks, role and ownership restrictions, JWT defaults, CSRF, public review data and simulated payments. npm audit reported zero known findings. An independent backend dependency scan and broader accessibility review remain open. |
| 14. Documentation | IMPLEMENTED | README, ER diagram, API guide, Postman collection, deployment steps, screenshots and interview guide are available. |
| 15. GitHub publication | IN PROGRESS | GitHub reports the existing repository is public. The repository contains the local implementation and verification notes. |
| 16. Free tier deployment | BLOCKED | Dockerfile and provider setup instructions are ready for a trial deployment. The TiDB Cloud, Render and Vercel accounts still need connection. Docker runtime verification and hosted compatibility remain open. |
| 17. Live verification | BLOCKED | Requires public frontend and backend URLs and a live database connection. |
| 18. Portfolio and interview preparation | IMPLEMENTED | Saved the introduction, walkthrough, CV entry and practice questions. Live deployment details and interview practice depend on the public demo and the user's participation. |

## Local verification

- Backend uses Java 21 and Spring Boot 3.5.16. Maven applied the seven SQL migrations and ran the integration suite on the disposable MySQL instance at port 33306. The test runner used a separate schema.
- Frontend uses React, Vite, Axios, React Router, Bootstrap and Tailwind. The production build and Playwright browser suite passed. The browser tests cover a protected route on mobile and booking, simulated payment and cancellation.
- The API walkthrough passed 18 checks including search, availability, registration, ownership-related role checks, CSRF, payment, booking history, admin revenue, customer search, refund and logout. A separate request verified the combined room filters.
- During review, fixed a schema mismatch for four TINYINT columns, an invalid build dependency, a booking reference longer than the database column, and an invalid retry inside the same transaction. The initial service database was separate from the new disposable verification schemas.
- The app is running at `http://127.0.0.1:5173/` with backend health at `http://127.0.0.1:8080/actuator/health`.
- Use the [API guide](api-documentation.md), [deployment steps](deployment-guide.md), and [interview guide](interview-guide.md). The [database design](database-design.md) contains the entity relationship diagram.

## Remaining work

1. Connect the hosting accounts and check the Starter database with Flyway, TLS and a concurrent booking test.
2. Deploy the API and frontend, then run the complete public verification from both roles, including HTTPS, persistence, mobile layout and cold start.
3. Complete browser coverage for the administrator management screens. Run the collection in Postman and review Java dependency advisories and accessibility.

Update verification evidence after each phase. Continue in phase order. The status labels are NOT STARTED, IN PROGRESS, IMPLEMENTED, VERIFIED and BLOCKED.