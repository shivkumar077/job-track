# JOB TRACK

JOB TRACK is a Java Swing desktop application for managing job postings, candidate profiles, recruitment applications, and placement analytics backed by MySQL and JDBC.

---

## Problem Statement

Placement teams and recruiters often track job openings, applicant details, and hiring stages across disconnected spreadsheets, leading to duplicate candidate submissions, inconsistent status updates, and poor visibility into recruitment progress. JOB TRACK centralizes these workflows into a structured desktop application with enforced business rules and relational data integrity.

## Project Objectives

- Provide a clean, responsive Java Swing desktop interface for placement administrators.
- Enforce data integrity and recruitment workflow rules in a dedicated service layer.
- Persist job postings, applicants, and applications in a normalized MySQL 8 schema via parameterized JDBC (`PreparedStatement`).
- Keep UI operations responsive by executing all database work off the Swing Event Dispatch Thread (EDT) using `SwingWorker`.

---

## Key Features

- **Dashboard & Analytics**
  - Displays 9 live metric cards: Total Jobs, Open Jobs, Closed Jobs, Total Applicants, Total Applications, Shortlisted Applications, Interviews, Offers, and Rejected Applications.
  - Custom Java 2D charts for **Application Status Breakdown** and **Jobs: OPEN vs CLOSED**.
  - **Recent Applications** table showing the latest 5 submissions.
- **Jobs Management**
  - Create, edit, delete, refresh, and search job postings (`Company`, `Job Title`, `Location`, `Salary`, `Status`, `Description`).
  - Prevents deleting jobs that have existing applications.
- **Applicants Management**
  - Register, edit, delete, refresh, and search candidate profiles (`Full Name`, `Email`, `Phone`, `College Name`).
  - Enforces email/phone format validation and prevents duplicate email registrations.
- **Applications Management**
  - Submit applications only for `OPEN` jobs and prevent duplicate `(applicant_id, job_id)` submissions.
  - View application details and advance candidates through validated status transitions.
- **Performance & Keyboard Accessibility**
  - Debounced (150 ms) case-insensitive table filtering via `TableRowSorter`.
  - Lazy tab loading and busy guards to prevent duplicate queries or double submissions.
  - Keyboard mnemonics (`Alt+1`–`Alt+4` for navigation; `Alt+A`, `Alt+E`, `Alt+V`, `Alt+U`, `Alt+L`, `Alt+R`, `Alt+S` for actions), `Enter` to submit/open, and `Escape` to close dialogs.

---

## Technology Stack

- **Language:** Java 21 LTS
- **Desktop UI:** Java Swing (`JFrame`, `CardLayout`, `JTable`, `SwingWorker`)
- **Database:** MySQL 8.0+ (`InnoDB`, `utf8mb4`)
- **Database Connectivity:** JDBC (`com.mysql:mysql-connector-j:8.4.0`)
- **Build Tool:** Apache Maven 3.9+
- **Testing:** JUnit 5 (`org.junit.jupiter:junit-jupiter:5.11.4`)

---

## Architecture Overview

JOB TRACK follows a layered architecture with strict separation of concerns:

```mermaid
flowchart TD
    UI["UI Layer (com.jobtrack.ui)<br/>MainFrame, Panels, Dialogs, TableModels"] -->|"SwingWorker"| Service["Service Layer (com.jobtrack.service)<br/>JobService, ApplicantService, ApplicationService, DashboardService"]
    Service --> DAO["DAO Layer (com.jobtrack.dao)<br/>JobDao, ApplicantDao, ApplicationDao"]
    DAO --> DB["Database Layer (com.jobtrack.db)<br/>DatabaseConnection (JDBC / config/db.properties)"]
    DB --> MySQL[("MySQL 8 Database<br/>job_track")]
    Service -.-> Model["Model Layer (com.jobtrack.model)<br/>Job, Applicant, Application, Enums"]
    DAO -.-> Model
    UI -.-> Model
```

### Layer Responsibilities

