## Purpose

讓任何訪客不必登入就能查看店家提供的服務、時長與價格。

## ADDED Requirements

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
