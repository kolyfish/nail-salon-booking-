# member-auth Specification

## Purpose

讓客人註冊與登入，並保護需要會員身分的頁面。

## Requirements

### Requirement: Customer Registration

The system SHALL allow a visitor to create a member account by submitting an email address, a password, a display name, and an optional phone number.

The system SHALL reject registration when the submitted email address already exists in the `User` table, and SHALL NOT create a duplicate account. Email comparison SHALL ignore letter case for both registration and login.

The system SHALL store the password as a bcrypt hash and SHALL NOT store the plaintext password anywhere.

#### Scenario: Successful registration

- **WHEN** a visitor submits a registration form with a unique email, a password, and a name
- **THEN** the system creates a new `User` record with a bcrypt-hashed password and the visitor is able to log in with those credentials

#### Scenario: Duplicate email rejected

- **WHEN** a visitor submits a registration form with an email that already exists in the `User` table
- **THEN** the system rejects the request, displays an error message, and does not create a second `User` record

#### Scenario: Same email with different letter case

- **WHEN** an account exists for `new@example.com` and a visitor uses `New@Example.com`
- **THEN** login succeeds with the correct password, and registration is rejected as a duplicate


<!-- @trace
source: complete-booking-flow
updated: 2026-12-29
code:
  - .agents/skills/spectra-ask/SKILL.md
  - src/main/java/com/nailsalon/booking/service/AppointmentService.java
  - .agents/skills/spectra-audit/SKILL.md
  - src/main/java/com/nailsalon/booking/dto/BookingRequest.java
  - src/main/java/com/nailsalon/booking/repository/UserRepository.java
  - .agents/skills/spectra-map/SKILL.md
  - src/main/resources/application-local.properties
  - spectra-教學.md
  - .agents/skills/spectra-review/SKILL.md
  - .github/workflows/test.yml
  - src/main/resources/templates/error.html
  - src/main/resources/templates/my-bookings.html
  - docs/CODEMAP.md
  - docs/beginner-guide.md
  - src/main/resources/application.properties
  - src/main/java/com/nailsalon/booking/dto/RegistrationForm.java
  - CLAUDE.md
  - AGENTS.md
  - src/main/java/com/nailsalon/booking/controller/AuthController.java
  - .agents/skills/spectra-apply/SKILL.md
  - .agents/skills/spectra-analyze/SKILL.md
  - .agents/skills/spectra-commit/SKILL.md
  - src/main/java/com/nailsalon/booking/controller/BookingApiController.java
  - src/main/resources/data-local.sql
  - src/main/resources/static/app.css
  - src/main/resources/templates/services.html
  - docs/images/home.jpg
  - src/main/resources/templates/login.html
  - .agents/skills/spectra-drift/SKILL.md
  - src/main/java/com/nailsalon/booking/service/AvailabilityService.java
  - .agents/skills/spectra-archive/SKILL.md
  - src/main/java/com/nailsalon/booking/repository/AppointmentRepository.java
  - src/main/resources/static/app.js
  - src/main/resources/static/crystal.js
  - DEV_JOURNAL.md
  - src/main/java/com/nailsalon/booking/config/SecurityConfig.java
  - src/main/resources/static/images/manicure.jpg
  - src/main/resources/shop.yaml
  - .agents/skills/spectra-discuss/SKILL.md
  - .agents/skills/spectra-verify/SKILL.md
  - src/main/java/com/nailsalon/booking/controller/BookingPageController.java
  - .agents/skills/spectra-ingest/SKILL.md
  - src/main/java/com/nailsalon/booking/repository/BusinessHoursRepository.java
  - pom.xml
  - README.md
  - src/main/java/com/nailsalon/booking/service/UserDetailsServiceImpl.java
  - src/main/resources/templates/book.html
  - src/main/resources/templates/index.html
  - src/main/resources/templates/layout.html
  - src/main/resources/templates/register.html
  - .spectra.yaml
  - src/main/java/com/nailsalon/booking/config/TimeConfig.java
  - .agents/skills/spectra-propose/SKILL.md
  - .agents/skills/spectra-debug/SKILL.md
