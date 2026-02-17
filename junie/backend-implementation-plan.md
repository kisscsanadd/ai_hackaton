### Vacation Management System: Refined Backend Implementation Plan

This document outlines a highly iterative, step-by-step blueprint for building the backend of the Vacation Management System. The implementation is broken down into small, safe chunks designed for code-generation LLMs, emphasizing Test-Driven Development (TDD) and incremental integration.

---

### Project Blueprint (Iterative Chunks)

#### Phase 0: Initial Configuration & Infrastructure
*   **Step 0: Project Baseline** (H2 for testing, Liquibase master, Testcontainers, OSIV disabled, Actuator, and Package Structure)

#### Phase 1: Core Logic & Date Utilities
*   **Step 1: Date Utility Foundation** (Is weekend, Get quarter, Pro-rating multiplier)
*   **Step 2: Basic Entitlement Engine** (Age-based calculation)
*   **Step 3: Advanced Entitlement Engine** (Child bonuses and disability additions)

#### Phase 2: Persistence Layer
*   **Step 4: User & Profile Schema** (Liquibase migrations and JPA entities for User/Profile)
*   **Step 5: Holiday & Request Schema** (Liquibase migrations and JPA entities for Holidays/Requests)
*   **Step 6: Data Repository Layer** (Repositories and initial Service-to-DB wiring)

#### Phase 3: Authentication & Onboarding
*   **Step 7: Security Foundation** (Spring Security, JWT, and Login)
*   **Step 8: Admin Invitation Flow** (User creation in PENDING state, token generation)
*   **Step 9: Onboarding & Profile Completion** (Password setting, status update, profile validation)

#### Phase 4: Vacation Request Workflow
*   **Step 10: Workday Calculation Service** (Excluding weekends and DB-stored holidays)
*   **Step 11: Request Submission Logic** (Validation for balance and overlaps)
*   **Step 12: Admin Workflow** (Approval/Rejection endpoints and audit trails)

#### Phase 5: Dashboard & System Maintenance
*   **Step 13: Vacation Balance API** (Aggregated data for sidebar/dashboard)
*   **Step 14: System Maintenance** (Yearly reset scheduled task and Admin extra days)
*   **Step 15: Documentation & Final Polish** (Swagger/OpenAPI and Global Error Handling)

---

### Implementation Prompts

The following prompts are designed for an LLM to implement the backend iteratively. Each prompt assumes the previous ones have been completed.

#### Prompt 0: Project Baseline & Infrastructure
`Task: Configure the project baseline for development and testing.`

`Context: The Spring Boot skeleton is initialized but needs database and infrastructure configuration to support the implementation plan. We need a local PostgreSQL instance for development.`

`Steps:`
1. `Add H2 database (scope: test), Testcontainers PostgreSQL, and Spring Boot Actuator dependencies to pom.xml.`
2. `Create an empty Liquibase master changelog file (db.changelog-master.yaml) in src/main/resources/db/changelog/.`
3. `Create a docker-compose.yml file in the root directory to run a PostgreSQL container (image: postgres:16-alpine, db: hackaton, user: postgres, password: postgres, port: 5432:5432).`
4. `Configure application.properties: set spring.datasource.url=jdbc:postgresql://localhost:5432/hackaton, spring.datasource.username=postgres, spring.datasource.password=postgres, spring.jpa.open-in-view=false, and expose essential actuator endpoints (/health, /info, /metrics).`
5. `Create the initial package structure under kiss.csanad.hackaton: util, service, repository, model, dto, controller, and config. Ensure Spring components use package-private visibility where possible.`
6. `Verify that the application starts and HackatonApplicationTests passes.`

#### Prompt: PostgreSQL Container Setup
`Task: Create a PostgreSQL server running in a Docker container using Docker Compose.`

`Context: We need a reliable PostgreSQL database for the hackaton project. The credentials and connection details must be consistent between the container and the Spring Boot application.`

`Steps:`
1. `Create a docker-compose.yml in the project root with the following configuration:`
   - `Image: postgres:16-alpine`
   - `Container name: hackaton-db`
   - `Database name: hackaton`
   - `Username: postgres`
   - `Password: postgres`
   - `Port: 5432:5432`
   - `Volume for data persistence: postgres_data:/var/lib/postgresql/data`
