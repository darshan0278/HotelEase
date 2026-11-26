# HotelEase – Hotel Booking Management System

A professional full-stack hotel booking application built with **Java 21 + Spring Boot 3 + React.js + MySQL 8**.

## Project Structure

```
HotelEase/
├── backend/           ← Spring Boot Maven project
├── frontend/        ← React + Vite + Tailwind CSS project
├── .gitignore       ← Git exclusions
├── .env.example     ← Environment variables template
├── README.md        ← This file
```

## Prerequisites

Ensure you have the following installed:

- **Java 21** (LTS) – https://adoptium.net/
- **Maven 3.9+** – https://maven.apache.org/
- **MySQL 8.0+** – https://dev.mysql.com/downloads/mysql/
- **Node.js 20+ (LTS)** – https://nodejs.org/
- **VS Code** or **IntelliJ IDEA** (recommended)

## Running the Backend

1. Navigate to the backend folder:
   ```bash
   cd backend
   ```

2. Build and run with Maven:
   ```bash
   mvn spring-boot:run
   ```

   Or using your IDE:
   - IntelliJ: Open `HoteleaseApplication.java` → Run 'main' method
   - VS Code: Use the "Spring Boot" extension and click the play button

3. The backend will start at **http://localhost:8080/api**

4. Verify it's running:
   - Visit: **http://localhost:8080/api/actuator/health** → should return `{"status":"UP"}`
   - MySQL database `hoteleas_db` will be created automatically on first run

### Environment Variables (Optional)

You can override the defaults by creating a `.env` file in the `backend` folder:

```env
DB_URL=jdbc:mysql://localhost:3306/hoteleas_db?createDatabaseIfNotExist=true&useSSL=false
DB_USERNAME=root
DB_PASSWORD=your_mysql_password
JWT_SECRET=your-super-secret-key-min-32-chars-for-hs256-algorithm
```

The `.env.example` file shows the available variables. **Never commit `.env` files to Git.**

## Running the Frontend

1. Navigate to the frontend folder:
   ```bash
   cd frontend
   ```

2. Install dependencies (if not already installed):
   ```bash
   npm install
   ```

3. Start the development server:
   ```bash
   npm run dev
   ```

   The frontend will start at **http://localhost:5173**

### Environment Variables

The frontend reads `VITE_API_BASE_URL` from the `.env` file. The default is `http://localhost:8080/api`.

Create a `.env` file in the `frontend` folder:

```env
VITE_API_BASE_URL=http://localhost:8080/api
```

## Running Both Together

**Option 1: Run separately**
- Terminal 1: `cd backend && mvn spring-boot:run` (port 8080)
- Terminal 2: `cd frontend && npm run dev` (port 5173)

**Option 2: Use a task runner** (future improvement)

## Database Setup

1. Install MySQL 8.0+
2. The application will auto-create the database `hoteleas_db` on first run
3. If you prefer to create it manually:
   ```sql
   CREATE DATABASE hoteleas_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

4. Run Flyway migrations automatically on startup (V1 through V7 from Stage 2)

## Technology Stack

| Layer | Technology |
|-------|-----------|
| **Frontend** | React 18, Vite, Axios, Tailwind CSS |
| **Backend** | Java 21, Spring Boot 3, Spring Data JPA, Spring Security, JWT |
| **Database** | MySQL 8 |
| **Build Tools** | Maven (backend), npm/vite (frontend) |
| **Testing** | JUnit 5, Mockito, Postman |

## License

This project is for educational and portfolio purposes.