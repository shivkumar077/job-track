package com.jobtrack.service;

import com.jobtrack.dao.ApplicantDao;
import com.jobtrack.dao.ApplicationDao;
import com.jobtrack.dao.JobDao;
import com.jobtrack.model.Applicant;
import com.jobtrack.model.Application;
import com.jobtrack.model.ApplicationStatus;
import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DashboardService {

    private static final int RECENT_LIMIT = 5;

    private final JobDao jobDao;
    private final ApplicantDao applicantDao;
    private final ApplicationDao applicationDao;

    public DashboardService() {
        this(new JobDao(), new ApplicantDao(), new ApplicationDao());
    }

    public DashboardService(JobDao jobDao, ApplicantDao applicantDao, ApplicationDao applicationDao) {
        this.jobDao = jobDao;
        this.applicantDao = applicantDao;
        this.applicationDao = applicationDao;
    }

    public record RecentApplication(
            Long id,
            String applicantName,
            String companyName,
            String jobTitle,
            ApplicationStatus status,
            LocalDateTime appliedAt
    ) {
    }

    public record DashboardSummary(
            int totalJobs,
            int openJobs,
            int closedJobs,
            int totalApplicants,
            int totalApplications,
            int appliedApplications,
            int shortlistedApplications,
            int interviewApplications,
            int offeredApplications,
            int rejectedApplications,
            List<RecentApplication> recentApplications
    ) {
    }

    public DashboardSummary getDashboardSummary() {
        List<Job> jobs = jobDao.getAllJobs();
        List<Applicant> applicants = applicantDao.getAllApplicants();
        List<Application> applications = applicationDao.getAllApplications();

        int openJobs = 0;
        int closedJobs = 0;
        Map<Long, Job> jobsById = new HashMap<>();
        for (Job job : jobs) {
            if (job.getId() != null) {
                jobsById.put(job.getId(), job);
            }
            if (job.getJobStatus() == JobStatus.OPEN) {
                openJobs++;
            } else if (job.getJobStatus() == JobStatus.CLOSED) {
                closedJobs++;
            }
        }

        Map<Long, Applicant> applicantsById = new HashMap<>();
        for (Applicant applicant : applicants) {
            if (applicant.getId() != null) {
                applicantsById.put(applicant.getId(), applicant);
            }
        }

        int applied = 0;
        int shortlisted = 0;
        int interview = 0;
        int offered = 0;
        int rejected = 0;
        for (Application application : applications) {
            ApplicationStatus status = application.getApplicationStatus();
            if (status == null) {
                continue;
            }
            switch (status) {
                case APPLIED -> applied++;
                case SHORTLISTED -> shortlisted++;
                case INTERVIEW -> interview++;
                case OFFERED -> offered++;
                case REJECTED -> rejected++;
            }
        }

        List<Application> sortedApplications = new ArrayList<>(applications);
        sortedApplications.sort(
                Comparator.comparing(Application::getAppliedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Application::getId, Comparator.nullsLast(Comparator.reverseOrder()))
        );

        List<RecentApplication> recent = new ArrayList<>();
        int limit = Math.min(RECENT_LIMIT, sortedApplications.size());
        for (int i = 0; i < limit; i++) {
            Application app = sortedApplications.get(i);
            Applicant applicant = applicantsById.get(app.getApplicantId());
            Job job = jobsById.get(app.getJobId());

            String applicantName = applicant != null ? applicant.getFullName() : "Applicant #" + app.getApplicantId();
            String companyName = job != null ? job.getCompanyName() : "—";
            String jobTitle = job != null ? job.getJobTitle() : "Job #" + app.getJobId();

            recent.add(new RecentApplication(
                    app.getId(),
                    applicantName,
                    companyName,
                    jobTitle,
                    app.getApplicationStatus(),
                    app.getAppliedAt()
            ));
        }

        return new DashboardSummary(
                jobs.size(),
                openJobs,
                closedJobs,
                applicants.size(),
                applications.size(),
                applied,
                shortlisted,
                interview,
                offered,
                rejected,
                List.copyOf(recent)
        );
    }
}
