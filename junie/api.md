# Vacation Management System API Documentation

This document describes the REST API endpoints for the Vacation Management System.

## Base URL
`http://localhost:8080`

## Authentication
The API uses JWT-based authentication. Most endpoints require the `Authorization` header with a Bearer token.

```http
Authorization: Bearer <your_jwt_token>
```

---

## 1. Authentication Endpoints

### Login
Authenticates a user and returns a JWT token.

- **URL:** `/api/auth/login`
- **Method:** `POST`
- **Auth required:** No
- **Request Body:**
  ```json
  {
    "email": "user@example.com",
    "password": "yourpassword"
  }
  ```
- **Success Response:**
  - **Code:** 200 OK
  - **Content:**
    ```json
    {
      "token": "eyJhbGciOiJIUzI1NiJ9..."
    }
    ```

### Set Password
Sets a new password using an invitation token (used during onboarding).

- **URL:** `/api/auth/set-password`
- **Method:** `POST`
- **Auth required:** No
- **Request Body:**
  ```json
  {
    "token": "invitation-token-uuid",
    "password": "new-secure-password"
  }
  ```
- **Success Response:**
  - **Code:** 200 OK

---

## 2. Profile Endpoints

### Create Profile
Creates the user profile details required for vacation calculation. This is typically done once after onboarding.

- **URL:** `/api/profile`
- **Method:** `POST`
- **Auth required:** Yes
- **Request Body:**
  ```json
  {
    "birthYear": 1990,
    "firstWorkDayOfYear": "2024-01-01",
    "numberOfChildren": 2,
    "childrenWithDisability": 0
  }
  ```
- **Success Response:**
  - **Code:** 200 OK
  - **Content:** `UserProfileDto` object.

### Get Vacation Balance
Returns the current vacation balance summary for the authenticated user.

- **URL:** `/api/profile/balance`
- **Method:** `GET`
- **Auth required:** Yes
- **Success Response:**
  - **Code:** 200 OK
  - **Content:**
    ```json
    {
      "totalEntitlement": 29,
      "usedDays": 5,
      "pendingDays": 2,
      "remainingDays": 22,
      "sickDaysUsed": 0
    }
    ```

---

## 3. Vacation Request Endpoints

### Create Vacation Request
Submits a new vacation request.

- **URL:** `/api/vacation-requests`
- **Method:** `POST`
- **Auth required:** Yes
- **Request Body:**
  ```json
  {
    "startDate": "2024-07-01",
    "endDate": "2024-07-05",
    "type": "VACATION"
  }
  ```
- **Success Response:**
  - **Code:** 200 OK
  - **Content:** `VacationRequestDto` object.
- **Error Responses:**
  - **400 Bad Request:** If dates are invalid or balance is insufficient.
  - **409 Conflict:** If request overlaps with an existing one.

---

## 4. Administrative Endpoints

### Invite User
Invites a new user by email. Generates an invitation link sent via email (or returned in logs/DB).

- **URL:** `/api/admin/users/invite`
- **Method:** `POST`
- **Auth required:** Yes (Role: ADMIN)
- **Request Body:**
  ```json
  {
    "email": "newuser@example.com"
  }
  ```
- **Success Response:**
  - **Code:** 201 Created
  - **Content:** `UserDto` object.

### Add Extra Days
Adds manual extra vacation days to a specific user.

- **URL:** `/api/admin/users/{userId}/extra-days`
- **Method:** `POST`
- **Auth required:** Yes (Role: ADMIN)
- **Request Body:**
  ```json
  {
    "extraDays": 2,
    "note": "Bonus for project completion"
  }
  ```
- **Success Response:**
  - **Code:** 201 Created
  - **Content:** `AdminExtraDaysDto` object.

---

## Data Models (DTOs)

### UserProfileDto
```json
{
  "birthYear": 1990,
  "firstWorkDayOfYear": "2024-01-01",
  "numberOfChildren": 2,
  "childrenWithDisability": 0
}
```

### VacationRequestDto
```json
{
  "id": 1,
  "userId": 1,
  "startDate": "2024-07-01",
  "endDate": "2024-07-05",
  "type": "VACATION",
  "status": "PENDING",
  "adminNote": null,
  "createdAt": "2024-02-06T12:00:00"
}
```

### VacationBalanceDto
```json
{
  "totalEntitlement": 29,
  "usedDays": 5,
  "pendingDays": 2,
  "remainingDays": 22,
  "sickDaysUsed": 0
}
```

### UserDto
```json
{
  "id": 1,
  "email": "user@example.com",
  "role": "USER",
  "status": "PENDING",
  "tokenExpiry": "2024-02-07T12:00:00"
}
```

### AdminExtraDaysDto
```json
{
  "id": 1,
  "userId": 1,
  "extraDays": 2,
  "note": "Bonus",
  "year": 2024,
  "createdAt": "2024-02-06T12:00:00"
}
```