- **UI Layer (`com.jobtrack.ui`):** Renders Swing screens, forms, and tables; validates form inputs visually; runs asynchronous calls via `SwingWorker`; contains zero SQL.
- **Service Layer (`com.jobtrack.service`):** Enforces business rules (status transitions, `OPEN` job checks, duplicate prevention, deletion restrictions) and computes dashboard analytics.
- **DAO Layer (`com.jobtrack.dao`):** Executes parameterized `PreparedStatement` CRUD operations with `try-with-resources` and maps `ResultSet` rows to model objects.
- **Model/Entity Layer (`com.jobtrack.model`):** Plain Java objects (`Job`, `Applicant`, `Application`) and status enums (`JobStatus`, `ApplicationStatus`).
- **Database Layer (`com.jobtrack.db`):** Loads external configuration from `config/db.properties`, opens JDBC connections via `DriverManager`, and provides a standalone connectivity check (`DatabaseConnectionCheck`).

---

## Project Folder Structure

```text
jobtrack/
├── pom.xml
├── README.md
├── .gitignore
├── config/
│   └── db.example.properties
├── database/
│   ├── README.md
│   └── schema.sql
└── src/
    ├── main/
    │   ├── java/
    │   │   └── com/
    │   │       └── jobtrack/
    │   │           ├── Main.java
    │   │           ├── dao/
    │           │           │   ├── ApplicantDao.java
    │           │           │   ├── ApplicationDao.java
    │           │           │   ├── DaoException.java
    │           │           │   └── JobDao.java
    │           │           ├── db/
    │           │           │   ├── DatabaseConfigException.java
    │           │           │   ├── DatabaseConnection.java
    │           │           │   └── DatabaseConnectionCheck.java
    │           │           ├── model/
    │           │           │   ├── Applicant.java
    │           │           │   ├── Application.java
    │           │           │   ├── ApplicationStatus.java
    │           │           │   ├── Job.java
    │           │           │   └── JobStatus.java
    │           │           ├── service/
    │           │           │   ├── ApplicantService.java
    │           │           │   ├── ApplicationService.java
    │           │           │   ├── DashboardService.java
    │           │           │   ├── JobService.java
    │           │           │   └── ServiceException.java
    │           │           └── ui/
    │           │               ├── ApplicantFormDialog.java
    │           │               ├── ApplicantsPanel.java
    │           │               ├── ApplicantTableModel.java
    │           │               ├── ApplicationFormDialog.java
    │           │               ├── ApplicationsPanel.java
    │           │               ├── ApplicationTableModel.java
    │           │               ├── DashboardPanel.java
    │           │               ├── JobFormDialog.java
    │           │               ├── JobsPanel.java
    │           │               ├── JobTableModel.java
    │           │               ├── MainFrame.java
    │           │               └── UiTheme.java
    │           └── resources/
    └── test/
        └── java/
            └── com/
                └── jobtrack/
                    ├── service/
                    │   ├── ApplicantServiceTest.java
                    │   ├── ApplicationServiceTest.java
                    │   ├── ApplicationWorkflowTest.java
                    │   ├── DashboardServiceTest.java
                    │   └── JobServiceTest.java
                    └── ui/
                        └── TableSearchPerformanceTest.java
```

---

## Database Schema Overview

Defined in [database/schema.sql](database/schema.sql) for database `job_track` (`InnoDB`, `utf8mb4`):

- **`jobs`**: Stores job postings (`id` PK, `company_name`, `job_title`, `job_description`, `location`, nullable `salary`, `job_status` [`OPEN`, `CLOSED`], `created_at`, `updated_at`).
- **`applicants`**: Stores candidate profiles (`id` PK, `full_name`, `email` `UNIQUE`, `phone`, `college_name`, `created_at`, `updated_at`).
- **`applications`**: Links applicants and jobs (`id` PK, `applicant_id` FK -> `applicants.id`, `job_id` FK -> `jobs.id`, `status` [`APPLIED`, `SHORTLISTED`, `INTERVIEW`, `OFFERED`, `REJECTED`], `applied_at`, `updated_at`).
  - `UNIQUE (applicant_id, job_id)` prevents duplicate applications to the same job.
  - `ON DELETE RESTRICT` on both foreign keys prevents deleting jobs or applicants with existing applications.

### Application Status Workflow

