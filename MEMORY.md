# HotelEase project memory

Updated 2026-12-03.

- Work in `D:\HotelEase`. Continue through releases and verification without asking for routine phase approval. Preserve existing database data and use disposable schemas for testing.
- The [roadmap](docs/project-plan.md) is the reference for phase status. Local frontend and API run on ports 5173 and 8080. The isolated MySQL instance used port 33306. Java 21 and Maven 3.9.11 are available under `C:\Users\darshan\HotelEase-tools`.
- The seven Flyway migrations work on MySQL 8. Booking locks the room inventory row. Payment processing and cancellation serialize on the booking row. Simulated payment accepts an explicit result. JWT cookies require CSRF on writes.
- Cloud deployment needs account connections and live verification. Follow the [deployment guide](docs/deployment-guide.md). Keep credentials outside the repository and chat.