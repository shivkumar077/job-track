package com.jobtrack.model;

import java.time.LocalDateTime;

public class Application {

    private Long id;
    private Long applicantId;
    private Long jobId;
    private ApplicationStatus applicationStatus;
    private LocalDateTime appliedAt;
    private LocalDateTime updatedAt;

    public Application() {
    }

    public Application(
            Long id,
            Long applicantId,
            Long jobId,
            ApplicationStatus applicationStatus,
            LocalDateTime appliedAt,
            LocalDateTime updatedAt) {
        this.id = id;
        this.applicantId = applicantId;
        this.jobId = jobId;
        this.applicationStatus = applicationStatus;
        this.appliedAt = appliedAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getApplicantId() {
        return applicantId;
    }

    public void setApplicantId(Long applicantId) {
        this.applicantId = applicantId;
    }

    public Long getJobId() {
        return jobId;
    }

    public void setJobId(Long jobId) {
        this.jobId = jobId;
    }

    public ApplicationStatus getApplicationStatus() {
        return applicationStatus;
    }

    public void setApplicationStatus(ApplicationStatus applicationStatus) {
        this.applicationStatus = applicationStatus;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public void setAppliedAt(LocalDateTime appliedAt) {
        this.appliedAt = appliedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "Application{"
                + "id=" + id
                + ", applicantId=" + applicantId
                + ", jobId=" + jobId
                + ", applicationStatus=" + applicationStatus
                + ", appliedAt=" + appliedAt
                + ", updatedAt=" + updatedAt
                + '}';
    }
}