```text
APPLIED ──▶ SHORTLISTED ──▶ INTERVIEW ──▶ OFFERED  (terminal)
                                      └──▶ REJECTED (terminal)
```

Backward transitions, skipped stages, and transitions out of `OFFERED` or `REJECTED` are rejected by `ApplicationService`.

---

## Dashboard Functionality

`DashboardPanel` aggregates live counts from `DashboardService` inside a `SwingWorker`:
- **9 Metric Cards:** Total Jobs, Open Jobs, Closed Jobs, Total Applicants, Total Applications, Shortlisted Applications, Interviews, Offers, Rejected Applications.
- **2 Charts:** Horizontal status breakdown bar chart and `OPEN` vs `CLOSED` jobs donut chart.
- **Recent Activity:** Latest 5 applications sorted by `applied_at` descending.
- **Graceful Degradation:** Displays `—` and a friendly configuration prompt if `config/db.properties` is missing or MySQL is unreachable.

---

## Screenshots

> Add screenshots of the running application under `docs/screenshots/` when captured with live data.

- *Dashboard Screen:* `![Dashboard](docs/screenshots/dashboard.png)` *(placeholder)*
- *Jobs Management Screen:* `![Jobs](docs/screenshots/jobs.png)` *(placeholder)*
- *Applicants Management Screen:* `![Applicants](docs/screenshots/applicants.png)` *(placeholder)*
- *Applications Management Screen:* `![Applications](docs/screenshots/applications.png)` *(placeholder)*

---

## Installation & Setup (Windows)

### 1. Prerequisites

- **Java 21 LTS (or higher):**
  ```powershell
  java -version
  javac -version
  ```
- **Apache Maven 3.9+:**
  ```powershell
  mvn -version
  ```
- **MySQL Server 8.0+:** Ensure the `MySQL80` Windows service is running.

### 2. Create the MySQL Database

Run the schema script against your local MySQL instance:

```powershell
mysql -u <your_mysql_username> -p < database\schema.sql
```

### 3. Configure Database Credentials

Copy the example configuration file to `config\db.properties` (which is ignored by Git):

```powershell
Copy-Item config\db.example.properties config\db.properties
```

Edit `config\db.properties` and set your local MySQL username and password:

```properties
db.url=jdbc:mysql://localhost:3306/job_track?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.username=<your_mysql_username>
db.password=<your_mysql_password>
```

### 4. Build the Project

```powershell
mvn clean package
```

### 5. Verify Database Connectivity (Optional)

```powershell
java -cp "target\classes;$env:USERPROFILE\.m2\repository\com\mysql\mysql-connector-j\8.4.0\mysql-connector-j-8.4.0.jar" com.jobtrack.db.DatabaseConnectionCheck
```

### 6. Run the Application

```powershell
java -cp "target\classes;$env:USERPROFILE\.m2\repository\com\mysql\mysql-connector-j\8.4.0\mysql-connector-j-8.4.0.jar" com.jobtrack.Main
```

---

## Developer Instructions

- **Build & Package:**
  ```powershell
  mvn clean package
  ```
- **Run Unit Tests:**
  ```powershell
  mvn test
  ```
- **Test Coverage:** Unit tests in `src/test/java/com/jobtrack/` verify `JobService`, `ApplicantService`, `ApplicationService`, `DashboardService`, end-to-end workflows, and 6,000-row table filtering using in-memory DAO stubs.

---

## Known Limitations

- Live MySQL integration and CRUD execution against a running database have not been verified in this environment because local MySQL credentials were not configured.
- Unit tests use in-memory DAO stubs rather than a live MySQL instance.
- Compilation targeting `--release 21` was verified using JDK 24; a native JDK 21 runtime was not installed locally.

## Future Improvements

- Add Testcontainers or integration tests against a dedicated test MySQL instance.
- Add CSV/PDF export for applicant and application reports.
- Add pagination or server-side filtering if datasets grow well beyond several thousand rows.
- Package a self-contained runnable distribution (e.g., shaded JAR or `jpackage` installer).

---

## Author & Repository

- **Author:** Shiv Kumar (`shivkumar077`)
- **GitHub Repository:** https://github.com/shivkumar077/job-track
