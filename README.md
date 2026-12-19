# MedTrack – Smart Patient & Medicine Manager

MedTrack is a complete, lightweight, and fully-functional patient and medicine management system. It contains a Java Spring Boot REST API backend, a local MySQL database, and an Android App written in Java + XML.

---

## Folder Structure

```text
pharmasem3/
├── database.sql                  # MySQL database initialization script
├── README.md                     # Setup and API documentation
├── backend/                      # Spring Boot backend maven project
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/medtrack/backend/   # Controllers, repositories, configurations, entities
│       └── resources/application.properties # DB credentials & server configuration
└── android/                      # Android Studio application project
    ├── build.gradle              # Top level build file
    └── app/                      # Android app module
        ├── build.gradle          # App configurations & dependencies (Retrofit, OkHttp, WorkManager)
        └── src/main/
            ├── AndroidManifest.xml
            ├── java/com/medtrack/app/   # Activities, Adapters, Models, API clients, WorkManager Worker
            └── res/                     # Layout XML, Colors, Styles, Strings resources
```

---

## 1. Database Schema (`database.sql`)
The MySQL script creates a database named `medtrack` and sets up four tables:
- `users`: Handles authentication details, contact info, and medical classifications for Admins and Patients.
- `hospital_status`: Tracks whether the hospital is currently `OPEN` or `CLOSED`.
- `prescriptions`: Tracks medical prescriptions, durations, dosages, and optional file attachments.
- `reports`: Tracks medical lab files uploaded by patients.

To initialize, run the SQL script using a MySQL terminal or manager (such as Workbench):
```sql
SOURCE c:/Users/shree/OneDrive/pharmasem3/database.sql;
```

---

## 2. API Endpoints List

### Authentication
#### Login User
* **Endpoint**: `POST /api/auth/login`
* **Request Body** (JSON):
  ```json
  {
    "username": "patient1",
    "password": "patient123"
  }
  ```
* **Response** (JSON): Returns the full user profile including roles (`ADMIN` or `PATIENT`).

---

### Hospital Status
#### View Hospital Status
* **Endpoint**: `GET /api/hospital-status`
* **Response** (JSON):
  ```json
  {
    "id": 1,
    "status": "OPEN",
    "updatedAt": "2026-07-22T14:30:00"
  }
  ```

#### Update Hospital Status (Admin)
* **Endpoint**: `PUT /api/hospital-status`
* **Request Body** (JSON):
  ```json
  {
    "status": "CLOSED"
  }
  ```

---

### Patient Profiles (Admin Side CRUD)
#### Search/List Patients
* **Endpoint**: `GET /api/patients`
* **Query Parameters** (Optional): `name`, `village`, `disease`
* **Response** (JSON List):
  ```json
  [
    {
      "id": 2,
      "username": "patient1",
      "role": "PATIENT",
      "name": "Rahul Kumar",
      "age": 28,
      "phone": "9876543210",
      "village": "Rampur",
      "disease": "Malaria",
      "lastVisitDate": "2026-07-20"
    }
  ]
  ```

#### Fetch Single Patient
* **Endpoint**: `GET /api/patients/{id}`

#### Create New Patient Profile
* **Endpoint**: `POST /api/patients`
* **Request Body** (JSON):
  ```json
  {
    "username": "patient4",
    "password": "securepassword",
    "name": "Arun Kumar",
    "age": 30,
    "phone": "9988776655",
    "village": "Sultanpur",
    "disease": "Dengue",
    "lastVisitDate": "2026-07-22"
  }
  ```

#### Update Patient Profile
* **Endpoint**: `PUT /api/patients/{id}`

#### Delete Patient Profile
* **Endpoint**: `DELETE /api/patients/{id}`

---

### Prescriptions & Files
#### List Prescriptions for a Patient
* **Endpoint**: `GET /api/patients/{patientId}/prescriptions`

#### Create Prescription (Admin)
* **Endpoint**: `POST /api/prescriptions`
* **Request Headers**: `Content-Type: multipart/form-data`
* **Form Parameters**:
  - `patientId` (Number)
  - `medicineName` (String)
  - `startDate` (String, format `YYYY-MM-DD`)
  - `durationDays` (Number)
  - `dosage` (String, optional)
  - `instructions` (String, optional)
  - `file` (File, optional - Image/PDF prescription paper attachment)

---

### Medical Reports
#### Fetch Uploaded Reports
* **Endpoint**: `GET /api/patients/{patientId}/reports`

#### Upload Lab Report (Patient)
* **Endpoint**: `POST /api/reports`
* **Request Headers**: `Content-Type: multipart/form-data`
* **Form Parameters**:
  - `patientId` (Number)
  - `title` (String, description e.g. "Complete Blood Count")
  - `file` (File, Required - Image/PDF)

---

### Serving static files
* **Endpoint**: `GET /api/files/{filename}`
* **Description**: Downloads or streams attachments (prescriptions/reports) saved in the server's `uploads/` folder.

---

## 3. How to Run Locally

### Step A: Start MySQL Database
1. Run MySQL Server locally on port `3306`.
2. Connect to the server and execute the `database.sql` script to create database tables and pre-fill mock data.

### Step B: Compile & Run the Spring Boot Backend
1. Open the file `backend/src/main/resources/application.properties` and verify/update your MySQL connection parameters:
   ```properties
   spring.datasource.username=YOUR_MYSQL_USERNAME
   spring.datasource.password=YOUR_MYSQL_PASSWORD
   ```
2. Open your command terminal in the `backend/` directory.
3. Build and run the project using standard maven commands (if maven is installed):
   ```bash
   mvn clean spring-boot:run
   ```
   *Alternative*: Import the `backend` folder as a Maven project in Eclipse Spring Tool Suite (STS) or IntelliJ IDEA and press Run on `BackendApplication.java`.

### Step C: Configure & Run the Android Application
1. Open the `android/` directory in Android Studio.
2. Build the project and let Gradle download dependencies (Retrofit, Gson, OkHttp, and WorkManager).
3. If running on an **Android Emulator**:
   * The default IP configured in `RetrofitClient` is `10.0.2.2`. Since Android Emulator runs inside a VM, `10.0.2.2` automatically points to the host computer's `localhost` where Spring Boot is running. You can log in directly.
4. If testing on a **Physical Device**:
   * Make sure your phone and computer are connected to the same local Wi-Fi router.
   * Find your computer's local IPv4 Address (run `ipconfig` on Windows CMD, look for IPv4 e.g. `192.168.1.15`).
   * Open the MedTrack App on your phone.
   * On the login screen, **long-press the "LOGIN" button** or the login card background.
   * An alert box will pop up: enter your computer's local IP address (e.g. `192.168.1.15`) and click Save.
   * The app will redirect API requests to your local computer's Spring Boot server.

### Default Login Accounts (Pre-seeded)
- **Admin Login**:
  - Username: `admin`
  - Password: `admin123`
- **Patient Login**:
  - Username: `patient1`
  - Password: `patient123`

---

## 4. Medicine Reminder Logic
1. When a Patient logs in, a daily periodic task is scheduled in the background using Android's **WorkManager**.
2. Every 24 hours (or upon manually opening the app to trigger a sync), the worker fetches active prescriptions.
3. It parses each prescription's `startDate` and adds `durationDays` to get the end date.
4. It compares it with the current local device date. If `remainingDays` is between 1 and 4 days, the background worker triggers a high-importance local notification.
5. Reminders are cleared from WorkManager upon pressing "Log Out".

## GitHub Repository

You can find the complete source code of this project here:

[MedTrack – Smart Patient & Medicine Manager](https://github.com/Shreeya14patil/MedTrack)