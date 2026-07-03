## ADDED Requirements

### Requirement: Available Time Slot Computation

The system SHALL compute bookable time slots for a given service and date by starting from the `BusinessHours` range for that date's weekday, subdividing it into candidate slots sized to the service's `durationMin`, and removing any candidate that overlaps an existing `Appointment` with `status = CONFIRMED`.

The system SHALL return an empty slot list when the requested date matches a `BlockedDate`.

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

##### Example: overlap filtering with a 60-minute service

- **GIVEN** `BusinessHours` for the weekday is 10:00–19:00, the service `durationMin` is 60, and one existing `CONFIRMED` appointment runs 13:00–14:00
- **WHEN** availability is computed for that date at 30-minute candidate spacing
- **THEN** candidates starting at 12:30 and 13:30 are excluded (each overlaps the 13:00–14:00 appointment), while 12:00 and 14:00 remain in the result

### Requirement: Create Appointment

The system SHALL allow an authenticated user to create an `Appointment` for a service and a chosen start time by submitting `serviceId` and `startAt`.

The system SHALL compute `endAt` as `startAt` plus the service's `durationMin`, and SHALL set the initial `status` to `CONFIRMED`.

The system SHALL re-validate, within the same database transaction as the insert, that no other `CONFIRMED` appointment overlaps the requested time range, and SHALL reject the request with a 409 response if a conflicting appointment exists.

The confirmation step SHALL display a message directing the customer to pay on-site, and SHALL NOT present any payment amount input or card entry field.

#### Scenario: Successful booking

- **WHEN** an authenticated user submits a valid `serviceId` and an `startAt` that is currently available
- **THEN** the system creates an `Appointment` with `status = CONFIRMED` and the confirmation view shows an on-site payment notice with no payment fields

#### Scenario: Concurrent booking conflict

- **WHEN** two requests attempt to book overlapping time ranges for the same service at nearly the same time, and one has already committed a `CONFIRMED` appointment for that range
- **THEN** the system rejects the second request with a 409 response and does not create a second overlapping `Appointment`

### Requirement: View Own Appointments

The system SHALL allow an authenticated user to view a list of their own appointments on `/my-bookings`, ordered with future appointments first, and SHALL only include appointments belonging to that user's account.

#### Scenario: User sees only their own appointments

- **WHEN** an authenticated user requests `/my-bookings`
- **THEN** the system returns only `Appointment` records where `userId` matches the authenticated user's id, ordered by `startAt` with future appointments first

### Requirement: Cancel Own Appointment

The system SHALL allow an authenticated user to cancel one of their own appointments, setting its `status` to `CANCELLED` without deleting the record.

The system SHALL reject a cancellation request when the requesting user does not own the appointment, responding with a 403 status.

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
