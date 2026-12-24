package com.jobtrack.service;

import com.jobtrack.dao.ApplicantDao;
import com.jobtrack.dao.ApplicationDao;
import com.jobtrack.dao.DaoException;
import com.jobtrack.model.Applicant;
import com.jobtrack.model.Application;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.regex.Pattern;

public class ApplicantService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+?[0-9\\s()-]{7,25}$");

    private final ApplicantDao applicantDao;
    private final ApplicationDao applicationDao;

    public ApplicantService() {
        this(new ApplicantDao(), new ApplicationDao());
    }

    public ApplicantService(ApplicantDao applicantDao, ApplicationDao applicationDao) {
        this.applicantDao = applicantDao;
        this.applicationDao = applicationDao;
    }

    public List<Applicant> getAllApplicants() {
        return applicantDao.getAllApplicants();
    }

    public Applicant createApplicant(Applicant applicant) {
        validateApplicant(applicant, false);
        ensureUniqueEmail(applicant.getEmail(), null);
        try {
            return applicantDao.createApplicant(applicant);
        } catch (DaoException e) {
            if (isConstraintViolation(e)) {
                throw new ServiceException("An applicant with this email address is already registered.", e);
            }
            throw e;
        }
    }

    public boolean updateApplicant(Applicant applicant) {
        validateApplicant(applicant, true);
        ensureUniqueEmail(applicant.getEmail(), applicant.getId());
        try {
            return applicantDao.updateApplicant(applicant);
        } catch (DaoException e) {
            if (isConstraintViolation(e)) {
                throw new ServiceException("An applicant with this email address is already registered.", e);
            }
            throw e;
        }
    }

    public boolean deleteApplicant(Long applicantId) {
        if (applicantId == null) {
            throw new ServiceException("Applicant ID is required.");
        }

        for (Application application : applicationDao.getAllApplications()) {
            if (applicantId.equals(application.getApplicantId())) {
                throw new ServiceException("This applicant cannot be deleted because they have existing applications.");
            }
        }

        try {
            return applicantDao.deleteApplicant(applicantId);
        } catch (DaoException e) {
            if (isConstraintViolation(e)) {
                throw new ServiceException("This applicant cannot be deleted because they have existing applications.", e);
            }
            throw e;
        }
    }

    private void ensureUniqueEmail(String email, Long currentApplicantId) {
        for (Applicant existing : applicantDao.getAllApplicants()) {
            if (existing.getEmail() != null && existing.getEmail().equalsIgnoreCase(email)) {
                if (currentApplicantId == null || !currentApplicantId.equals(existing.getId())) {
                    throw new ServiceException("An applicant with this email address is already registered.");
                }
            }
        }
    }

    private void validateApplicant(Applicant applicant, boolean requireId) {
        if (applicant == null) {
            throw new ServiceException("Applicant details are required.");
        }
        if (requireId && applicant.getId() == null) {
            throw new ServiceException("Applicant ID is required for update.");
        }

        String fullName = trimToEmpty(applicant.getFullName());
        String email = trimToEmpty(applicant.getEmail());
        String phone = trimToEmpty(applicant.getPhone());
        String college = trimToEmpty(applicant.getCollegeName());

        if (fullName.isEmpty()) {
            throw new ServiceException("Full name is required.");
        }
        if (fullName.length() > 150) {
            throw new ServiceException("Full name must be 150 characters or fewer.");
        }
        if (email.isEmpty()) {
            throw new ServiceException("Email is required.");
        }
        if (email.length() > 255) {
            throw new ServiceException("Email must be 255 characters or fewer.");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ServiceException("Enter a valid email address.");
        }
        if (phone.isEmpty()) {
            throw new ServiceException("Phone number is required.");
        }
        if (phone.length() > 30 || !isValidPhone(phone)) {
            throw new ServiceException("Enter a valid phone number (7-20 digits).");
        }
        if (college.isEmpty()) {
            throw new ServiceException("College name is required.");
        }
        if (college.length() > 200) {
            throw new ServiceException("College name must be 200 characters or fewer.");
        }

        applicant.setFullName(fullName);
        applicant.setEmail(email);
        applicant.setPhone(phone);
        applicant.setCollegeName(college);
    }

    private boolean isValidPhone(String phone) {
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            return false;
        }
        long digits = phone.chars().filter(Character::isDigit).count();
        return digits >= 7 && digits <= 20;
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