2. `Update src/main/resources/application.properties to include the connection credentials:`
   - `spring.datasource.url=jdbc:postgresql://localhost:5432/hackaton`
   - `spring.datasource.username=postgres`
   - `spring.datasource.password=postgres`
3. `Run 'docker-compose up -d' to start the database.`
4. `Verify the connection using a database client or by starting the Spring Boot application.`

#### Prompt 1: Date Utility Foundation
`Task: Implement basic date utility methods for the vacation system.`

`Context: We are building a Spring Boot backend. We need a DateUtil class to handle Hungarian-specific workday logic. Follow package-private visibility for methods where appropriate.`

`Steps:`
1. `Create a DateUtil class in the util package.`
2. `Implement boolean isWeekend(LocalDate date).`
3. `Implement int getQuarter(LocalDate date).`
4. `Implement double getProRatingMultiplier(int quarter) (Q1: 1.0, Q2: 0.75, Q3: 0.5, Q4: 0.25).`
5. `Write JUnit 5 tests covering edge cases for each method.`

#### Prompt 2: Basic Entitlement Engine (Age-Based)
`Task: Implement the core age-based vacation entitlement logic.`

`Context: Age is calculated as (current_year - birth_year). Hungarian law provides days based on brackets (e.g., <25: 20d, 45+: 30d).`

`Steps:`
1. `Create a UserProfileDto record with birthYear and firstWorkDayOfYear.`
2. `Create a VacationCalculationService with calculateAgeBasedEntitlement(int birthYear, int year). Use constructor injection for dependencies if any.`
3. `Implement the age brackets according to spec.`
4. `Write tests for a user in every age bracket.`

#### Prompt 3: Advanced Entitlement Engine (Child Bonuses)
`Task: Expand the entitlement logic to include child bonuses and pro-rating.`

`Context: 1 child: +2d, 2: +4d, 3+: +7d. Disabled child: +2d each extra. Pro-rating applies based on start quarter.`

`Steps:`
1. `Update UserProfileDto to include numberOfChildren and childrenWithDisability.`
2. `Implement calculateAnnualEntitlement(UserProfileDto profile, int year) in VacationCalculationService.`
3. `Logic: (Age-based + Child bonuses) * Pro-rating multiplier. Round to nearest whole number.`
4. `Write tests for complex scenarios: mid-year start with 3 children (1 disabled).`

#### Prompt 4: User & Profile Schema
`Task: Define the JPA entities and Liquibase migrations for Users and Profiles.`

`Context: Use PostgreSQL naming conventions (snake_case).`

`Steps:`
1. `Create a Liquibase changelog for 'users' table (id, email, password, role, status, invitation_token, token_expiry).`
2. `Create a Liquibase changelog for 'user_profiles' table (user_id, birth_year, start_date, children_count, disabled_children_count, personal_disability, hazardous_work).`
3. `Create User and UserProfile JPA entities with Lombok.`
4. `Ensure a OneToOne relationship between User and UserProfile.`

#### Prompt 5: Holiday & Request Schema
`Task: Define the JPA entities and Liquibase migrations for Holidays and Requests.`

`Steps:`
1. `Create Liquibase changelogs for 'public_holidays' (id, date, name) and 'vacation_requests' (id, user_id, start_date, end_date, type, status, created_at).`
2. `Create PublicHoliday and VacationRequest JPA entities.`
3. `Write a test to verify Liquibase migrations run successfully against an H2 or TestContainers DB.`

#### Prompt 6: Data Repository Layer & Mapping
`Task: Implement repositories, MapStruct mappers, and initial service wiring.`

`Steps:`
1. `Add MapStruct dependency to pom.xml.`
2. `Create Spring Data JPA repositories for User, UserProfile, PublicHoliday, and VacationRequest.`
3. `Create MapStruct mappers to convert between Entities and DTOs (ensuring DTOs are used for API responses).`
4. `Implement a UserService using constructor injection and package-private visibility.`
5. `Update VacationCalculationService to use the UserProfile entity instead of the DTO.`

#### Prompt 7: Security Foundation
`Task: Set up Spring Security and JWT authentication.`

`Steps:`
1. `Add spring-boot-starter-security and jjwt dependencies to pom.xml.`
2. `Configure SecurityFilterChain to permit all for /api/auth/** and require auth for others.`
3. `Implement a basic AuthController with a /login endpoint that returns a JWT.`
4. `Write a test to verify that protected endpoints return 401/403 without a token. Use @SpringBootTest(webEnvironment = RANDOM_PORT).`

