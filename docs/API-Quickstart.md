# Patient API Quickstart
## Local Setup and Prerequisites

Before running the API examples, make sure the following tools are installed:

- Java 21
- Docker Desktop
- Git

The project uses Spring Boot 3.4.3 and PostgreSQL 17.

### 1. Start a disposable PostgreSQL database

Start Docker Desktop, then run the following command in PowerShell:

```powershell
docker run --name medtrack-postgres-t16 `
  -e POSTGRES_DB=medtrack_demo `
  -e POSTGRES_USER=medtrack `
  -e POSTGRES_PASSWORD=medtrack_local_only `
  -p 127.0.0.1:5433:5432 `
  -d postgres:17-alpine
```

Wait until PostgreSQL is ready:

```powershell
docker exec medtrack-postgres-t16 pg_isready -U medtrack -d medtrack_demo
```

The expected output is:

```text
/run/postgresql:5432 - accepting connections
```

This database is intended only for local testing. The container has no persistent volume, so removing it also removes its data.

### 2. Configure database environment variables

In the same PowerShell terminal, set the following environment variables:

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5433/medtrack_demo"
$env:SPRING_DATASOURCE_USERNAME = "medtrack"
$env:SPRING_DATASOURCE_PASSWORD = "medtrack_local_only"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = "create"
```

The `create` setting instructs Hibernate to create the database schema from the JPA entities when the application starts. It may recreate existing tables, so use it only with a disposable local database.

These credentials are examples for local development only. Do not commit real database credentials to the repository.

### 3. Start the Spring Boot application

From the project root directory, run:

```powershell
.\mvnw.cmd spring-boot:run
```

Wait until the application reports:

```text
Tomcat started on port 8080 (http)
Started MedTrackApplication
```

The application is now available at:

```text
http://localhost:8080
```

### 4. Verify the application

Open a second PowerShell terminal and run:

```powershell
Invoke-WebRequest -Uri "http://localhost:8080/api/patients" -UseBasicParsing
```

An HTTP `200 OK` response confirms that the Patient endpoint is available. An empty database may return an empty list.

### 5. Run the executable API examples

Open `docs/API-Quickstart.http` in IntelliJ IDEA.

Make sure the Spring Boot application is running, then execute the requests in order using the green Run icons.

The HTTP file creates a patient, reuses the returned `personId` to create a doctor, creates a medication, and includes validation and not-found error examples.

### 6. Stop the local environment

Stop the Spring Boot application using `Ctrl+C` in its terminal.

To stop the PostgreSQL container:

```powershell
docker stop medtrack-postgres-t16
```

To remove the disposable database container and its data:

```powershell
docker rm medtrack-postgres-t16
```

## 1. Overview

This section explains how to use the Patient API locally.

The API allows users to:

- Create a patient.
- Retrieve a patient by ID.
- Retrieve all patients.
- Update an existing patient.

Base URL:

```text
http://localhost:8080
```

Base path:

```text
/api/patients
```

> Prerequisite: The application requires a working PostgreSQL database connection to run the endpoints. Database configuration must be provided separately. No database credentials should be committed to this repository.

## 2. Create a Patient

**Endpoint**

```http
POST /api/patients
```

**Required fields**

| Field | Type | Description |
|---|---|---|
| firstName | String | Patient's first name. Required. |
| lastName | String | Patient's last name. Required. |

**Optional fields**

| Field | Type | Description |
|---|---|---|
| birthDate | LocalDate | Date of birth, formatted as YYYY-MM-DD. |
| phone | String | Phone number. |
| bloodType | BloodType | Patient's blood type. |
| insuranceProvider | String | Insurance provider. |
| insuranceNumber | String | Insurance number. |

**Example request**

```json
{
  "firstName": "Anna",
  "lastName": "Andersson",
  "birthDate": "1990-05-15",
  "phone": "0701234567",
  "bloodType": "A_POSITIVE",
  "insuranceProvider": "Example Insurance",
  "insuranceNumber": "INS-12345"
}
```

**Expected success response**

HTTP Status: `201 Created`

```json
{
  "id": 1,
  "personId": 1,
  "firstName": "Anna",
  "lastName": "Andersson",
  "birthDate": "1990-05-15",
  "phone": "0701234567",
  "medicalRecordNumber": "MRN-XXXXXXXX",
  "bloodType": "A_POSITIVE",
  "insuranceProvider": "Example Insurance",
  "insuranceNumber": "INS-12345"
}
```

> The IDs and medical record number above are illustrative. The application generates the medical record number automatically. Use the actual ID returned by the API in subsequent requests.

**Example validation error**

Request with an empty first name:

```json
{
  "firstName": "",
  "lastName": "Andersson",
  "birthDate": "1990-05-15",
  "phone": "0701234567",
  "bloodType": "A_POSITIVE",
  "insuranceProvider": "Example Insurance",
  "insuranceNumber": "INS-12345"
}
```

Expected HTTP Status: `400 Bad Request`

The response contains:
```json
{
"timestamp": "generated-timestamp",
"status": 400,
"error": "Bad Request",
"message": "Validation failed",
"details": {
"firstName": "First name is required"
}
}
```
The `details` field contains validation errors associated with the relevant request fields.