tests:
  - src/test/java/com/nailsalon/booking/BookingFlowTest.java
  - src/test/java/com/nailsalon/booking/repository/AppointmentRepositoryTest.java
  - src/test/java/com/nailsalon/booking/service/AvailabilityServiceTest.java
  - src/test/java/com/nailsalon/booking/controller/AuthControllerTest.java
  - src/test/java/com/nailsalon/booking/controller/AuthControllerWebTest.java
  - src/test/java/com/nailsalon/booking/BookingFlowScenarios.java
  - src/test/java/com/nailsalon/booking/BookingFlowSqlServerTest.java
-->

---
### Requirement: Customer Login

The system SHALL allow a registered user to authenticate with email and password via a form-based login flow, and SHALL establish an authenticated server-side session on success.

The system SHALL respond to invalid credentials with a generic error message that does not reveal whether the email exists.

#### Scenario: Successful login

- **WHEN** a registered user submits their correct email and password
- **THEN** the system establishes an authenticated session and the user is treated as authenticated on subsequent requests

#### Scenario: Invalid credentials

- **WHEN** a user submits an email/password combination that does not match any account, or a wrong password for an existing account
- **THEN** the system rejects the login with a generic error message and does not indicate whether the email is registered

#### Scenario: Expired form

- **WHEN** a visitor without a session submits the login or registration form with an expired CSRF token
- **THEN** the system redirects to `/login?expired` and explains that the page has expired


<!-- @trace
source: complete-booking-flow
updated: 2026-12-29
code:
  - .agents/skills/spectra-ask/SKILL.md
  - src/main/java/com/nailsalon/booking/service/AppointmentService.java
  - .agents/skills/spectra-audit/SKILL.md
  - src/main/java/com/nailsalon/booking/dto/BookingRequest.java
  - src/main/java/com/nailsalon/booking/repository/UserRepository.java
  - .agents/skills/spectra-map/SKILL.md
  - src/main/resources/application-local.properties
  - spectra-教學.md
  - .agents/skills/spectra-review/SKILL.md
  - .github/workflows/test.yml
  - src/main/resources/templates/error.html
  - src/main/resources/templates/my-bookings.html
  - docs/CODEMAP.md
  - docs/beginner-guide.md
  - src/main/resources/application.properties
  - src/main/java/com/nailsalon/booking/dto/RegistrationForm.java
  - CLAUDE.md
  - AGENTS.md
  - src/main/java/com/nailsalon/booking/controller/AuthController.java
  - .agents/skills/spectra-apply/SKILL.md
  - .agents/skills/spectra-analyze/SKILL.md
  - .agents/skills/spectra-commit/SKILL.md
  - src/main/java/com/nailsalon/booking/controller/BookingApiController.java
  - src/main/resources/data-local.sql
  - src/main/resources/static/app.css
  - src/main/resources/templates/services.html
  - docs/images/home.jpg
  - src/main/resources/templates/login.html
  - .agents/skills/spectra-drift/SKILL.md
  - src/main/java/com/nailsalon/booking/service/AvailabilityService.java
  - .agents/skills/spectra-archive/SKILL.md
  - src/main/java/com/nailsalon/booking/repository/AppointmentRepository.java
  - src/main/resources/static/app.js
  - src/main/resources/static/crystal.js
  - DEV_JOURNAL.md
  - src/main/java/com/nailsalon/booking/config/SecurityConfig.java
  - src/main/resources/static/images/manicure.jpg
  - src/main/resources/shop.yaml
  - .agents/skills/spectra-discuss/SKILL.md
  - .agents/skills/spectra-verify/SKILL.md
  - src/main/java/com/nailsalon/booking/controller/BookingPageController.java
  - .agents/skills/spectra-ingest/SKILL.md
  - src/main/java/com/nailsalon/booking/repository/BusinessHoursRepository.java
  - pom.xml
  - README.md
  - src/main/java/com/nailsalon/booking/service/UserDetailsServiceImpl.java
  - src/main/resources/templates/book.html
  - src/main/resources/templates/index.html
  - src/main/resources/templates/layout.html
  - src/main/resources/templates/register.html
  - .spectra.yaml
  - src/main/java/com/nailsalon/booking/config/TimeConfig.java
  - .agents/skills/spectra-propose/SKILL.md
  - .agents/skills/spectra-debug/SKILL.md
