package com.jobtrack.service;

import com.jobtrack.dao.ApplicantDao;
import com.jobtrack.dao.ApplicationDao;
import com.jobtrack.dao.JobDao;
import com.jobtrack.model.Applicant;
import com.jobtrack.model.Application;
import com.jobtrack.model.ApplicationStatus;
import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;
import com.jobtrack.service.DashboardService.DashboardSummary;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardServiceTest {

    @Test
    void getDashboardSummaryComputesAllCountsAndLatestFiveApplications() {
        JobDao jobDao = new StubJobDao(List.of(
                new Job(1L, "Acme", "Java Dev", "Desc", "Remote", null, JobStatus.OPEN, null, null),
                new Job(2L, "Beta", "QA", "Desc", "Pune", null, JobStatus.OPEN, null, null),
                new Job(3L, "Gamma", "PM", "Desc", "Delhi", null, JobStatus.CLOSED, null, null)
        ));

        ApplicantDao applicantDao = new StubApplicantDao(List.of(
                new Applicant(10L, "Alice", "alice@example.com", "9876543210", "College A", null, null),
                new Applicant(11L, "Bob", "bob@example.com", "9876543211", "College B", null, null)
        ));

        LocalDateTime base = LocalDateTime.of(2026, 12, 1, 10, 0);
        ApplicationDao applicationDao = new StubApplicationDao(List.of(
                new Application(101L, 10L, 1L, ApplicationStatus.APPLIED, base.plusDays(1), null),
                new Application(102L, 11L, 1L, ApplicationStatus.SHORTLISTED, base.plusDays(2), null),
                new Application(103L, 10L, 2L, ApplicationStatus.INTERVIEW, base.plusDays(3), null),
                new Application(104L, 11L, 2L, ApplicationStatus.OFFERED, base.plusDays(4), null),
                new Application(105L, 10L, 3L, ApplicationStatus.REJECTED, base.plusDays(5), null),
                new Application(106L, 11L, 3L, ApplicationStatus.SHORTLISTED, base.plusDays(6), null)
        ));

        DashboardService service = new DashboardService(jobDao, applicantDao, applicationDao);
        DashboardSummary summary = service.getDashboardSummary();

        assertEquals(3, summary.totalJobs());
        assertEquals(2, summary.openJobs());
        assertEquals(1, summary.closedJobs());
        assertEquals(2, summary.totalApplicants());
        assertEquals(6, summary.totalApplications());
        assertEquals(1, summary.appliedApplications());
        assertEquals(2, summary.shortlistedApplications());
        assertEquals(1, summary.interviewApplications());
        assertEquals(1, summary.offeredApplications());
        assertEquals(1, summary.rejectedApplications());

        assertEquals(5, summary.recentApplications().size());
        assertEquals(106L, summary.recentApplications().get(0).id());
        assertEquals("Bob", summary.recentApplications().get(0).applicantName());
        assertEquals("Gamma", summary.recentApplications().get(0).companyName());
        assertEquals(102L, summary.recentApplications().get(4).id());
    }

    @Test
    void getDashboardSummaryHandlesEmptyData() {
        DashboardService service = new DashboardService(
                new StubJobDao(List.of()),
                new StubApplicantDao(List.of()),
                new StubApplicationDao(List.of())
        );

        DashboardSummary summary = service.getDashboardSummary();

        assertEquals(0, summary.totalJobs());
        assertEquals(0, summary.openJobs());
        assertEquals(0, summary.closedJobs());
        assertEquals(0, summary.totalApplicants());
        assertEquals(0, summary.totalApplications());
        assertTrue(summary.recentApplications().isEmpty());
    }

    private static class StubJobDao extends JobDao {
        private final List<Job> jobs;

        StubJobDao(List<Job> jobs) {
            this.jobs = jobs;
        }

        @Override
        public List<Job> getAllJobs() {
            return jobs;
        }
    }

    private static class StubApplicantDao extends ApplicantDao {
        private final List<Applicant> applicants;

        StubApplicantDao(List<Applicant> applicants) {
            this.applicants = applicants;
        }

        @Override
        public List<Applicant> getAllApplicants() {
            return applicants;
        }
    }

    private static class StubApplicationDao extends ApplicationDao {
        private final List<Application> applications;

        StubApplicationDao(List<Application> applications) {
            this.applications = applications;
        }

        @Override
        public List<Application> getAllApplications() {
            return applications;
        }
    }
}
