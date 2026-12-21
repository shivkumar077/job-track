# JOB TRACK — Database Setup

MySQL 8.0+ schema for JOB TRACK using `InnoDB` and `utf8mb4`.

## Schema Overview

- **Database:** `job_track`
- **Tables:**
  - `jobs`: Job postings (`id`, `company_name`, `job_title`, `job_description`, `location`, `salary`, `job_status` [`OPEN`, `CLOSED`], `created_at`, `updated_at`)
  - `applicants`: Candidate profiles (`id`, `full_name`, `email` [unique], `phone`, `college_name`, `created_at`, `updated_at`)
  - `applications`: Candidate applications linking `applicants` and `jobs` (`id`, `applicant_id`, `job_id`, `status` [`APPLIED`, `SHORTLISTED`, `INTERVIEW`, `OFFERED`, `REJECTED`], `applied_at`, `updated_at`)

## Key Constraints

- `UNIQUE (applicant_id, job_id)` on `applications` prevents duplicate applications to the same job.
- `ON DELETE RESTRICT` on `applications.job_id` prevents deleting jobs with existing applications.
- `ON DELETE RESTRICT` on `applications.applicant_id` prevents deleting applicants with existing applications.
- `ENUM` constraints enforce valid `job_status` and `applications.status` values.

## Usage

Execute the schema against a local MySQL instance:

```bash
mysql -u <username> -p < database/schema.sql
```