tests:
  - src/test/java/com/nailsalon/booking/BookingFlowTest.java
  - src/test/java/com/nailsalon/booking/repository/AppointmentRepositoryTest.java
  - src/test/java/com/nailsalon/booking/service/AvailabilityServiceTest.java
  - src/test/java/com/nailsalon/booking/controller/AuthControllerTest.java
  - src/test/java/com/nailsalon/booking/controller/AuthControllerWebTest.java
  - src/test/java/com/nailsalon/booking/BookingFlowScenarios.java
  - src/test/java/com/nailsalon/booking/BookingFlowSqlServerTest.java
-->

---
### Requirement: Protected Routes Require Authentication

The system SHALL require an authenticated session to access `/book/{serviceId}` and `/my-bookings`, and SHALL redirect unauthenticated requests to `/login`.

#### Scenario: Unauthenticated access redirected

- **WHEN** a visitor without a valid session requests `/book/{serviceId}` or `/my-bookings`
- **THEN** the system redirects the request to `/login` instead of rendering the page

<!-- @trace
source: complete-booking-flow
updated: 2026-12-29
code:
  - .agents/skills/spectra-ask/SKILL.md
  - src/main/java/com/nailsalon/booking/service/AppointmentService.java
  - .agents/skills/spectra-audit/SKILL.md
  - src/main/java/com/nailsalon/booking/dto/BookingRequest.java
  - src/main/java/com/nailsalon/booking/repository/UserRepository.java
  - .agents/skills/spectra-map/SKILL.md
  - src/main/resources/application-local.properties
  - spectra-教學.md
  - .agents/skills/spectra-review/SKILL.md
  - .github/workflows/test.yml
  - src/main/resources/templates/error.html
  - src/main/resources/templates/my-bookings.html
  - docs/CODEMAP.md
  - docs/beginner-guide.md
  - src/main/resources/application.properties
  - src/main/java/com/nailsalon/booking/dto/RegistrationForm.java
  - CLAUDE.md
  - AGENTS.md
  - src/main/java/com/nailsalon/booking/controller/AuthController.java
  - .agents/skills/spectra-apply/SKILL.md
  - .agents/skills/spectra-analyze/SKILL.md
  - .agents/skills/spectra-commit/SKILL.md
  - src/main/java/com/nailsalon/booking/controller/BookingApiController.java
  - src/main/resources/data-local.sql
  - src/main/resources/static/app.css
  - src/main/resources/templates/services.html
  - docs/images/home.jpg
  - src/main/resources/templates/login.html
  - .agents/skills/spectra-drift/SKILL.md
  - src/main/java/com/nailsalon/booking/service/AvailabilityService.java
  - .agents/skills/spectra-archive/SKILL.md
  - src/main/java/com/nailsalon/booking/repository/AppointmentRepository.java
  - src/main/resources/static/app.js
  - src/main/resources/static/crystal.js
  - DEV_JOURNAL.md
  - src/main/java/com/nailsalon/booking/config/SecurityConfig.java
  - src/main/resources/static/images/manicure.jpg
  - src/main/resources/shop.yaml
  - .agents/skills/spectra-discuss/SKILL.md
  - .agents/skills/spectra-verify/SKILL.md
  - src/main/java/com/nailsalon/booking/controller/BookingPageController.java
  - .agents/skills/spectra-ingest/SKILL.md
  - src/main/java/com/nailsalon/booking/repository/BusinessHoursRepository.java
  - pom.xml
  - README.md
  - src/main/java/com/nailsalon/booking/service/UserDetailsServiceImpl.java
  - src/main/resources/templates/book.html
  - src/main/resources/templates/index.html
  - src/main/resources/templates/layout.html
  - src/main/resources/templates/register.html
  - .spectra.yaml
  - src/main/java/com/nailsalon/booking/config/TimeConfig.java
  - .agents/skills/spectra-propose/SKILL.md
  - .agents/skills/spectra-debug/SKILL.md
tests:
  - src/test/java/com/nailsalon/booking/BookingFlowTest.java
  - src/test/java/com/nailsalon/booking/repository/AppointmentRepositoryTest.java
  - src/test/java/com/nailsalon/booking/service/AvailabilityServiceTest.java
  - src/test/java/com/nailsalon/booking/controller/AuthControllerTest.java
  - src/test/java/com/nailsalon/booking/controller/AuthControllerWebTest.java
  - src/test/java/com/nailsalon/booking/BookingFlowScenarios.java
  - src/test/java/com/nailsalon/booking/BookingFlowSqlServerTest.java
-->