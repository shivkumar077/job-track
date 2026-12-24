package com.jobtrack.service;

import com.jobtrack.dao.ApplicantDao;
import com.jobtrack.dao.ApplicationDao;
import com.jobtrack.dao.DaoException;
import com.jobtrack.dao.JobDao;
import com.jobtrack.model.Application;
import com.jobtrack.model.ApplicationStatus;
import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ApplicationService {

    private static final Map<ApplicationStatus, List<ApplicationStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(ApplicationStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(ApplicationStatus.APPLIED, List.of(ApplicationStatus.SHORTLISTED));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.SHORTLISTED, List.of(ApplicationStatus.INTERVIEW));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.INTERVIEW, List.of(ApplicationStatus.OFFERED, ApplicationStatus.REJECTED));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.OFFERED, List.of());
        ALLOWED_TRANSITIONS.put(ApplicationStatus.REJECTED, List.of());
    }

    private final ApplicationDao applicationDao;
    private final ApplicantDao applicantDao;
    private final JobDao jobDao;

    public ApplicationService() {
        this(new ApplicationDao(), new ApplicantDao(), new JobDao());
    }

    public ApplicationService(ApplicationDao applicationDao, ApplicantDao applicantDao, JobDao jobDao) {
        this.applicationDao = applicationDao;
        this.applicantDao = applicantDao;
        this.jobDao = jobDao;
    }

    public List<Application> getAllApplications() {
        return applicationDao.getAllApplications();
    }

    public List<ApplicationStatus> getAllowedNextStatuses(ApplicationStatus current) {
        if (current == null) {
            return List.of();
        }
        return ALLOWED_TRANSITIONS.getOrDefault(current, List.of());
    }

    public boolean isValidTransition(ApplicationStatus from, ApplicationStatus to) {
        if (from == null || to == null) {
            return false;
        }
        return getAllowedNextStatuses(from).contains(to);
    }

    public Application createApplication(Application application) {
        if (application == null) {
            throw new ServiceException("Application details are required.");
        }
        return createApplication(application.getApplicantId(), application.getJobId());
    }

    public Application createApplication(Long applicantId, Long jobId) {
        if (applicantId == null) {
            throw new ServiceException("Applicant is required.");
        }
        if (jobId == null) {
            throw new ServiceException("Job is required.");
        }

        applicantDao.getApplicantById(applicantId)
                .orElseThrow(() -> new ServiceException("Selected applicant does not exist."));

        Job job = jobDao.getJobById(jobId)
                .orElseThrow(() -> new ServiceException("Selected job does not exist."));

        if (job.getJobStatus() != JobStatus.OPEN) {
            throw new ServiceException("Applications can only be submitted for OPEN jobs.");
        }

        for (Application existing : applicationDao.getAllApplications()) {
            if (applicantId.equals(existing.getApplicantId()) && jobId.equals(existing.getJobId())) {
                throw new ServiceException("This applicant has already applied for the selected job.");
            }
        }

        Application application = new Application();
        application.setApplicantId(applicantId);
        application.setJobId(jobId);
        application.setApplicationStatus(ApplicationStatus.APPLIED);

        try {
            return applicationDao.createApplication(application);
        } catch (DaoException e) {
            if (isConstraintViolation(e)) {
                throw new ServiceException("This applicant has already applied for the selected job.", e);
            }
            throw e;
        }
    }

    public boolean updateApplicationStatus(Long applicationId, ApplicationStatus targetStatus) {
        if (applicationId == null) {
            throw new ServiceException("Application ID is required.");
        }
        if (targetStatus == null) {
            throw new ServiceException("Target application status is required.");
        }

        Application existing = applicationDao.getApplicationById(applicationId)
                .orElseThrow(() -> new ServiceException("Application not found."));

        ApplicationStatus currentStatus = existing.getApplicationStatus();
        if (getAllowedNextStatuses(currentStatus).isEmpty()) {
            throw new ServiceException("Applications in " + currentStatus + " status cannot be transitioned further.");
        }
        if (!isValidTransition(currentStatus, targetStatus)) {
            throw new ServiceException("Invalid status transition from " + currentStatus + " to " + targetStatus + ".");
        }

        existing.setApplicationStatus(targetStatus);
        return applicationDao.updateApplication(existing);
    }

    public boolean deleteApplication(Long applicationId) {
        if (applicationId == null) {
            throw new ServiceException("Application ID is required.");
        }
        return applicationDao.deleteApplication(applicationId);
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
