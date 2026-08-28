# Resource Booking System

Production-oriented REST API for resource booking built with Java 17, Spring Boot 3, Spring Security 6, JWT, JPA/Hibernate, PostgreSQL, Bean Validation, Springdoc OpenAPI, JUnit 5 and Mockito.

The system allows authenticated users to view available resources and create/manage their own reservations, while administrators have full access to manage resources and reservations.

---

## Features

- JWT-based authentication
- Stateless Spring Security configuration
- Role-based access control (ADMIN and USER)
- BCrypt password hashing
- Resource CRUD operations
- Reservation CRUD operations
- Reservation ownership enforcement
- Reservation filtering by status and price range
- Pagination and sorting
- Request validation
- Reservation conflict detection
- PostgreSQL database integration
- Global exception handling
- Swagger / OpenAPI documentation
- Unit and integration testing support
- Docker and Docker Compose configuration

---

## Architecture

```text
Controller
    ↓
Service
    ↓
Repository
    ↓
Database
```

Controllers handle HTTP requests and responses.

Services contain business logic and authorization rules.

Repositories handle database access through Spring Data JPA.

DTOs are used to isolate API models from persistence entities.

Reservation ownership is enforced using the authenticated JWT principal rather than accepting a user ID from the client request.

---

## Technology Stack

- Java 17
- Spring Boot 3
- Spring Security 6
- JWT
- Spring Data JPA / Hibernate
- PostgreSQL
- MySQL support
- Bean Validation
- Springdoc OpenAPI
- Maven
- JUnit 5
- Mockito
- Docker
- Docker Compose

---

## Roles and Permissions

### USER

Users can:

- View available resources
- Create reservations
- View their own reservations
- Update their own reservations
- Delete/cancel their own reservations

Users cannot:

- Create, update or delete resources
- Access other users' reservations
- Change their role
- Promote reservation status

### ADMIN

Administrators can:

- Create resources
- View resources
- Update resources
- Delete resources
- View all reservations
- Manage reservations across users

---

## Security

The application uses stateless JWT authentication.

Security decisions include:

- Passwords are stored using BCrypt hashes.
- JWT is used for stateless authentication.
- Protected endpoints require a valid Bearer token.
- User identity for reservations is taken from the authenticated JWT principal.
- Reservation creation does not accept a `userId` from the client.
- Users can access only their own reservations.
- Ownership is checked for reservation read, update and delete operations.
- This prevents unauthorized reservation access such as IDOR/BOLA.
- Cancelled reservations cannot be modified.
- Users cannot promote reservation status.

---

## Prerequisites

Install the following before running the application locally:

- Java 17+
- Maven 3.9+
- PostgreSQL 14+
- Git

Docker is optional when running the application directly against a local PostgreSQL installation.

---

## Database Configuration

The application uses environment variables for database and security configuration.

Create a local `.env` file in the project root.

Example development configuration:

```env
DB_URL=jdbc:postgresql://localhost:5432/booking_db
DB_USERNAME=postgres
DB_PASSWORD=root

JWT_SECRET=your-long-random-secret
JWT_EXPIRATION=3600000

ADMIN_PASSWORD=Admin@12345
USER_PASSWORD=User@12345
```

### Important

Do not commit `.env` to GitHub.

The repository contains `.env.example` for documenting the required environment variables.

---

## Application Configuration

The application reads configuration using environment variables.

```properties
spring.application.name=booking-system

spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false
spring.jpa.open-in-view=false

app.jwt.secret=${JWT_SECRET}
app.jwt.expiration=${JWT_EXPIRATION:3600000}

app.seed.admin-password=${ADMIN_PASSWORD}
app.seed.user-password=${USER_PASSWORD}
```

---

## Seed Data

On application startup, the application creates default development users when they do not already exist.

### ADMIN

```text
Username: admin
Password: Admin@12345
Role: ADMIN
```

### USER

```text
Username: user
Password: User@12345
Role: USER
```

Passwords are encoded using BCrypt before being stored in the database.

The credentials above are development/test credentials only.

---

## Running the Application

### Using Maven

From the project root:

```bash
mvn clean test
```

Then:

```bash
mvn spring-boot:run
```

The application runs on:

```text
http://localhost:8080
```

---

## Authentication Flow

Authentication is performed using:

```http
POST /auth/login
```

Example request:

```json
{
  "username": "user",
  "password": "User@12345"
}
```

The response contains a JWT.

Use the returned token for protected endpoints:

```http
Authorization: Bearer <JWT>
```

---

## API Endpoints

