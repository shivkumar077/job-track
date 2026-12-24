package com.jobtrack.service;

import com.jobtrack.dao.ApplicationDao;
import com.jobtrack.dao.JobDao;
import com.jobtrack.model.Application;
import com.jobtrack.model.ApplicationStatus;
import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JobServiceTest {

    private InMemoryJobDao jobDao;
    private InMemoryApplicationDao applicationDao;
    private JobService jobService;

    @BeforeEach
    void setUp() {
        jobDao = new InMemoryJobDao();
        applicationDao = new InMemoryApplicationDao();
        jobService = new JobService(jobDao, applicationDao);
    }

    @Test
    void createJobDefaultsToOpenStatus() {
        Job job = validJob();
        job.setJobStatus(null);

        Job created = jobService.createJob(job);

        assertEquals(1L, created.getId());
        assertEquals(JobStatus.OPEN, created.getJobStatus());
    }

    @Test
    void createJobRejectsBlankRequiredFieldsAndNegativeSalary() {
        Job missingCompany = validJob();
        missingCompany.setCompanyName("   ");
        assertThrows(ServiceException.class, () -> jobService.createJob(missingCompany));

        Job negativeSalary = validJob();
        negativeSalary.setSalary(new BigDecimal("-100.00"));
        assertThrows(ServiceException.class, () -> jobService.createJob(negativeSalary));
    }

    @Test
    void openAndCloseJobUpdatesStatus() {
        Job created = jobService.createJob(validJob());

        assertTrue(jobService.closeJob(created.getId()));
        assertEquals(JobStatus.CLOSED, jobDao.getJobById(created.getId()).orElseThrow().getJobStatus());

        assertTrue(jobService.openJob(created.getId()));
        assertEquals(JobStatus.OPEN, jobDao.getJobById(created.getId()).orElseThrow().getJobStatus());
    }

    @Test
    void deleteJobRejectsJobWithExistingApplications() {
        Job created = jobService.createJob(validJob());
        applicationDao.createApplication(new Application(1L, 10L, created.getId(), ApplicationStatus.APPLIED, null, null));

        ServiceException ex = assertThrows(ServiceException.class, () -> jobService.deleteJob(created.getId()));
        assertTrue(ex.getMessage().contains("existing applications"));
    }

    @Test
    void deleteJobSucceedsWhenNoApplicationsExist() {
        Job created = jobService.createJob(validJob());

        assertTrue(jobService.deleteJob(created.getId()));
        assertTrue(jobDao.getAllJobs().isEmpty());
    }

    private Job validJob() {
        Job job = new Job();
        job.setCompanyName("Acme Corp");
        job.setJobTitle("Backend Engineer");
        job.setJobDescription("Build Java services.");
        job.setLocation("Bengaluru");
        job.setSalary(new BigDecimal("95000.00"));
        job.setJobStatus(JobStatus.OPEN);
        return job;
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

    private static class InMemoryApplicationDao extends ApplicationDao {
        private final List<Application> applications = new ArrayList<>();

        @Override
        public Application createApplication(Application application) {
            applications.add(application);
            return application;
        }

        @Override
        public List<Application> getAllApplications() {
            return new ArrayList<>(applications);
        }
    }
}
