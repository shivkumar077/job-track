package com.jobtrack.service;

import com.jobtrack.dao.ApplicantDao;
import com.jobtrack.dao.ApplicationDao;
import com.jobtrack.dao.DaoException;
import com.jobtrack.dao.JobDao;
import com.jobtrack.db.DatabaseConfigException;
import com.jobtrack.model.Applicant;
import com.jobtrack.model.Application;
import com.jobtrack.model.ApplicationStatus;
import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;
import com.jobtrack.service.DashboardService.DashboardSummary;
import com.jobtrack.ui.UiTheme;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationWorkflowTest {

    private InMemoryJobDao jobDao;
    private InMemoryApplicantDao applicantDao;
    private InMemoryApplicationDao applicationDao;
    private JobService jobService;
    private ApplicantService applicantService;
    private ApplicationService applicationService;
    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        jobDao = new InMemoryJobDao();
        applicantDao = new InMemoryApplicantDao();
        applicationDao = new InMemoryApplicationDao();

        jobService = new JobService(jobDao, applicationDao);
        applicantService = new ApplicantService(applicantDao, applicationDao);
        applicationService = new ApplicationService(applicationDao, applicantDao, jobDao);
        dashboardService = new DashboardService(jobDao, applicantDao, applicationDao);
    }

    @Test
    void fullRecruitmentWorkflowAndDashboardMetricsWorkEndToEnd() {
        Job job = jobService.createJob(validJob("Acme Corp", "Software Engineer"));
        Applicant applicant = applicantService.createApplicant(validApplicant("Alice Smith", "alice@example.com"));

        Application app = applicationService.createApplication(applicant.getId(), job.getId());
        assertEquals(ApplicationStatus.APPLIED, app.getApplicationStatus());

        assertTrue(applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.SHORTLISTED));
        assertTrue(applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.INTERVIEW));
        assertTrue(applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.OFFERED));

        DashboardSummary summary = dashboardService.getDashboardSummary();
        assertEquals(1, summary.totalJobs());
        assertEquals(1, summary.openJobs());
        assertEquals(1, summary.totalApplicants());
        assertEquals(1, summary.totalApplications());
        assertEquals(1, summary.offeredApplications());
        assertEquals(1, summary.recentApplications().size());

        assertThrows(ServiceException.class, () -> jobService.deleteJob(job.getId()));
        assertThrows(ServiceException.class, () -> applicantService.deleteApplicant(applicant.getId()));
    }

    @Test
    void closingJobPreventsNewApplicationsAndDuplicateApplicationsAreBlocked() {
        Job job = jobService.createJob(validJob("Beta Corp", "Data Analyst"));
        Applicant applicant = applicantService.createApplicant(validApplicant("Bob Lee", "bob@example.com"));

        applicationService.createApplication(applicant.getId(), job.getId());
        assertThrows(ServiceException.class, () -> applicationService.createApplication(applicant.getId(), job.getId()));

        assertTrue(jobService.closeJob(job.getId()));
        Applicant second = applicantService.createApplicant(validApplicant("Cara Ray", "cara@example.com"));
        assertThrows(ServiceException.class, () -> applicationService.createApplication(second.getId(), job.getId()));
    }

    @Test
    void validationRejectsEmptyExcessiveAndMalformedInputs() {
        Job emptyTitle = validJob("Acme", "");
        assertThrows(ServiceException.class, () -> jobService.createJob(emptyTitle));

        Job tooLongCompany = validJob("A".repeat(151), "Engineer");
        assertThrows(ServiceException.class, () -> jobService.createJob(tooLongCompany));

        Job tooLongDescription = validJob("Acme", "Engineer");
        tooLongDescription.setJobDescription("D".repeat(10001));
        assertThrows(ServiceException.class, () -> jobService.createJob(tooLongDescription));

        Job highPrecisionSalary = validJob("Acme", "Engineer");
        highPrecisionSalary.setSalary(new BigDecimal("50000.123"));
        assertThrows(ServiceException.class, () -> jobService.createJob(highPrecisionSalary));

        Job overMaxSalary = validJob("Acme", "Engineer");
        overMaxSalary.setSalary(new BigDecimal("10000000000.00"));
        assertThrows(ServiceException.class, () -> jobService.createJob(overMaxSalary));

        Applicant invalidEmail = validApplicant("Dan", "not-an-email");
        assertThrows(ServiceException.class, () -> applicantService.createApplicant(invalidEmail));

        Applicant invalidPhone = validApplicant("Dan", "dan@example.com");
        invalidPhone.setPhone("12345");
        assertThrows(ServiceException.class, () -> applicantService.createApplicant(invalidPhone));

        Applicant tooLongCollege = validApplicant("Dan", "dan@example.com");
        tooLongCollege.setCollegeName("C".repeat(201));
        assertThrows(ServiceException.class, () -> applicantService.createApplicant(tooLongCollege));
    }

    @Test
    void errorFormatterProducesFriendlyMessagesWithoutStackTraces() {
        String serviceMsg = UiTheme.formatErrorMessage(new ServiceException("Duplicate email"), "fallback");
        assertEquals("Duplicate email", serviceMsg);

        String configMsg = UiTheme.formatErrorMessage(new DatabaseConfigException("missing"), "fallback");
        assertTrue(configMsg.contains("config/db.properties"));

        String sqlMsg = UiTheme.formatErrorMessage(
                new DaoException("wrap", new SQLException("Connection refused", "08S01")),
                "fallback"
        );
        assertTrue(sqlMsg.contains("MySQL"));
        assertFalse(sqlMsg.contains("Exception"));

        String constraintMsg = UiTheme.formatErrorMessage(
                new DaoException("wrap", new SQLIntegrityConstraintViolationException("FK", "23000")),
                "fallback"
        );
        assertTrue(constraintMsg.contains("constraint"));
    }

    private Job validJob(String company, String title) {
        Job job = new Job();
        job.setCompanyName(company);
        job.setJobTitle(title);
        job.setJobDescription("Develop and maintain backend services.");
        job.setLocation("Remote");
        job.setSalary(new BigDecimal("85000.00"));
        job.setJobStatus(JobStatus.OPEN);
        return job;
    }

    private Applicant validApplicant(String name, String email) {
        Applicant applicant = new Applicant();
        applicant.setFullName(name);
        applicant.setEmail(email);
        applicant.setPhone("+91 9876543210");
        applicant.setCollegeName("National Institute of Technology");
        return applicant;
    }

    private static class InMemoryJobDao extends JobDao {
        private final Map<Long, Job> store = new HashMap<>();
        private long nextId = 1L;

        @Override
        public Job createJob(Job job) {
            job.setId(nextId++);
            store.put(job.getId(), job);
            return job;
        }

        @Override
        public Optional<Job> getJobById(Long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Job> getAllJobs() {
            return new ArrayList<>(store.values());
        }

        @Override
        public boolean updateJob(Job job) {
            if (!store.containsKey(job.getId())) {
                return false;
            }
            store.put(job.getId(), job);
            return true;
        }

        @Override
        public boolean deleteJob(Long id) {
            return store.remove(id) != null;
        }
    }

    private static class InMemoryApplicantDao extends ApplicantDao {
        private final Map<Long, Applicant> store = new HashMap<>();
        private long nextId = 1L;

        @Override
        public Applicant createApplicant(Applicant applicant) {
            applicant.setId(nextId++);
            store.put(applicant.getId(), applicant);
            return applicant;
        }

        @Override
        public Optional<Applicant> getApplicantById(Long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Applicant> getAllApplicants() {
            return new ArrayList<>(store.values());
        }

        @Override
        public boolean updateApplicant(Applicant applicant) {
            if (!store.containsKey(applicant.getId())) {
                return false;
            }
            store.put(applicant.getId(), applicant);
            return true;
        }

        @Override
        public boolean deleteApplicant(Long id) {
            return store.remove(id) != null;
        }
    }

    private static class InMemoryApplicationDao extends ApplicationDao {
        private final Map<Long, Application> store = new HashMap<>();
        private long nextId = 1L;

        @Override
        public Application createApplication(Application application) {
            application.setId(nextId++);
            if (application.getAppliedAt() == null) {
                application.setAppliedAt(LocalDateTime.now());
            }
            store.put(application.getId(), application);
            return application;
        }

        @Override
        public Optional<Application> getApplicationById(Long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Application> getAllApplications() {
            return new ArrayList<>(store.values());
        }

        @Override
        public boolean updateApplication(Application application) {
            if (!store.containsKey(application.getId())) {
                return false;
            }
            store.put(application.getId(), application);
            return true;
        }

        @Override
        public boolean deleteApplication(Long id) {
            return store.remove(id) != null;
        }
    }
}
