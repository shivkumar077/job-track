# JOB TRACK

JOB TRACK is a Java Swing desktop application for managing job postings, applicants, and application status tracking.

## Purpose

JOB TRACK aims to provide a clean, structured desktop workflow for recruiters and hiring teams to organize open roles, maintain applicant records, and monitor candidates as they move through hiring stages.

## Technology Stack

- **Language:** Java 21 LTS
- **UI Framework:** Java Swing
- **Build Tool:** Apache Maven

## Planned Features

- Job posting creation, editing, and status management
- Applicant profile management and job assignment
- Application status tracking across hiring stages
- Search, filtering, and summary views for postings and applicants

> **Status:** Project initialized (Maven skeleton and application entry point). Feature implementation is planned for upcoming milestones.

## Project Structure

```text
jobtrack/
├── pom.xml
├── README.md
├── .gitignore
└── src/
    ├── main/
    │   ├── java/
    │   │   └── com/
    │   │       └── jobtrack/
    │   │           ├── Main.java
    │   │           └── ui/
    │   │               └── MainFrame.java
    │   └── resources/
    └── test/
        └── java/
            └── com/
                └── jobtrack/
```

## Getting Started

### Prerequisites

- JDK 21 or higher (Java 21 LTS required)
- Apache Maven 3.8+

### Build

```bash
mvn clean package
```

### Run

```bash
java -jar target/job-track-0.1.0-SNAPSHOT.jar
```
