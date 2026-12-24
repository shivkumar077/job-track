package com.jobtrack.service;

import com.jobtrack.dao.ApplicantDao;
import com.jobtrack.dao.ApplicationDao;
import com.jobtrack.dao.JobDao;
import com.jobtrack.model.Applicant;
import com.jobtrack.model.Application;
import com.jobtrack.model.ApplicationStatus;
import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationServiceTest {

    private InMemoryApplicationDao applicationDao;
    private InMemoryApplicantDao applicantDao;
    private InMemoryJobDao jobDao;
    private ApplicationService applicationService;

    private Applicant applicant;
    private Job openJob;
    private Job closedJob;

    @BeforeEach
    void setUp() {
        applicationDao = new InMemoryApplicationDao();
        applicantDao = new InMemoryApplicantDao();
        jobDao = new InMemoryJobDao();
        applicationService = new ApplicationService(applicationDao, applicantDao, jobDao);

        applicant = new Applicant(1L, "Test Candidate", "candidate@example.com", "+91 9876543210", "Tech University", null, null);
        applicantDao.save(applicant);

        openJob = new Job(10L, "Acme Corp", "Java Developer", "Develop Java apps.", "Remote", null, JobStatus.OPEN, null, null);
        closedJob = new Job(11L, "Beta Corp", "QA Engineer", "Test apps.", "Pune", null, JobStatus.CLOSED, null, null);
        jobDao.save(openJob);
        jobDao.save(closedJob);
    }

    @Test
    void createApplicationSucceedsForOpenJobWithAppliedStatus() {
        Application created = applicationService.createApplication(applicant.getId(), openJob.getId());

        assertEquals(ApplicationStatus.APPLIED, created.getApplicationStatus());
        assertEquals(1, applicationDao.getAllApplications().size());
    }

    @Test
    void createApplicationRejectsClosedJob() {
        ServiceException ex = assertThrows(
                ServiceException.class,
                () -> applicationService.createApplication(applicant.getId(), closedJob.getId())
        );
        assertTrue(ex.getMessage().contains("OPEN"));
    }

    @Test
    void createApplicationRejectsMissingApplicantOrJob() {
        assertThrows(ServiceException.class, () -> applicationService.createApplication(999L, openJob.getId()));
        assertThrows(ServiceException.class, () -> applicationService.createApplication(applicant.getId(), 999L));
    }

    @Test
    void createApplicationPreventsDuplicateSubmission() {
        applicationService.createApplication(applicant.getId(), openJob.getId());

        ServiceException ex = assertThrows(
                ServiceException.class,
                () -> applicationService.createApplication(applicant.getId(), openJob.getId())
        );
        assertTrue(ex.getMessage().contains("already applied"));
    }

    @Test
    void validStatusTransitionsAdvanceToOfferedOrRejected() {
        Application app1 = applicationService.createApplication(applicant.getId(), openJob.getId());

        assertTrue(applicationService.updateApplicationStatus(app1.getId(), ApplicationStatus.SHORTLISTED));
        assertTrue(applicationService.updateApplicationStatus(app1.getId(), ApplicationStatus.INTERVIEW));
        assertTrue(applicationService.updateApplicationStatus(app1.getId(), ApplicationStatus.OFFERED));
        assertEquals(ApplicationStatus.OFFERED, applicationDao.getApplicationById(app1.getId()).orElseThrow().getApplicationStatus());

        Job secondOpenJob = new Job(12L, "Gamma Corp", "Platform Engineer", "Cloud work.", "Hybrid", null, JobStatus.OPEN, null, null);
        jobDao.save(secondOpenJob);
        Application app2 = applicationService.createApplication(applicant.getId(), secondOpenJob.getId());

        assertTrue(applicationService.updateApplicationStatus(app2.getId(), ApplicationStatus.SHORTLISTED));
        assertTrue(applicationService.updateApplicationStatus(app2.getId(), ApplicationStatus.INTERVIEW));
        assertTrue(applicationService.updateApplicationStatus(app2.getId(), ApplicationStatus.REJECTED));
        assertEquals(ApplicationStatus.REJECTED, applicationDao.getApplicationById(app2.getId()).orElseThrow().getApplicationStatus());
    }

    @Test
    void invalidAndTerminalTransitionsAreRejected() {
        Application app = applicationService.createApplication(applicant.getId(), openJob.getId());

        assertFalse(applicationService.isValidTransition(ApplicationStatus.APPLIED, ApplicationStatus.INTERVIEW));
        assertThrows(ServiceException.class, () -> applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.INTERVIEW));
        assertThrows(ServiceException.class, () -> applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.OFFERED));

        applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.SHORTLISTED);
        assertThrows(ServiceException.class, () -> applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.APPLIED));

        applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.INTERVIEW);
        applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.OFFERED);

        assertThrows(ServiceException.class, () -> applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.REJECTED));
        assertThrows(ServiceException.class, () -> applicationService.updateApplicationStatus(app.getId(), ApplicationStatus.INTERVIEW));
    }

    private static class InMemoryApplicationDao extends ApplicationDao {
        private final Map<Long, Application> store = new HashMap<>();
        private long nextId = 1L;

        @Override
        public Application createApplication(Application application) {
            application.setId(nextId++);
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
    }

    private static class InMemoryApplicantDao extends ApplicantDao {
        private final Map<Long, Applicant> store = new HashMap<>();

        void save(Applicant applicant) {
            store.put(applicant.getId(), applicant);
        }

        @Override
        public Optional<Applicant> getApplicantById(Long id) {
            return Optional.ofNullable(store.get(id));
        }
    }

    private static class InMemoryJobDao extends JobDao {
        private final Map<Long, Job> store = new HashMap<>();

        void save(Job job) {
            store.put(job.getId(), job);
        }

        @Override
        public Optional<Job> getJobById(Long id) {
            return Optional.ofNullable(store.get(id));
        }
    }
}
