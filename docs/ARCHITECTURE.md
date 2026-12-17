# EVENTO architecture

## Boundaries

React routes consume the REST API through Axios. Controllers validate request DTOs and return response DTOs. Services own domain rules and authorization checks involving business records. Repositories provide JPA access with Hibernate over MySQL. Flyway owns schema changes and startup validates entity mappings against the migrated schema.

Spring Security checks the authenticated request and role before invoking staff or customer actions. Services also check event and reservation ownership. Accounts use BCrypt and one-way password storage. The stateless frontend sends a Basic Authorization header and clears its in-memory credentials on logout. No server login session or JWT is needed. CORS permits the configured frontend origin. The request guard requires a preflightable header on cross-origin browser mutations.

## Relational model

| Table | Key relationships and constraints |
| --- | --- |
| `users` | Unique normalized email, BCrypt hash, customer/organizer/admin role |
| `venues` | Venue type and status, positive capacity, equipment and hire price |
| `seats` | Venue FK. Unique venue/row/seat number, category and nullable price override |
| `events` | Organizer user FK. Category and status indexed for catalogue queries |
| `sessions` | Event and venue FKs. Venue/status/time index and end-after-start check |
| `reservations` | Customer and session FKs. Status, transaction total, creation time and customer/time index |
| `reservation_seats` | Composite reservation/session FK and seat FK. Per-seat price snapshot. Unique reservation/seat and unique session/active seat |
| `tickets` | One ticket per reservation line. Unique UUID, status and reservation line FK |
| `notifications` | User FK, message and creation/read times. User/time index |

```mermaid
erDiagram
  USERS ||--o{ EVENTS : organizes
  USERS ||--o{ RESERVATIONS : books
  USERS ||--o{ NOTIFICATIONS : receives
  VENUES ||--o{ SEATS : contains
  VENUES ||--o{ SESSIONS : hosts
  EVENTS ||--o{ SESSIONS : schedules
  SESSIONS ||--o{ RESERVATIONS : receives
  RESERVATIONS ||--o{ RESERVATION_SEATS : includes
  SESSIONS ||--o{ RESERVATION_SEATS : restricts
  SEATS ||--o{ RESERVATION_SEATS : allocates
  RESERVATION_SEATS ||--|| TICKETS : issues
```

The complete DDL is in [the Flyway migration](../backend/src/main/resources/db/migration/V1__schema.sql). Prices use decimal values. Session times are timezone-less database values in the configured EVENTO scheduling zone. API clients send local ISO date-times such as `2027-01-28T19:30:00` and use the same venue zone throughout a deployment.

## Scheduling and booking transactions

1. When scheduling, the service locks the owning event and target venue. With read-committed isolation, it checks for existing intervals that satisfy `existing.start < proposed.end AND existing.end > proposed.start`. The venue lock serializes concurrent scheduling requests for that venue. Adjacent sessions may share a boundary.
2. When booking, the service locks the event, session, and venue, then checks publication, venue status, session time, each seat's venue and active allocations. It calculates the total from session tier prices or seat overrides. The reservation, lines, tickets and confirmation notice commit together.
3. MySQL independently enforces uniqueness on `(session_id, active_seat_id)`. The generated `active_seat_id` is the physical seat ID for an active line and NULL once released. MySQL allows multiple NULLs in a unique index, so historical lines survive cancellation and the seat can be booked again.
4. Customer cancellation is available before session start. It releases seat allocations, invalidates tickets, records a notice and retains history. A staff cancellation of a future session or event uses the same release operation. Started sessions retain their booking history.
5. Publicly published events can be booked when they have a future scheduled session. Only draft events can be deleted. Venues and sessions with references are deactivated or cancelled to preserve history. A seat with reservation history preserves its row label, number and pricing configuration.

Use the API for scheduling and booking writes so the locking and validation rules apply. Database credentials used for Flyway need DDL permissions on the EVENTO schema.

## API conventions

| Resource | Operations |
| --- | --- |
| `/api/auth` | Register, read/update account profile, stateless logout |
| `/api/users` | Admin list, read, update role, delete accounts without history |
| `/api/venues` | Public list/details, admin CRUD, staff recommendations |
| `/api/seats` | Admin seat CRUD scoped to venues |
| `/api/events` | Public list/details and popular events, staff CRUD and status transitions |
| `/api/sessions` | Public future sessions/details and availability, staff CRUD |
| `/api/reservations` | Scoped list/details, customer creation, customer/admin cancellation |
| `/api/tickets` | Authorized ticket details and public code/status verification |
| `/api/notifications` | Account-scoped notifications and mark as read |
| `/api/dashboard/statistics` | Database analytics scoped to the administrator or organizer |

Collection endpoints support zero-based `page` and bounded `size` where applicable. Event search accepts `q`, `category`, `date`, `sort` and `upcoming`. An active query date filters scheduled sessions within that day. Staff lists request `manage=true` and apply role or owner filters as appropriate.

Successful reads and updates return `200`, creations `201`, and deletions or logout `204`. Invalid input produces `400`, missing or incorrect Basic credentials `401`, unauthorized access `403`, missing or hidden records `404`, and conflicting states or duplicate keys `409`. The API serves JSON. A request requiring only `text/xml` is rejected with `406 Not Acceptable`.

## Recommendations and analytics

Recommendations first require active status, enough seats, a free calendar day, hire price within budget and every requested equipment token. Scoring assigns 50 points for matching venue type, up to 35 points for capacity fit, and 15 points for passing the required filters. The response explains the match.

Estimated revenue sums confirmed reservation totals. Popular events rank by active seat allocations. Venue occupancy divides active allocations by configured physical seats times the number of non-cancelled sessions in scope. This ratio uses the current seating inventory. All metrics come from the database. The organizer sees only their own event data. Customer statistics derive from their own reservations.
