# service-catalog Specification

## Purpose

讓任何訪客不必登入就能查看店家提供的服務、時長與價格。

## Requirements

### Requirement: Public Service Listing

The system SHALL display a read-only list of active services on `/services`, showing each service's name, duration in minutes, and price, without requiring authentication.

The system SHALL exclude services where `active` is false from the listing.

The system SHALL NOT provide any create, update, or delete interface for services in the application UI; service records SHALL be managed directly in the database (e.g. via Azure Data Studio or SQL Server Management Studio).

#### Scenario: Visitor browses services

- **WHEN** any visitor (authenticated or not) requests `/services`
- **THEN** the system renders every `Service` record where `active = true`, showing name, duration, and price for each

#### Scenario: Inactive service hidden

- **WHEN** a `Service` record has `active = false`
- **THEN** the service does not appear in the `/services` listing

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