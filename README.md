# HotelEase

HotelEase is a Java and React portfolio project for hotel reservations. Customers browse rooms, check dates, reserve, simulate payment, and manage bookings. Administrators manage inventory, bookings, customers, and reviews.

## Run locally

Install JDK 21, Maven 3.9+, MySQL 8, and Node.js 22.12 or later. Create an empty MySQL schema named `hotelease` and give a dedicated application user permissions on that schema.

In PowerShell, from the project root, configure the backend for this terminal. Enter the database and optional admin passwords locally. The app creates the initial administrator only when both admin variables are supplied.

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/hotelease?serverTimezone=UTC'
$env:DB_USERNAME = 'hotelease'
$env:DB_PASSWORD = Read-Host 'MySQL password' -MaskInput
$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(48))
$env:ADMIN_EMAIL = 'admin@hotelease.example'
$env:ADMIN_PASSWORD = Read-Host 'Initial admin password' -MaskInput
$env:SPRING_PROFILES_ACTIVE = 'demo'
Set-Location backend
mvn spring-boot:run
```

These commands use PowerShell 7. The `demo` profile inserts sample hotels and rooms into an empty catalog while using MySQL and Flyway. Omit the profile for an empty catalog. The development frontend proxies API requests to port 8080. Start it in another terminal.

```powershell
Set-Location D:\HotelEase\frontend
npm ci
npm run dev
```

Open [HotelEase locally](http://localhost:5173/) and check the [backend health endpoint](http://localhost:8080/actuator/health). See [.env.example](.env.example) for variable names. Export the backend variables to your shell or set them in your IDE run configuration.

## Architecture

```mermaid
flowchart LR
    Browser[React application] -->|HTTP /api| API[Spring Boot controllers]
    API --> Security[Spring Security]
    API --> Service[Booking and catalog services]
    Service --> JPA[Spring Data JPA and Hibernate]
    JPA --> DB[(MySQL 8)]
    Flyway --> DB
```

Spring Security checks a signed JWT and enforces customer and admin permissions. A CSRF token accompanies write requests because the browser authenticates with cookies. The booking transaction locks the room inventory row before checking overlaps and saving. Simulated payment changes the booking and payment together. Flyway tracks schema versions and Hibernate validates the Java mappings at startup.

## Verification

- Run `mvn test` in `backend` with Docker running for Testcontainers. Alternatively set the test datasource URL, username, password and driver with `SPRING_DATASOURCE_*` variables pointing at a disposable MySQL schema. The tests create and remove fixtures.
- Run `npm run build` and `npm audit` in `frontend`.
- For browser tests, start both servers with sample inventory, run `npx playwright install chromium`, then `npm test`. Set `HOTELEASE_TEST_BROWSER=msedge` to use a local Edge installation. Use a disposable application database for browser tests. Set HOTELEASE_TEST_ADMIN_EMAIL and HOTELEASE_TEST_ADMIN_PASSWORD locally to include the admin workflow.
- Import the [Postman collection](docs/hotelease.postman_collection.json) and keep its cookie jar enabled.

See the [phase roadmap](docs/project-plan.md), [database design](docs/database-design.md), [API documentation](docs/api-documentation.md), [free-tier deployment guide](docs/deployment-guide.md), and [interview guide](docs/interview-guide.md).

## Local screenshots

[Desktop catalog](docs/screenshots/catalog.png) · [Mobile room page](docs/screenshots/room-mobile.png)
