package com.jobtrack.service;

import com.jobtrack.dao.ApplicantDao;
import com.jobtrack.dao.ApplicationDao;
import com.jobtrack.model.Applicant;
import com.jobtrack.model.Application;
import com.jobtrack.model.ApplicationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicantServiceTest {

    private InMemoryApplicantDao applicantDao;
    private InMemoryApplicationDao applicationDao;
    private ApplicantService applicantService;

    @BeforeEach
    void setUp() {
        applicantDao = new InMemoryApplicantDao();
        applicationDao = new InMemoryApplicationDao();
        applicantService = new ApplicantService(applicantDao, applicationDao);
    }

    @Test
    void createApplicantValidatesEmailAndPhone() {
        Applicant badEmail = validApplicant("invalid-email", "+91 9876543210");
        assertThrows(ServiceException.class, () -> applicantService.createApplicant(badEmail));

        Applicant badPhone = validApplicant("user@example.com", "123");
        assertThrows(ServiceException.class, () -> applicantService.createApplicant(badPhone));
    }

    @Test
    void createAndUpdateApplicantPreventDuplicateEmail() {
        Applicant first = applicantService.createApplicant(validApplicant("alice@example.com", "+91 9876543210"));
        Applicant second = applicantService.createApplicant(validApplicant("bob@example.com", "+91 9876543211"));

        Applicant duplicate = validApplicant("ALICE@example.com", "+91 9876543212");
        assertThrows(ServiceException.class, () -> applicantService.createApplicant(duplicate));

        second.setEmail("alice@example.com");
        assertThrows(ServiceException.class, () -> applicantService.updateApplicant(second));

        first.setFullName("Alice Updated");
        assertTrue(applicantService.updateApplicant(first));
        assertEquals("Alice Updated", applicantDao.getApplicantById(first.getId()).orElseThrow().getFullName());
    }

    @Test
    void deleteApplicantRejectsApplicantWithExistingApplications() {
        Applicant applicant = applicantService.createApplicant(validApplicant("alice@example.com", "+91 9876543210"));
        applicationDao.createApplication(new Application(1L, applicant.getId(), 5L, ApplicationStatus.APPLIED, null, null));

        assertThrows(ServiceException.class, () -> applicantService.deleteApplicant(applicant.getId()));
    }

    private Applicant validApplicant(String email, String phone) {
        Applicant applicant = new Applicant();
        applicant.setFullName("Test Candidate");
        applicant.setEmail(email);
        applicant.setPhone(phone);
        applicant.setCollegeName("Example Institute of Technology");
        return applicant;
    }

    private static class InMemoryApplicantDao extends ApplicantDao {
        private final Map<Long, Applicant> store = new HashMap<>();
        private long nextId = 1L;

        @Override
        public Applicant createApplicant(Applicant applicant) {
            applicant.setId(nextId++);
            store.put(applicant.getId(), copy(applicant));
            return applicant;
        }

        @Override
        public Optional<Applicant> getApplicantById(Long id) {
            Applicant found = store.get(id);
            return Optional.ofNullable(found != null ? copy(found) : null);
        }

        @Override
        public List<Applicant> getAllApplicants() {
            List<Applicant> result = new ArrayList<>();
            for (Applicant a : store.values()) {
                result.add(copy(a));
            }
            return result;
        }

        @Override
        public boolean updateApplicant(Applicant applicant) {
            if (!store.containsKey(applicant.getId())) {
                return false;
            }
            store.put(applicant.getId(), copy(applicant));
            return true;
        }

        private Applicant copy(Applicant a) {
            return new Applicant(
                    a.getId(),
                    a.getFullName(),
                    a.getEmail(),
                    a.getPhone(),
                    a.getCollegeName(),
                    a.getCreatedAt(),
                    a.getUpdatedAt()
            );
        }

        @Override
        public boolean deleteApplicant(Long id) {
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
