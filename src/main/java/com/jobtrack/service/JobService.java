package com.jobtrack.service;

import com.jobtrack.dao.ApplicationDao;
import com.jobtrack.dao.DaoException;
import com.jobtrack.dao.JobDao;
import com.jobtrack.model.Application;
import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

public class JobService {

    private static final BigDecimal MAX_SALARY = new BigDecimal("9999999999.99");

    private final JobDao jobDao;
    private final ApplicationDao applicationDao;

    public JobService() {
        this(new JobDao(), new ApplicationDao());
    }

    public JobService(JobDao jobDao, ApplicationDao applicationDao) {
        this.jobDao = jobDao;
        this.applicationDao = applicationDao;
    }

    public List<Job> getAllJobs() {
        return jobDao.getAllJobs();
    }

    public List<Job> getOpenJobs() {
        List<Job> openJobs = new ArrayList<>();
        for (Job job : jobDao.getAllJobs()) {
            if (job.getJobStatus() == JobStatus.OPEN) {
                openJobs.add(job);
            }
        }
        return openJobs;
    }

    public Job createJob(Job job) {
        validateJob(job, false);
        if (job.getJobStatus() == null) {
            job.setJobStatus(JobStatus.OPEN);
        }
        return jobDao.createJob(job);
    }

    public boolean updateJob(Job job) {
        validateJob(job, true);
        if (job.getJobStatus() == null) {
            job.setJobStatus(JobStatus.OPEN);
        }
        return jobDao.updateJob(job);
    }

    public boolean openJob(Long jobId) {
        return changeJobStatus(jobId, JobStatus.OPEN);
    }

    public boolean closeJob(Long jobId) {
        return changeJobStatus(jobId, JobStatus.CLOSED);
    }

    public boolean deleteJob(Long jobId) {
        if (jobId == null) {
            throw new ServiceException("Job ID is required.");
        }

        for (Application application : applicationDao.getAllApplications()) {
            if (jobId.equals(application.getJobId())) {
                throw new ServiceException("This job cannot be deleted because it has existing applications.");
            }
        }

        try {
            return jobDao.deleteJob(jobId);
        } catch (DaoException e) {
            if (isConstraintViolation(e)) {
                throw new ServiceException("This job cannot be deleted because it has existing applications.", e);
            }
            throw e;
        }
    }

    private boolean changeJobStatus(Long jobId, JobStatus targetStatus) {
        if (jobId == null) {
            throw new ServiceException("Job ID is required.");
        }
        Job job = jobDao.getJobById(jobId)
                .orElseThrow(() -> new ServiceException("Job not found."));
        job.setJobStatus(targetStatus);
        return jobDao.updateJob(job);
    }

    private void validateJob(Job job, boolean requireId) {
        if (job == null) {
            throw new ServiceException("Job details are required.");
        }
        if (requireId && job.getId() == null) {
            throw new ServiceException("Job ID is required for update.");
        }

        String company = trimToEmpty(job.getCompanyName());
        String title = trimToEmpty(job.getJobTitle());
        String location = trimToEmpty(job.getLocation());
        String description = trimToEmpty(job.getJobDescription());

        if (company.isEmpty()) {
            throw new ServiceException("Company name is required.");
        }
        if (company.length() > 150) {
            throw new ServiceException("Company name must be 150 characters or fewer.");
        }
        if (title.isEmpty()) {
            throw new ServiceException("Job title is required.");
        }
        if (title.length() > 150) {
            throw new ServiceException("Job title must be 150 characters or fewer.");
        }
        if (location.isEmpty()) {
            throw new ServiceException("Location is required.");
        }
        if (location.length() > 150) {
            throw new ServiceException("Location must be 150 characters or fewer.");
        }
        if (description.isEmpty()) {
            throw new ServiceException("Job description is required.");
        }
        if (description.length() > 10000) {
            throw new ServiceException("Job description must be 10,000 characters or fewer.");
        }

        BigDecimal salary = job.getSalary();
        if (salary != null) {
            if (salary.compareTo(BigDecimal.ZERO) < 0) {
                throw new ServiceException("Salary cannot be negative.");
            }
            if (salary.scale() > 2 || salary.compareTo(MAX_SALARY) > 0) {
                throw new ServiceException("Salary must be up to 9,999,999,999.99 with at most 2 decimal places.");
            }
        }

        job.setCompanyName(company);
        job.setJobTitle(title);
        job.setLocation(location);
        job.setJobDescription(description);
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean isConstraintViolation(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof SQLIntegrityConstraintViolationException) {
                return true;
            }
            if (current instanceof SQLException sqlEx && "23000".equals(sqlEx.getSQLState())) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
