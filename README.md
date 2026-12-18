# EVENTO

**[Live Demo](https://alaagaidi88.github.io/evento/)** · Reserve a seat and open a sample QR ticket. Demo data stays in this browser tab.

An event booking platform for audiences, organizers and venue managers. Choose a performance and session, reserve seats and receive printable QR tickets.

**Java 17 · Spring Boot · React · MySQL 8 · Flyway · Python**

![EVENTO landing page with opera house photography](docs/screenshots/home.png)

## Booking and availability

The same seat can be available for one session and booked for another. The [integration suite](python-client/smoke_test.py) sends two simultaneous reservations for the same seats and checks that exactly one succeeds. It then verifies the ticket, cancels the booking and checks that the seats can be reserved again.

Organizers publish events and schedule performances. Administrators manage venues, seating and user roles. A Python client and [Postman collection](postman/EVENTO.postman_collection.json) exercise the REST API independently of the React interface.

![Programme filtered by date, category and search terms](docs/screenshots/programme.png)

[Local setup](#run-locally) · [Architecture](docs/ARCHITECTURE.md) · [Integration checks](#python-client-and-integration-checks) · [Image credits](docs/IMAGES.md)

## Project structure

| Directory | Contents |
| --- | --- |
| `backend/` | Spring Boot REST API, Java 17 target, Spring Security, Spring Data JPA, Hibernate, Flyway and ZXing |
| `frontend/` | React JavaScript, Vite, Tailwind CSS, React Router, Axios and Lucide |
| `python-client/` | Python Requests CLI, sample payloads and live integration checks |
| `postman/` | Postman collection with response assertions and a complete booking scenario |
| `docs/` | Architecture, schema, API behaviour and image credits |

## Run locally

Install JDK 17 or newer, Maven 3.9+, Node.js 22 or newer, and MySQL 8.0. Python 3.10+ and Postman are optional. Run commands from the root of this project. Check `mvn -v` uses JDK 17 or newer even if another Java installation appears first on your PATH.

### 1. Start MySQL

**Existing MySQL server.** Connect as a database administrator and run the following SQL with a local password of your choice. The JDBC defaults use TCP port 3306.

```sql
CREATE DATABASE IF NOT EXISTS evento_db CHARACTER SET utf8mb4;
CREATE USER 'evento'@'localhost' IDENTIFIED BY 'replace-with-local-password';
GRANT ALL PRIVILEGES ON evento_db.* TO 'evento'@'localhost';
```

**Docker option.** Copy `.env.example` to `.env`, replace both example passwords, start Docker, and run `docker compose up -d --wait`. The MySQL container is exposed on localhost port 3307 and stores data in a named volume. Compose reads `.env` for MySQL setup. Export the database password separately in the backend terminal.

### 2. Start the API

PowerShell:

```powershell
$env:EVENTO_DB_PASSWORD = 'replace-with-local-password'
$env:EVENTO_SEED = 'true'
# For the Docker option only:
# $env:EVENTO_DB_URL = 'jdbc:mysql://127.0.0.1:3307/evento_db'
mvn -f backend/pom.xml spring-boot:run
```

Bash:

```bash
export EVENTO_DB_PASSWORD='replace-with-local-password'
export EVENTO_SEED=true
# For the Docker option only:
# export EVENTO_DB_URL='jdbc:mysql://127.0.0.1:3307/evento_db'
mvn -f backend/pom.xml spring-boot:run
```

Flyway creates the tables on first startup. Demo mode populates an empty user database with three accounts, six upcoming events, seven sessions, four venues, 320 seats and a sample reservation. Dates are relative to the **first seed run**. Staff can schedule new sessions as the programme ages.

| Role | Email | Demo password |
| --- | --- | --- |
| Administrator | `admin@evento.test` | `AdminDemo!2026` |
| Organizer | `organizer@evento.test` | `OrganizerDemo!2026` |
| Customer | `customer@evento.test` | `CustomerDemo!2026` |

For a fresh installation without demo records, leave `EVENTO_SEED=false` and supply `EVENTO_ADMIN_EMAIL` and `EVENTO_ADMIN_PASSWORD` on the first boot. Once an admin exists, remove those bootstrap variables. Customer registration assigns CUSTOMER. An administrator can grant the ORGANIZER role from **Dashboard → Users**.

### 3. Start the frontend

In another terminal:

```bash
cd frontend
npm ci
npm run dev
```

Open [EVENTO](http://localhost:5173/). Vite forwards `/api` to the backend on port 8080. Run `npm run build` for a production bundle. A web server can serve `frontend/dist` with an SPA fallback and reverse proxy `/api` to Spring Boot over the same HTTPS origin. When hosting the frontend separately, configure its API base URL and the backend's allowed frontend origin.

### Configuration

| Variable | Default | Purpose |
| --- | --- | --- |
| `EVENTO_DB_URL` | `jdbc:mysql://127.0.0.1:3306/evento_db` | MySQL JDBC address |
| `EVENTO_DB_USER` | `evento` | Database user |
| `EVENTO_DB_PASSWORD` | empty | Database password |
| `EVENTO_PORT` | `8080` | Spring Boot HTTP port |
| `EVENTO_ORIGIN` | `http://localhost:5173` | Allowed browser origin for a separate frontend |
| `EVENTO_SEED` | `false` | Seed development data on an empty database |
| `EVENTO_ZONE` | `Africa/Tunis` | Time zone for the local event schedule |
| `EVENTO_CURRENCY` | `TND` | Analytics currency metadata |
| `EVENTO_API_TARGET` | `http://127.0.0.1:8080` | Vite proxy target |
| `VITE_API_BASE_URL` | `/api` | Browser API base URL |
| `VITE_EVENTO_ZONE` / `VITE_EVENTO_CURRENCY` | `Africa/Tunis` / `TND` | Keep aligned with backend settings |

The demo credentials are public examples. Use HTTPS and private credentials outside localhost. Browser credentials are held in memory and cleared on sign-out or a full reload. HTTP Basic remains the protocol used by Swagger, Postman, the Python client and the browser.

## API and demonstration

- Open [Swagger UI](http://localhost:8080/swagger-ui.html) or the [OpenAPI JSON](http://localhost:8080/v3/api-docs). Choose **Authorize** to send HTTP Basic credentials on protected operations.
- In the web app, choose **Swan Lake**, pick a future session, select available seats, review the total, and confirm. Open a ticket and use **Print ticket**. As the customer, cancel a future reservation in the dashboard and reload the seating plan to see the seats released.
- As the organizer, create a draft, schedule a session with category prices, then publish the event. Select **Find a venue** to filter by audience, category, day, budget and required equipment.
- As the administrator, manage venues, seats and accounts. Analytics shows persisted reservation counts, occupancy, popular events and estimated revenue.
- Import [the Postman collection](postman/EVENTO.postman_collection.json). Run it in order with the Collection Runner against a seeded local database. The collection asserts success and error status codes, availability transitions, QR response, and JSON versus XML negotiation. Its booking-fixture venue is deactivated at the end.

The booking flow simulates confirmation. QR codes encode the unique ticket identifier. The public verification page accepts that identifier and displays ticket status. Staff can also use `GET /api/tickets/verify/{code}`.

## Python client and integration checks

Windows uses `py` instead of `python` if that is how Python was installed. A virtual environment is optional.

```bash
cd python-client
python -m pip install -r requirements.txt
python evento_client.py venues --search Royal
python evento_client.py events
python evento_client.py sessions --event 1
python evento_client.py --email admin@evento.test create-venue examples/venue.json
python evento_client.py --email organizer@evento.test create-event examples/event.json
python evento_client.py --email customer@evento.test reserve SESSION_ID SEAT_ID [SEAT_ID ...]
python smoke_test.py
```

Get available IDs from `GET /api/sessions/{id}/availability`. Authenticated CLI commands prompt for the password or read `EVENTO_PASSWORD`. Override the API address with `--url` or `EVENTO_API`. The smoke test uses the seeded roles, creates uniquely named fixtures in a demo database, and verifies that only one of two concurrent clients can reserve the same seats. It also exercises permissions, publishing, overlap rejection, pricing, QR, cancellation, notifications, recommendations and analytics. Run it against a disposable demo database.

See [architecture and schema](docs/ARCHITECTURE.md) for the transactional rules and [image credits](docs/IMAGES.md) for the demo visuals.