## 3. Get a Patient by ID

**Endpoint**

```http
GET /api/patients/{id}
```
Use the `id` value from the `201 Created` response of the Create a Patient request.


Example:

```http
GET /api/patients/{patientId}
```

Expected HTTP Status: `200 OK`

The response contains the patient's information in the `PatientResponse` format.

**Example error**

Requesting a patient that does not exist:

```http
GET /api/patients/999
```

Expected HTTP Status: `404 Not Found`

Response structure:

```json
{
  "timestamp": "generated-timestamp",
  "status": 404,
  "error": "Not Found",
  "message": "Patient not found with id: 999"
}
```

## 4. Get All Patients

**Endpoint**

```http
GET /api/patients
```

Expected HTTP Status: `200 OK`

Returns a list of patients.

Example:

```http
GET /api/patients
```

## 5. Update a Patient

**Endpoint**

```http
PUT /api/patients/{id}
```

Replace `{id}` with an existing patient ID.

**Example request**

```json
{
  "firstName": "Anna",
  "lastName": "Johansson",
  "birthDate": "1990-05-15",
  "phone": "0709876543",
  "bloodType": "A_POSITIVE",
  "insuranceProvider": "Updated Insurance",
  "insuranceNumber": "INS-67890"
}
```

Expected HTTP Status: `200 OK`

The response contains the updated patient information.

## 6. Available Blood Types

The `bloodType` field accepts one of the following values:

```text
A_POSITIVE
A_NEGATIVE
B_POSITIVE
B_NEGATIVE
AB_POSITIVE
AB_NEGATIVE
O_POSITIVE
O_NEGATIVE
```

## 7. Notes

- Patient IDs are generated by the database.
- Medical record numbers are generated automatically by the application.
- Use the returned patient ID for GET and PUT requests.
- First name and last name are required.
- The API currently does not expose a DELETE endpoint.
- All examples use synthetic patient information.



# Doctor API

## 1. Overview

The Doctor API allows users to:

- Register a new doctor.
- Retrieve a doctor by ID.
- Retrieve all doctors.
- Update doctor information.
- Activate or deactivate a doctor.

Base path:

`/api/doctors`

## 2. Create a Doctor

**Endpoint**

`POST /api/doctors`

A doctor can be created in two ways:

1. Using an existing Person ID.
2. Creating a new Person as part of the doctor request.

Exactly one of `personId` or `person` must be provided.

### Example A: Create a doctor with new Person data

**Request**

```json
{
  "person": {
    "firstName": "Erik",
    "lastName": "Andersson",
    "birthDate": "1980-04-12",
    "phone": "0701234567"
  },
  "licenseNumber": "DOC-2026-001",
  "professionalPhone": "035123456",
  "timeZone": "Europe/Stockholm"
}
```

### Example B: Create a doctor using an existing Person

```json
POST http://localhost:8080/api/doctors
Content-Type: application/json

{
  "personId": {{patientPersonId}},
  "licenseNumber": "DOC-2026-002",
  "professionalPhone": "035123456",
  "timeZone": "Europe/Stockholm"
}
```
The `patientPersonId` variable must contain the `personId` returned by the Patient creation response. The executable request in [API-Quickstart.http](API-Quickstart.http) captures and reuses this value automatically.
**Expected success response**

HTTP Status: `201 Created`
```json
{
"id": 5,
"personId": 20,
"firstName": "Erik",
"lastName": "Andersson",
"birthDate": "1980-04-12",
"phone": "0701234567",
"licenseNumber": "DOC-2026-001",
"professionalPhone": "035123456",
"timeZone": "Europe/Stockholm",
"active": true
}
```

The IDs and response values above are illustrative. Use the actual doctor ID returned by the API in subsequent requests.

### Example error: Duplicate license number

If the license number already exists:

HTTP Status: `409 Conflict`

```json
{
  "timestamp": "generated-timestamp",
  "status": 409,
  "error": "Conflict",
  "message": "License number already exists: DOC-2026-001"
}
```


### Example error: Invalid Person selection

Providing both `personId` and `person`, or neither, results in:

HTTP Status: `400 Bad Request`

```json
{
  "timestamp": "generated-timestamp",
  "status": 400,
  "error": "Bad Request",
  "message": "Provide either personId or person data, not both."
}
```

## 3. Get a Doctor by ID

**Endpoint**

`GET /api/doctors/{id}`

Example:

```http
GET /api/doctors/{doctorId}
```
Replace {doctorId} with the id value returned by the Create a Doctor request.
Expected HTTP Status: `200 OK`

The response contains the doctor information in the `DoctorResponse` format.

**Error: Doctor not found**

```http
GET /api/doctors/999
```

Expected HTTP Status: `404 Not Found`

Response structure:

```json
{
  "timestamp": "generated-timestamp",
  "status": 404,
  "error": "Not Found",
  "message": "Doctor not found with id: 999"
}
```

## 4. Get All Doctors

**Endpoint**

`GET /api/doctors`

Expected HTTP Status: `200 OK`

