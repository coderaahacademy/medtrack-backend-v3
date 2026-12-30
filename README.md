# MedTrack Backend

MedTrack is a healthcare and clinical-practice management backend. This repository contains the foundational domain skeleton for Group 3 of the Java backend internship.

## Technology

- Java 21
- Spring Boot 3.4.3
- Spring Data JPA / Hibernate
- Jakarta Validation
- Apache Maven
- PostgreSQL

## Architecture

The project uses a package-by-feature architecture under `com.coderaah.medtrack`. Each feature groups its domain model and the packages reserved for its application layers.

> The Patient, Doctor, and Medication features include implemented controller, service, repository, and DTO layers. Other feature areas may still be under development.

- `identity` contains `Person`, `UserAccountStatus`, `Role`, `UserAccount`, `UserRole`.
- `patient` contains `BloodType`, `AllergySeverity`, `AllergyStatus`, `PatientConditionStatus`, `PatientProfile`, `PatientAllergy`, `PatientCondition`.
- `doctor` contains `DoctorRelationshipType`, `ScheduleExceptionType`, `ScheduleExceptionReason`, `DoctorProfile`, `Specialty`, `DoctorSpecialty`, `PatientDoctorRelationship`, `DoctorAvailabilityRule`, `DoctorScheduleException`.
- `appointment` contains `AppointmentStatus`, `AppointmentType`, `Appointment`, `AppointmentStatusHistory`.
- `visit` contains `VisitStatus`, `MedicalReportType`, `Visit`, `MedicalReport`.
- `medication` contains `DosageForm`, `Medication`.
- `prescription` contains `PrescriptionStatus`, `Prescription`, `PrescriptionItem`, `PrescriptionStatusHistory`.
- `pharmacy` contains `PharmacyStaffRole`, `InventoryMovementType`, `PrescriptionSubmissionStatus`, `PrescriptionFulfillmentStatus`, `Pharmacy`, `PharmacyStaffMembership`, `PharmacyInventory`, `InventoryMovement`, `PrescriptionSubmission`, `PrescriptionFulfillment`, `PrescriptionFulfillmentItem`.
- `notification` contains `NotificationType`, `NotificationStatus`, `Notification`.
- `common.audit` contains `AuditLog`, the shared audit entity.

`common.config`, `common.exception`, and `security` are also package placeholders.

## Prescriptions (T9)

Doctors create prescriptions for a visit, add medication items while the prescription is a draft, then issue or cancel it. Every status change is stored in the status history.

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/visits/{visitId}/prescriptions` | Create a draft for a visit |
| POST | `/api/prescriptions/{id}/items` | Add an item (draft only) |
| PUT | `/api/prescriptions/{id}/items/{itemId}` | Update an item (draft only) |
| DELETE | `/api/prescriptions/{id}/items/{itemId}` | Remove an item (draft only) |
| PATCH | `/api/prescriptions/{id}/issue` | Issue a draft; optional `expiresAt` |
| PATCH | `/api/prescriptions/{id}/cancel` | Cancel a draft or issued prescription; `reason` required |
| GET | `/api/prescriptions/{id}` | Get a prescription with its items |
| GET | `/api/visits/{visitId}/prescriptions` | List prescriptions of a visit |
| GET | `/api/patients/{patientId}/prescriptions` | List prescriptions of a patient |
| GET | `/api/prescriptions/{id}/history` | Get the status history |

Lifecycle: `DRAFT -> ISSUED`, `DRAFT -> CANCELLED`, `ISSUED -> CANCELLED`. An issued prescription whose `expiresAt` date has passed moves to `EXPIRED` the next time it is read or cancelled; the transition is recorded in the status history without an actor. An expired prescription cannot be cancelled. Later pharmacy tickets handle `SUBMITTED`, `PARTIALLY_FULFILLED` and `FULFILLED`.

Errors use the shared JSON body (`timestamp`, `status`, `error`, `message`): `404` for a missing prescription, item or visit, `409` for an invalid status transition or an empty prescription, and `400` for an inactive medication, an expiration date before the issue date, or invalid fields.

## Build

With Java 21, compile the project using the Maven Wrapper.

```bash
./mvnw clean compile
```

## Upgrading an existing prescription schema

Apply these PostgreSQL changes to databases created with the earlier prescription mappings. Drafts have no issue timestamp, and status history can record a transition when no authenticated account is available.

```sql
BEGIN;
ALTER TABLE prescriptions ALTER COLUMN issued_at DROP NOT NULL;
ALTER TABLE prescription_status_history ALTER COLUMN changed_by_user_id DROP NOT NULL;
COMMIT;
```

## API Documentation

For a step-by-step guide with local request examples for the implemented APIs, see the [API Quickstart](docs/API-Quickstart.md).

The quickstart covers:

- Patient API
- Doctor API
- Medication API
