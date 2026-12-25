package com.jobtrack.dao;

import com.jobtrack.db.DatabaseConnection;
import com.jobtrack.model.Job;
import com.jobtrack.model.JobStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class JobDao {

    private static final String INSERT_SQL = """
            INSERT INTO jobs (company_name, job_title, job_description, location, salary, job_status)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String SELECT_BY_ID_SQL = """
            SELECT id, company_name, job_title, job_description, location, salary, job_status, created_at, updated_at
            FROM jobs
            WHERE id = ?
            """;

    private static final String SELECT_ALL_SQL = """
            SELECT id, company_name, job_title, job_description, location, salary, job_status, created_at, updated_at
            FROM jobs
            ORDER BY id DESC
            """;

    private static final String UPDATE_SQL = """
            UPDATE jobs
            SET company_name = ?, job_title = ?, job_description = ?, location = ?, salary = ?, job_status = ?
            WHERE id = ?
            """;

    private static final String DELETE_SQL = "DELETE FROM jobs WHERE id = ?";

    public Job createJob(Job job) {
        Objects.requireNonNull(job, "Job must not be null.");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            bindJobParameters(statement, job);
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    job.setId(generatedKeys.getLong(1));
                }
            }
            return job;
        } catch (SQLException e) {
            throw new DaoException("Failed to create job.", e);
        }
    }

    public Optional<Job> getJobById(Long id) {
        Objects.requireNonNull(id, "Job ID must not be null.");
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
            throw new DaoException("Failed to fetch job by id: " + id, e);
        }
    }

    public List<Job> getAllJobs() {
        List<Job> jobs = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                jobs.add(mapRow(resultSet));
            }
            return jobs;
        } catch (SQLException e) {
            throw new DaoException("Failed to fetch all jobs.", e);
        }
    }

    public boolean updateJob(Job job) {
        Objects.requireNonNull(job, "Job must not be null.");
        Objects.requireNonNull(job.getId(), "Job ID must not be null.");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {
            bindJobParameters(statement, job);
            statement.setLong(7, job.getId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Failed to update job with id: " + job.getId(), e);
        }
    }

    public boolean deleteJob(Long id) {
        Objects.requireNonNull(id, "Job ID must not be null.");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_SQL)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Failed to delete job with id: " + id, e);
        }
    }

    private void bindJobParameters(PreparedStatement statement, Job job) throws SQLException {
        statement.setString(1, job.getCompanyName());
        statement.setString(2, job.getJobTitle());
        statement.setString(3, job.getJobDescription());
        statement.setString(4, job.getLocation());

        BigDecimal salary = job.getSalary();
        if (salary == null) {
            statement.setNull(5, Types.DECIMAL);
        } else {
            statement.setBigDecimal(5, salary);
        }

        JobStatus status = job.getJobStatus() != null ? job.getJobStatus() : JobStatus.OPEN;
        statement.setString(6, status.name());
    }

    private Job mapRow(ResultSet resultSet) throws SQLException {
        return new Job(
                resultSet.getLong("id"),
                resultSet.getString("company_name"),
                resultSet.getString("job_title"),
                resultSet.getString("job_description"),
                resultSet.getString("location"),
                resultSet.getBigDecimal("salary"),
                JobStatus.valueOf(resultSet.getString("job_status")),
                toLocalDateTime(resultSet.getTimestamp("created_at")),
                toLocalDateTime(resultSet.getTimestamp("updated_at"))
        );
    }

    private LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp != null ? timestamp.toLocalDateTime() : null;
    }
}
