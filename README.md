# SmartSeat — Event Booking & Seat Reservation System

A full-stack **Smart Event Booking & Seat Reservation System** built with **Java 17**, **Spring Boot 3**, **Spring Data JPA**, **Spring Security (JWT)**, **PostgreSQL**, and **React.js (Vite + Tailwind CSS)**.

---

## Key Features
- **Authentication & RBAC:** BCrypt password hashing, stateless JWT login/registration, and `USER` / `ADMIN` role separation.
- **Venue & Seat Layout Generator:** Admins define sections (`VIP`, `REGULAR`, `BALCONY`), rows, and seats per row; physical seats are generated automatically.
- **Event Discovery:** Public search by event title or city and filter by category (`MUSIC`, `TECH`, `SPORTS`, `COMEDY`, `THEATER`).
- **Concurrency-Safe Smart Seat Locking:** Row-level pessimistic locking (`PESSIMISTIC_WRITE`) + `@Version` optimistic locking prevent double-bookings even under simultaneous clicks.
- **10-Minute Temporary Holds & Auto-Expiry:** Selected seats lock for 10 minutes with a live countdown timer; a Spring `@Scheduled` job automatically releases unpaid expired holds.
- **Simulated Checkout & Refunds:** Test both successful and declined payments, view e-tickets, or cancel bookings for automatic seat release and refund status.

---

## Prerequisites
- **Java 17+** (`java -version`)
- **Apache Maven 3.9+** (`mvn -v`)
- **Node.js 18+** (`node -v`)
- **PostgreSQL 15+** (local installation or Docker)

---

## 1. Set Up PostgreSQL Database

Create an empty database named `smart_booking_db`:

**Option A — Using `psql` or pgAdmin:**
```sql
CREATE DATABASE smart_booking_db;
```

**Option B — Using Docker:**
```bash
docker run --name smart-booking-pg -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=smart_booking_db -p 5432:5432 -d postgres:16
```

*(Default credentials in `backend/src/main/resources/application.yml` are `postgres` / `postgres`, or set `DB_USERNAME` and `DB_PASSWORD` environment variables.)*

---

## 2. Run the Spring Boot Backend

```bash
cd backend
mvn spring-boot:run
```

- Backend API runs at: `http://localhost:8080`
- Interactive Swagger UI runs at: `http://localhost:8080/swagger-ui.html`
- **Default Local Admin Account (auto-seeded on startup):**
  - **Email:** `admin@smartbooking.com`
  - **Password:** `Admin@123`

To run the automated backend test suite (uses in-memory H2 in PostgreSQL mode):
```bash
cd backend
mvn test
```

---

## 3. Run the React Frontend

```bash
cd frontend
npm install
npm run dev
```

- Frontend runs at: `http://localhost:5173` (automatically proxies `/api` requests to `http://localhost:8080`).

---

## Quick Walkthrough to Test Everything
1. Open `http://localhost:5173` and click **Login** → sign in with `admin@smartbooking.com` / `Admin@123`.
2. Open **Admin Panel** → create a Venue (e.g., *Grand City Arena* with `VIP` and `REGULAR` sections) and publish an Event.
3. Click **Logout**, then **Sign Up** as a new customer.
4. Open the event → **Select Seats** → choose seats → **Hold Seats & Checkout**.
5. Watch the **10:00 Hold Timer**, test payment (or simulated decline), and inspect your ticket under **My Bookings**.