#### Prompt 8: Admin Invitation Flow
`Task: Implement the Admin-led user invitation logic.`

`Context: Admins invite users by email. Users are created with a random token.`

`Steps:`
1. `Implement AdminController.inviteUser(InviteDto). Use constructor injection and package-private visibility.`
2. `Logic: Create User in 'PENDING' state, generate UUID token, set expiry to current_time + 5 days.`
3. `Create a mock EmailService that logs the invitation link.`
4. `Write tests to verify token generation and user status using RANDOM_PORT.`

#### Prompt 9: Onboarding & Profile Completion
`Task: Implement password setting and profile onboarding.`

`Steps:`
1. `Implement /api/auth/set-password endpoint. Validate token, set password, and change status to 'ACTIVE'.`
2. `Add a Security Filter: If user is ACTIVE but has no profile entry, restrict access to ONLY the /api/profile (POST) endpoint.`
3. `Implement ProfileController.createProfile: Save UserProfile and allow access to the rest of the app.`
4. `Write an integration test for the full onboarding flow.`

#### Prompt 10: Workday Calculation Service
`Task: Implement a service to calculate actual workdays.`

`Context: Needs to exclude weekends and public holidays from the DB.`

`Steps:`
1. `In VacationCalculationService, implement calculateWorkdays(LocalDate start, LocalDate end, int year).`
2. `Logic: Iterate through dates, check DateUtil.isWeekend AND check if date exists in public_holidays table.`
3. `Add support for 'moved_work_days' (Saturdays that are working days) if present in DB.`
4. `Write tests comparing manual calculations with service results.`

#### Prompt 11: Request Submission Logic
`Task: Implement vacation request creation with validation.`

`Steps:`
1. `Implement VacationService.createRequest(userId, RequestDto).`
2. `Validation 1: Check for overlapping requests (any status except REJECTED) for that user.`
3. `Validation 2: Calculate requested workdays and check if remaining balance is sufficient.`
4. `Save request with 'PENDING' status.`

#### Prompt 12: Admin Workflow
`Task: Implement admin approval and rejection.`

`Steps:`
1. `Implement AdminController endpoints: GET /api/admin/vacation-requests (pending) and PUT /api/admin/vacation-requests/{id}/status.`
2. `Logic: Update status and add an optional admin note.`
3. `Ensure only users with ROLE_ADMIN can access these.`
4. `Write tests for unauthorized access and successful status transitions.`

#### Prompt 13: Vacation Balance API
`Task: Create the aggregated balance DTO for the sidebar.`

`Steps:`
1. `Create VacationBalanceDto (totalEntitlement, usedDays, pendingDays, remainingDays, sickDaysUsed).`
2. `Implement ProfileController.getBalance(userId).`
3. `Logic: Call calculation service for total, then query VacationRequestRepository for counts of approved/pending days.`
4. `Write tests to ensure arithmetic (Total - Approved = Remaining) is correct.`

#### Prompt 14: System Maintenance
`Task: Implement the Yearly Reset and Extra Days API.`

`Steps:`
1. `Implement a @Scheduled task that runs on Jan 1st: Recalculates all entitlements and resets counters.`
2. `Implement AdminController.addExtraDays(userId, extraDays, note).`
3. `Add 'admin_extra_days' table and entity to track these additions.`
4. `Update VacationBalanceDto to include these extra days in the total.`

#### Prompt 15: Documentation & Final Polish
`Task: Add Swagger/OpenAPI and Global Error Handling.`

`Steps:`
1. `Add springdoc-openapi-starter-webmvc-ui to pom.xml.`
2. `Annotate controllers with @Tag and @Operation for clear frontend contracts.`
3. `Implement a @RestControllerAdvice GlobalExceptionHandler to return consistent ProblemDetails (RFC 9457) JSON errors.`
4. `Ensure all JSON payloads use a top-level object structure and consistent naming (snake_case).`
5. `Run a final build and verify all 15 steps are integrated.`

---

### Integration and Best Practices
*   **Small Steps:** Each prompt focuses on one logical unit of work.
*   **TDD:** Every prompt includes testing requirements.
*   **Frontend-Ready:** API contracts are prioritized early for frontend integration.
*   **Safety:** Security and validation are baked into the middle steps, not bolted on at the end.
