# TicketHub - Full-Stack Ticket Reservation System

TicketHub is a responsive full-stack web application for event management
and online ticket reservations, developed using Spring Boot, MongoDB,
and vanilla JavaScript.

## Project Overview

TicketHub provides a secure platform where customers can discover events
and reserve tickets, organizers can manage events, and administrators
can manage users and monitor system statistics.

## Features

### Customer
- User registration and login
- Browse and search available events
- View ticket prices and seat availability
- Create ticket reservations
- Update existing reservations
- Cancel reservations
- View personal reservation history

### Organizer
- Create and manage events
- Update event details and ticket prices
- Manage seating capacity
- Monitor reservations for owned events

### Administrator
- Manage user accounts
- Manage events and reservations
- View system statistics
- Monitor ticket sales and reservation revenue
- Prevent unauthorized or invalid account deletion

### Additional Features
- JWT authentication
- Role-Based Access Control (RBAC)
- BCrypt password hashing
- Responsive web interface
- Dark and light themes
- Interactive seat availability indicators
- JWT Inspector and token tampering demonstration
- REST API validation and error handling
- Public HTTPS access testing using ngrok

## Technology Stack

| Layer | Technology |
|-------|------------|
| Frontend | HTML5, CSS3, JavaScript |
| Backend | Java 21, Spring Boot 3.5.8 |
| Database | MongoDB |
| Security | Spring Security, JWT, BCrypt |
| Build Tool | Apache Maven |
| API Testing | Postman, PowerShell |
| Unit Testing | JUnit 5 |
| Public Access | ngrok |

## System Architecture

```mermaid
flowchart TD
    A[Web Browser] --> B[HTML CSS JavaScript]
    B --> C[Spring Boot REST API]
    C --> D[JWT Authentication and Authorization]
    D --> E[Controllers]
    E --> F[Service Layer]
    F --> G[Repository Layer]
    G --> H[(MongoDB)]
```

## Project Structure

```text
TicketHub/
├── src/
│   ├── main/
│   │   ├── java/com/example/ticketreservation/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── exception/
│   │   │   ├── model/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   └── service/
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/
│   │           ├── index.html
│   │           └── assets/
│   │               ├── app.js
│   │               └── styles.css
│   └── test/
├── pom.xml
├── .gitignore
└── README.md
```

## Database Collections

- users
- events
- reservations

## REST API Endpoints

### Authentication

| Method | Endpoint | Access |
|--------|----------|--------|
| POST | /api/auth/register | Public customer registration |
| POST | /api/auth/login | Public |
| GET | /api/auth/me | Authenticated users |

### Events

| Method | Endpoint | Access |
|--------|----------|--------|
| GET | /api/events | Authenticated users |
| GET | /api/events/{id} | Authenticated users |
| POST | /api/events | Organizer, Admin |
| PUT | /api/events/{id} | Event owner, Admin |
| DELETE | /api/events/{id} | Admin |

### Reservations

| Method | Endpoint | Access |
|--------|----------|--------|
| POST | /api/reservations | Customer |
| GET | /api/reservations/my | Customer |
| GET | /api/reservations | Organizer, Admin |
| PUT | /api/reservations/{id} | Reservation owner, Admin |
| DELETE | /api/reservations/{id} | Reservation owner, Admin |

### Administration

| Method | Endpoint | Access |
|--------|----------|--------|
| GET | /api/admin/users | Admin |
| PUT | /api/admin/users/{id} | Admin |
| DELETE | /api/admin/users/{id} | Admin |
| GET | /api/admin/stats | Admin |

## Security Implementation

- HS384 JWT signing algorithm
- JWT expiration period of one hour
- Stateless authentication
- BCrypt password hashing
- Role-based endpoint authorization
- Event and reservation ownership validation
- Server-side input validation
- JWT signature verification
- Protection against invalid seat reservations
- Environment-based secret configuration

## Installation and Setup

### Prerequisites

- Java Development Kit 21
- Apache Maven
- MongoDB
- Git

### 1. Clone the repository

Clone this repository using its GitHub clone URL.

### 2. Configure MongoDB

Start the local MongoDB service.

Default database connection:

```text
mongodb://127.0.0.1:27017/ticket_reservation_db
```

### 3. Configure environment variables

In PowerShell, generate a secure JWT signing key:

```powershell
$bytes = New-Object byte[] 48
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
```

For the initial administrator and organizer accounts, configure
strong passwords locally without displaying them:

```powershell
$env:ADMIN_PASSWORD = [System.Net.NetworkCredential]::new(
    "", (Read-Host "Admin password" -AsSecureString)
).Password

$env:ORGANIZER_PASSWORD = [System.Net.NetworkCredential]::new(
    "", (Read-Host "Organizer password" -AsSecureString)
).Password
```

These passwords are used to initialize accounts when they do not
already exist.

Never commit actual passwords or signing secrets to GitHub.
Retain your signing key securely between application restarts
if existing JWTs need to remain valid.

### 4. Run the application

```powershell
mvn spring-boot:run
```

Open the following address in a web browser:

http://localhost:8081

### 5. Run automated tests

```powershell
mvn clean test
```

## Public HTTPS Testing

The application can be temporarily exposed for remote testing
using ngrok:

```powershell
ngrok http 8081
```

Use the generated HTTPS URL to test the application.

Close the tunnel after testing. This is a development demonstration
and is not intended as a production deployment.

## HTTP Status Codes

| Status | Description |
|--------|-------------|
| 200 | Successful request |
| 201 | Resource created |
| 204 | Successful deletion or cancellation |
| 400 | Invalid request |
| 401 | Unauthorized |
| 403 | Forbidden |
| 404 | Resource not found |
| 409 | Resource conflict or business rule violation |

## Testing

The application was tested using:

- JUnit unit tests
- Postman REST API testing
- PowerShell API testing
- Desktop browser testing
- Mobile browser testing
- JWT tampering tests
- Role-based authorization tests
- Reservation capacity validation

## Current Limitations

- Designed as an educational full-stack application.
- Uses a single application instance for coordinated seat updates.
- Does not integrate an online payment gateway.
- Public access through ngrok is intended for temporary testing.

## Future Improvements

- Online payment integration
- Email booking confirmations
- QR code tickets
- Advanced event analytics
- Production cloud deployment
- Automated CI/CD pipeline

## Author

**Romen Malinda**

University of Kelaniya

Full-Stack Software Development - Laboratory 09

## Project Status

Educational full-stack software development project.

