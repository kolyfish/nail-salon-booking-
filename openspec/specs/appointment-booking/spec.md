# appointment-booking Specification

## Purpose

讓會員預約、查看與取消時段，並保證唯一的美甲師不會被重複預約。

## Requirements

### Requirement: Available Time Slot Computation

The system SHALL compute bookable time slots for a given service and date by starting from the `BusinessHours` range for that date's weekday, generating candidate start times every 30 minutes whose full `durationMin` fits within business hours, and removing any candidate that overlaps an existing `Appointment` with `status = CONFIRMED`, regardless of which service that appointment is for.

The system SHALL return an empty slot list when the requested date matches a `BlockedDate`.

The system SHALL return an empty slot list when the requested date is before today or more than 90 days after today, where today is evaluated in the shop's time zone.

The system SHALL exclude candidate slots that start before the current time when the requested date is today.

#### Scenario: Slots exclude overlapping appointments

- **WHEN** a candidate slot's time range overlaps an existing `CONFIRMED` appointment's time range
- **THEN** the candidate slot is excluded from the returned availability list

#### Scenario: Blocked date returns no slots

- **WHEN** the requested date matches a `BlockedDate` record
- **THEN** the system returns an empty slot list regardless of `BusinessHours`

#### Scenario: Past times excluded for today

- **WHEN** the requested date is the current date
- **THEN** candidate slots whose start time has already passed are excluded from the returned list

#### Scenario: Date outside the booking window

- **WHEN** the requested date is 91 days after today
- **THEN** the system returns an empty slot list, and a booking request for that date is rejected with a 409 response

##### Example: overlap filtering with a 60-minute service

- **GIVEN** `BusinessHours` for the weekday is 10:00–19:00, the service `durationMin` is 60, and one existing `CONFIRMED` appointment runs 13:00–14:00
- **WHEN** availability is computed for that date at 30-minute candidate spacing
- **THEN** candidates starting at 12:30 and 13:30 are excluded (each overlaps the 13:00–14:00 appointment), while 12:00 and 14:00 remain in the result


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
### Requirement: Create Appointment

The system SHALL allow an authenticated user to create an `Appointment` for a service and a chosen start time by submitting `serviceId` and `startAt`.

The system SHALL compute `endAt` as `startAt` plus the service's `durationMin`, and SHALL set the initial `status` to `CONFIRMED`.

The system SHALL acquire a database lock shared by all services before checking availability, and SHALL hold that lock until the insert is committed.

The system SHALL reject the request with a 409 response when `startAt` is not one of the currently computed available slots.

The system SHALL interpret `startAt` as the shop's local time and SHALL reject a value carrying a time zone or UTC offset with a 400 response.

The system SHALL reject the request with a 422 response when the user already has 3 future appointments with `status = CONFIRMED`.

The system SHALL stop waiting for the lock after a bounded time and respond with 503 without creating an `Appointment`.

The system SHALL respond with 404 when the service does not exist or is inactive.

The confirmation step SHALL display a message directing the customer to pay on-site, and SHALL NOT present any payment amount input or card entry field.

#### Scenario: Successful booking

- **WHEN** an authenticated user submits a valid `serviceId` and an `startAt` that is currently available
- **THEN** the system creates an `Appointment` with `status = CONFIRMED` and the confirmation view shows an on-site payment notice with no payment fields

#### Scenario: Start time with a time zone rejected

- **WHEN** an authenticated user submits a `startAt` ending in `Z`
- **THEN** the system responds with 400 and does not create an `Appointment`

#### Scenario: Upcoming appointment limit reached

- **WHEN** a user with 3 future `CONFIRMED` appointments books another available slot
- **THEN** the system responds with 422 and does not create an `Appointment`

#### Scenario: Lock wait times out

- **WHEN** another transaction holds the lock longer than the configured limit
- **THEN** the system responds with 503, and the same request succeeds after the lock is released

#### Scenario: Concurrent booking conflict

- **WHEN** two requests attempt to book overlapping time ranges at the same time, for the same service or for different services
- **THEN** the system creates exactly one `Appointment` and rejects the other request with a 409 response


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
### Requirement: View Own Appointments

The system SHALL allow an authenticated user to view a list of their own appointments on `/my-bookings`, ordered with future appointments first, and SHALL only include appointments belonging to that user's account.

#### Scenario: User sees only their own appointments

- **WHEN** an authenticated user requests `/my-bookings`
- **THEN** the system returns only `Appointment` records where `userId` matches the authenticated user's id, ordered by `startAt` with future appointments first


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
### Requirement: Cancel Own Appointment

The system SHALL allow an authenticated user to cancel one of their own appointments, setting its `status` to `CANCELLED` without deleting the record.

The system SHALL reject a cancellation request when the requesting user does not own the appointment, responding with a 403 status.

The system SHALL reject cancellation of an appointment that has already started, responding with a 409 status.

Once an appointment's `status` becomes `CANCELLED`, its time range SHALL immediately become available again in subsequent availability computations, because availability only accounts for `CONFIRMED` appointments.

#### Scenario: Owner cancels appointment

- **WHEN** the authenticated user who owns an `Appointment` requests its cancellation
- **THEN** the system sets that appointment's `status` to `CANCELLED` and the record is retained (not deleted)

#### Scenario: Non-owner cancellation rejected

- **WHEN** an authenticated user requests cancellation of an `Appointment` owned by a different user
- **THEN** the system rejects the request with a 403 response and does not change the appointment's `status`

#### Scenario: Cancelled slot reopens

- **WHEN** an `Appointment` is cancelled
- **THEN** a subsequent availability query for that service and date includes the time range that was previously blocked by the now-cancelled appointment

#### Scenario: Past appointment cannot be cancelled

- **WHEN** the owner requests cancellation of an `Appointment` whose `startAt` has passed
- **THEN** the system responds with 409 and does not change the appointment's `status`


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
### Requirement: API Authentication Response

The system SHALL respond with 401 to unauthenticated requests under `/api/`, including requests without a valid CSRF token, and SHALL NOT redirect them to the login page.

#### Scenario: Unauthenticated API request

- **WHEN** a request without an authenticated session calls `/api/availability`
- **THEN** the system responds with 401

#### Scenario: Unauthenticated API request without a CSRF token

- **WHEN** a request without an authenticated session and without a CSRF token posts to `/api/appointments`
- **THEN** the system responds with 401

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