package com.jobtrack.dao;

import com.jobtrack.db.DatabaseConnection;
import com.jobtrack.model.Application;
import com.jobtrack.model.ApplicationStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class ApplicationDao {

    private static final String INSERT_SQL = """
            INSERT INTO applications (applicant_id, job_id, status)
            VALUES (?, ?, ?)
            """;

    private static final String SELECT_BY_ID_SQL = """
            SELECT id, applicant_id, job_id, status, applied_at, updated_at
            FROM applications
            WHERE id = ?
            """;

    private static final String SELECT_ALL_SQL = """
            SELECT id, applicant_id, job_id, status, applied_at, updated_at
            FROM applications
            ORDER BY id DESC
            """;

    private static final String UPDATE_SQL = """
            UPDATE applications
            SET applicant_id = ?, job_id = ?, status = ?
            WHERE id = ?
            """;

    private static final String DELETE_SQL = "DELETE FROM applications WHERE id = ?";

    public Application createApplication(Application application) {
        Objects.requireNonNull(application, "Application must not be null.");
        Objects.requireNonNull(application.getApplicantId(), "Applicant ID must not be null.");
        Objects.requireNonNull(application.getJobId(), "Job ID must not be null.");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            bindApplicationParameters(statement, application);
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    application.setId(generatedKeys.getLong(1));
                }
            }
            return application;
        } catch (SQLException e) {
            throw new DaoException("Failed to create application.", e);
        }
    }

    public Optional<Application> getApplicationById(Long id) {
        Objects.requireNonNull(id, "Application ID must not be null.");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID_SQL)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapRow(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Failed to fetch application by id: " + id, e);
        }
    }

    public List<Application> getAllApplications() {
        List<Application> applications = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                applications.add(mapRow(resultSet));
            }
            return applications;
        } catch (SQLException e) {
            throw new DaoException("Failed to fetch all applications.", e);
        }
    }

    public boolean updateApplication(Application application) {
        Objects.requireNonNull(application, "Application must not be null.");
        Objects.requireNonNull(application.getId(), "Application ID must not be null.");
        Objects.requireNonNull(application.getApplicantId(), "Applicant ID must not be null.");
        Objects.requireNonNull(application.getJobId(), "Job ID must not be null.");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {
            bindApplicationParameters(statement, application);
            statement.setLong(4, application.getId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Failed to update application with id: " + application.getId(), e);
        }
    }

    public boolean deleteApplication(Long id) {
        Objects.requireNonNull(id, "Application ID must not be null.");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_SQL)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Failed to delete application with id: " + id, e);
        }
    }

    private void bindApplicationParameters(PreparedStatement statement, Application application) throws SQLException {
        statement.setLong(1, application.getApplicantId());
        statement.setLong(2, application.getJobId());

        ApplicationStatus status = application.getApplicationStatus() != null
                ? application.getApplicationStatus()
                : ApplicationStatus.APPLIED;
        statement.setString(3, status.name());
    }

    private Application mapRow(ResultSet resultSet) throws SQLException {
        return new Application(
                resultSet.getLong("id"),
                resultSet.getLong("applicant_id"),
                resultSet.getLong("job_id"),
                ApplicationStatus.valueOf(resultSet.getString("status")),
                toLocalDateTime(resultSet.getTimestamp("applied_at")),
                toLocalDateTime(resultSet.getTimestamp("updated_at"))
        );
    }

    private LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp != null ? timestamp.toLocalDateTime() : null;
    }
}
