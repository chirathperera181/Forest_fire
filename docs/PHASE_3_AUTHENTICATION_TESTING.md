# Phase 3 - Authentication & Authorization Testing

## Scope
This document covers Phase 3 (Authentication and Authorization) for the Wildfire Forest Fire Reporting and Detection System.

- Backend: Spring Boot REST API (local)
- Desktop client: JavaFX (login screen -> main screen)
- Auth: Stateless JWT (Bearer token), Spring Security
- DB: PostgreSQL (wildfire_db) for real runtime; H2 for automated tests

## 1. Prerequisites
- JDK 21
- Maven wrapper (.\mvnw.cmd)
- PostgreSQL (real runtime only)

## 2. Configure environment variables
Set required variables (PowerShell example):

`powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/wildfire_db"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_password"

# REQUIRED: strong random secret (>= 32 bytes). Do not commit real secrets.
$env:JWT_SECRET="replace-with-a-long-random-secret-at-least-32-bytes"
$env:JWT_EXPIRATION_MS="900000"   # optional, default 15 minutes
$env:SERVER_PORT="8080"           # optional
$env:API_BASE_URL="http://localhost:8080" # optional (JavaFX client)
`

Generate a random secret (PowerShell):
`powershell
[Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }) -as [byte[]])
`

Notes:
- The app fails to start if JWT_SECRET is missing/too short (secure-by-default).
- Tokens are short-lived (default 15 min). Logout revokes the token in-memory for the running server process (limitation: revocations are not shared across instances and are lost on restart).

## 3. Create the database (real runtime)
`sql
CREATE DATABASE wildfire_db;
`

## 4. Start the application
`powershell
.\mvnw.cmd javafx:run
`
This starts Spring Boot (once) and opens the JavaFX login window. The local API base URL is http://localhost:8080 by default.

## 5. Safe initial administrator bootstrap (no public admin endpoint)
There is intentionally **no** unauthenticated/public endpoint for creating admins and **no** default admin password.

Use a one-time local bootstrap via an admin-only API call performed from a trusted local session. Recommended safe procedure:

1. Start the app with PostgreSQL configured.
2. Create the first ADMIN directly in the local database using a password hash generated locally (never store plain text in scripts committed to source). Example SQL template (replace values):

`sql
-- Generate a PBKDF2 hash using the project's PasswordHasher from a local, trusted Java snippet,
-- then insert the hash. Do NOT use a known/default password.
INSERT INTO users (full_name, email, password_hash, role, account_status, created_at, updated_at)
VALUES ('System Administrator', 'admin@wildfire.local', '<PBKDF2_HASH_FROM_PASSWORD_HASHER>', 'ADMIN', 'ACTIVE', NOW(), NOW());
`

To generate <PBKDF2_HASH_FROM_PASSWORD_HASHER> locally (trusted machine only), run a small JShell/Java snippet using the project class:
`powershell
# Example (run from project root after compile):
# jshell --class-path "target/classes"  (then call PasswordHasher.hash("your-strong-password"))
`

3. Log in as that ADMIN via the JavaFX login screen or Postman.
4. Use POST /api/users (ADMIN token required) to create other users with appropriate roles.

Security note: do not share or commit the admin password/hash.

## 6. Postman testing

### 6.1 Login
- **POST** http://localhost:8080/api/auth/login
- Headers: Content-Type: application/json
- Body:
`json
{
  "email": "admin@wildfire.local",
  "password": "YourStrongPassword"
}
`
- Success (200):
`json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "userId": 1,
  "fullName": "System Administrator",
  "email": "admin@wildfire.local",
  "role": "ADMIN"
}
`
- Invalid credentials (401): generic message (does not reveal if email exists).
- Inactive/Suspended (403): account-status message.

### 6.2 Current user
- **GET** http://localhost:8080/api/auth/me
- Header: Authorization: Bearer <jwt>
- Success (200):
`json
{
  "userId": 1,
  "fullName": "System Administrator",
  "email": "admin@wildfire.local",
  "role": "ADMIN",
  "accountStatus": "ACTIVE"
}
`

### 6.3 Logout
- **POST** http://localhost:8080/api/auth/logout
- Header: Authorization: Bearer <jwt> (optional; endpoint is idempotent)
- Success (200):
`json
{ "message": "Logged out successfully." }
`
After logout the token is revoked (in-memory) and protected requests with it return 401.

### 6.4 Protected user-management endpoints (ADMIN only)
Include Authorization: Bearer <admin-jwt>.

- Create user: **POST** /api/users (201)
`json
{
  "fullName": "Reporter One",
  "email": "reporter1@wildfire.local",
  "password": "TempPass123!",
  "role": "REPORTER",
  "accountStatus": "ACTIVE"
}
`
- List users: **GET** /api/users (200)
- Get by id: **GET** /api/users/{id} (200)
- Update: **PUT** /api/users/{id} (200)
- Change role: **PATCH** /api/users/{id}/role (200) body: { "role": "FOREST_OFFICER" }
- Change status: **PATCH** /api/users/{id}/status (200) body: { "accountStatus": "SUSPENDED" }

### 6.5 Unauthorized / forbidden checks
- No token -> protected endpoint: **401** Authentication is required.
- REPORTER/FOREST_OFFICER/MONITORING_OFFICER token -> /api/users/**: **403** Access denied.
- Invalid/expired/malformed token: **401**.
- Revoked (logged-out) token: **401**.

## 7. Automated tests
Run:
`powershell
.\mvnw.cmd clean test
`
Tests use H2 (no PostgreSQL required) and a test-only JWT secret from src/test/resources/application.properties.