Returns a list of registered doctors.

## 5. Update a Doctor

**Endpoint**

`PUT /api/doctors/{id}`

**Request**

```json
{
  "licenseNumber": "DOC-2026-003",
  "professionalPhone": "035987654",
  "timeZone": "Europe/Stockholm"
}
```

Expected HTTP Status: `200 OK`

The response contains the updated doctor information.

The license number is required.

## 6. Activate or Deactivate a Doctor

**Endpoint**

`PATCH /api/doctors/{id}/status`

To deactivate a doctor:

```json
{
  "active": false
}
```

To activate a doctor:

```json
{
  "active": true
}
```

Expected HTTP Status: `200 OK`

The response contains the updated doctor status.

## 7. Notes

- A doctor is created with `active = true` by default.
- Each Person can have only one Doctor profile.
- License numbers must be unique.
- The API supports both existing and newly created Person records.
- Use the returned doctor ID for subsequent GET, PUT and PATCH requests.


# Medication API

## 1. Overview

The Medication API allows users to:

- Create a medication.
- Retrieve medications.
- Search medications by generic or brand name.
- Filter medications by active status.
- Update medication information.
- Activate or deactivate a medication.

Base path:

`/api/medications`

## 2. Create a Medication

**Endpoint**

`POST /api/medications`

**Required fields**

| Field | Type | Required |
|---|---|---|
| genericName | String | Yes |
| brandName | String | No |
| strength | String | Yes |
| strengthUnit | String | Yes |
| dosageForm | DosageForm | Yes |
| manufacturer | String | No |

**Example request**

```json
{
  "genericName": "Paracetamol",
  "brandName": "Alvedon",
  "strength": "500",
  "strengthUnit": "mg",
  "dosageForm": "TABLET",
  "manufacturer": "Example Pharma"
}
```

**Expected success response**

HTTP Status: `201 Created`

```json
{
  "id": 1,
  "genericName": "Paracetamol",
  "brandName": "Alvedon",
  "strength": "500",
  "strengthUnit": "mg",
  "dosageForm": "TABLET",
  "manufacturer": "Example Pharma",
  "active": true,
  "createdAt": "2026-12-21T10:00:00",
  "updatedAt": "2026-12-21T10:00:00"
}
```

The ID and timestamps above are illustrative. Use the actual ID returned by the API in subsequent requests.

### Example validation error

Request with an empty generic name:

```json
{
  "genericName": "",
  "brandName": "Alvedon",
  "strength": "500",
  "strengthUnit": "mg",
  "dosageForm": "TABLET",
  "manufacturer": "Example Pharma"
}
```

Expected HTTP Status: `400 Bad Request`

The response contains:
```json
{
"timestamp": "generated-timestamp",
"status": 400,
"error": "Bad Request",
"message": "Validation failed",
"details": {
"genericName": "generic name is required"
}
}
```
The `details` field identifies the invalid request field.

## 3. Get All Medications

**Endpoint**

`GET /api/medications`

Expected HTTP Status: `200 OK`

Returns all medications.

### Filter by active status

```http
GET /api/medications?active=true
```

Returns only active medications.

### Search by generic or brand name

```http
GET /api/medications?search=para
```

Searches both generic name and brand name without case sensitivity.

### Combine search and active filter

```http
GET /api/medications?active=true&search=para
```

Returns matching medications that are active.

## 4. Get a Medication by ID

**Endpoint**

`GET /api/medications/{id}`

Example:

```http
GET /api/medications/{medicationId}
```
Replace {medicationId} with the id value returned by the Create a Medication request.
Expected HTTP Status: `200 OK`

Returns the medication information in the `MedicationResponse` format.

### Example error: Medication not found

```http
GET /api/medications/999
```

Expected HTTP Status: `404 Not Found`

Response:

```json
{
  "timestamp": "generated-timestamp",
  "status": 404,
  "error": "Medication Not Found",
  "message": "Medication not found with id: 999"
}
```

## 5. Update a Medication

**Endpoint**

`PUT /api/medications/{id}`

**Example request**

```json
{
  "genericName": "Paracetamol",
  "brandName": "Panodil",
  "strength": "500",
  "strengthUnit": "mg",
  "dosageForm": "TABLET",
  "manufacturer": "Updated Pharma"
}
```

Expected HTTP Status: `200 OK`

The response contains the updated medication information.

## 6. Activate or Deactivate a Medication

**Endpoint**

`PATCH /api/medications/{id}/status`

To deactivate:

```json
{
  "active": false
}
```

To activate:

```json
{
  "active": true
}
```

Expected HTTP Status: `200 OK`

The response contains the updated medication status.

## 7. Available Dosage Forms

The `dosageForm` field accepts:

```text
TABLET
CAPSULE
LIQUID
INJECTION
CREAM
INHALER
OTHER
```

## 8. Notes

- Medication IDs are generated by the database.
- New medications are created with their default active status.
- Use the returned medication ID for subsequent GET, PUT and PATCH requests.
- Search checks both generic name and brand name.
- The API currently does not expose a DELETE endpoint.
- All examples use synthetic medication information.