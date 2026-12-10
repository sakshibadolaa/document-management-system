# Document Management System

A RESTful Document Management System built using Java, Spring Boot, Spring Security, JWT, PostgreSQL, and Docker.

## Features

- User registration and authentication using JWT
- Secure password hashing with BCrypt
- Role-independent authenticated user access
- Document upload, download, and deletion
- Document search and user-specific access control
- File validation and upload size restrictions
- Pagination and sorting
- PostgreSQL persistence
- Centralized exception handling
- Unit and integration testing
- Docker and Docker Compose deployment
- Container health monitoring using Spring Boot Actuator

## Technology Stack

- Java 21
- Spring Boot
- Spring Security
- JWT
- Spring Data JPA / Hibernate
- PostgreSQL
- Maven
- Docker
- Docker Compose
- JUnit / Mockito
- Postman

## Architecture

```text
Client / Postman
      |
      v
Spring Boot REST API
      |
      +-- JWT Authentication
      |
      +-- Document Services
      |
      +-- Spring Data JPA
               |
               v
          PostgreSQL

Uploaded Files --> Docker Persistent Volume

Application + Database --> Docker Compose
```

## Running the Application with Docker

### Prerequisites

- Docker Desktop
- Docker Compose

### Configuration

Create a `.env` file in the project root:

```properties
POSTGRES_PASSWORD=your_secure_database_password
JWT_SECRET=your_secure_random_secret
```

Never commit `.env` to version control.

### Start

```bash
docker compose up -d --build
```

### Check containers

```bash
docker compose ps
```

### View application logs

```bash
docker compose logs -f app
```

### Stop containers

```bash
docker compose down
```

Persistent database and uploaded files are maintained in Docker volumes.

## Health Check

```http
GET http://localhost:8080/actuator/health
```

## Authentication APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a user |
| POST | `/api/auth/login` | Authenticate and obtain JWT |
| GET/POST | `/api/auth/test/protected` | Verify authenticated access (use the method configured in the controller) |

## Document APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/documents` | Upload a document |
| GET | `/api/documents` | List documents with pagination and sorting |
| GET | `/api/documents/search` | Search user documents |
| GET | `/api/documents/{id}` | Retrieve a document, if supported by the controller |
| DELETE | `/api/documents/{id}` | Delete a document |

Authenticated endpoints require:

```http
Authorization: Bearer <JWT_TOKEN>
```

## Testing

Run unit and integration tests:

```bash
mvn test
```

## Security

- JWT-based stateless authentication
- BCrypt password hashing
- User-specific document access
- File extension and MIME validation
- Configurable upload size limits
- Externalized database and JWT secrets

## Future Enhancements

- Role-based access control
- AWS S3 document storage
- Document versioning
- Audit logging
- CI/CD pipeline
- Cloud deployment