### Authentication

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/auth/login` | Public | Authenticate and receive JWT |

### Resources

| Method | Endpoint | Role | Description |
|---|---|---|---|
| GET | `/resources` | USER / ADMIN | List resources |
| GET | `/resources/{id}` | USER / ADMIN | Get a resource |
| POST | `/resources` | ADMIN | Create a resource |
| PUT | `/resources/{id}` | ADMIN | Update a resource |
| DELETE | `/resources/{id}` | ADMIN | Delete a resource |

### Reservations

| Method | Endpoint | Role | Description |
|---|---|---|---|
| GET | `/reservations` | USER / ADMIN | List reservations |
| GET | `/reservations/{id}` | USER / ADMIN | Get a reservation |
| POST | `/reservations` | USER / ADMIN | Create a reservation |
| PUT | `/reservations/{id}` | USER / ADMIN | Update a reservation |
| DELETE | `/reservations/{id}` | USER / ADMIN | Delete/cancel a reservation |

For USER requests, reservation access is restricted to the authenticated user's own reservations.

---

## Reservation Filtering

Reservation listing supports:

- `status`
- `minPrice`
- `maxPrice`
- `page`
- `size`
- `sort`

Example:

```text
GET /reservations?status=CONFIRMED&minPrice=100&maxPrice=1000&page=0&size=10&sort=price,desc
```

---

## Reservation Rules

The application enforces the following business rules:

- `startTime` must be before `endTime`.
- Reservation start time cannot be in the past.
- The requested resource must exist.
- The requested resource must be available.
- Reservation price is copied from the selected resource.
- Clients cannot directly set the reservation price.
- New reservations are created with `CONFIRMED` status.
- Cancelled reservations do not block new bookings.
- Existing reservations are considered conflicting when:

```text
existing.startTime < requested.endTime
AND
existing.endTime > requested.startTime
```

---

## Reservation Request Example

```json
{
  "resourceId": 1,
  "startTime": "2026-09-01T10:00:00",
  "endTime": "2026-09-01T12:00:00"
}
```

The authenticated user is taken from the JWT. The client does not provide a `userId`.

---

## Validation

The application validates:

- Required request fields
- Resource existence
- Resource availability
- Reservation start/end times
- Reservation status
- Reservation price values
- Reservation ownership
- Reservation conflicts

Invalid requests and unauthorized operations are handled through application-level exception handling.

---

## Error Handling

The application provides structured error responses for situations such as:

- Invalid request data
- Authentication failures
- Authorization failures
- Missing resources
- Missing reservations
- Reservation conflicts
- Unauthorized reservation access

Example:

```json
{
  "timestamp": "2026-08-27T10:30:00",
  "status": 409,
  "error": "Conflict",
  "message": "Resource is already reserved for the requested time period",
  "path": "/reservations"
}
```

---

## Swagger / OpenAPI

Swagger UI is available at:

```text
http://localhost:8080/swagger-ui.html
```

After logging in through `/auth/login`, copy the JWT and use the **Authorize** button.

Enter:

```text
Bearer <JWT>
```

to access protected API endpoints.

---

## Testing

Run the complete test suite with:

```bash
mvn clean test
```

Tests cover important functionality such as:

- Authentication
- Role-based authorization
- Reservation ownership
- Validation
- Reservation filtering
- Pagination
- Sorting
- Reservation conflict detection

---

## Docker

The repository includes a Dockerfile and Docker Compose configuration.

### Docker Compose

With Docker installed:

```bash
docker compose up --build
```

The Docker Compose setup starts:

- PostgreSQL
- Spring Boot API

The application container connects to PostgreSQL using the Docker service name.

The database credentials configured in Docker Compose are development credentials only.

---

## Project Structure

```text
booking-system/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/example/booking/
│   │   │       ├── config/
│   │   │       ├── controller/
│   │   │       ├── dto/
│   │   │       ├── entity/
│   │   │       ├── exception/
│   │   │       ├── mapper/
│   │   │       ├── repository/
│   │   │       ├── security/
│   │   │       └── service/
│   │   │
│   │   └── resources/
│   │       └── application.properties
│   │
│   └── test/
│       ├── java/
│       └── resources/
│
├── .env.example
├── .gitignore
├── Dockerfile
├── docker-compose.yml
├── pom.xml
└── README.md
```

---

## Concurrency Consideration

The reservation overlap check is handled transactionally.

For strict high-concurrency booking guarantees, a database-level locking or exclusion strategy can be considered.

PostgreSQL can enforce non-overlapping reservations using suitable exclusion constraints and range types, or appropriate transaction isolation / pessimistic locking can be used depending on deployment requirements.

---

## Development Notes

The current configuration uses:

```properties
spring.jpa.hibernate.ddl-auto=update
```

This is suitable for development.

For production deployments, database migrations using tools such as Flyway or Liquibase are recommended.

Secrets should be provided through environment variables or a managed secrets solution rather than committed to source control.

---

## GitHub Submission

The assignment solution is maintained on the assignment-specific branch created for the Exelynt assignment.

The `.env` file containing local secrets is intentionally excluded from Git using `.gitignore`.

Only non-sensitive configuration such as `.env.example` should be committed.

---