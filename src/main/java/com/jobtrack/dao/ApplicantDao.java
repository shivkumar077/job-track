package com.jobtrack.dao;

import com.jobtrack.db.DatabaseConnection;
import com.jobtrack.model.Applicant;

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

public class ApplicantDao {

    private static final String INSERT_SQL = """
            INSERT INTO applicants (full_name, email, phone, college_name)
            VALUES (?, ?, ?, ?)
            """;

    private static final String SELECT_BY_ID_SQL = """
            SELECT id, full_name, email, phone, college_name, created_at, updated_at
            FROM applicants
            WHERE id = ?
            """;

    private static final String SELECT_ALL_SQL = """
            SELECT id, full_name, email, phone, college_name, created_at, updated_at
            FROM applicants
            ORDER BY id DESC
            """;

    private static final String UPDATE_SQL = """
            UPDATE applicants
            SET full_name = ?, email = ?, phone = ?, college_name = ?
            WHERE id = ?
            """;

    private static final String DELETE_SQL = "DELETE FROM applicants WHERE id = ?";

    public Applicant createApplicant(Applicant applicant) {
        Objects.requireNonNull(applicant, "Applicant must not be null.");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            bindApplicantParameters(statement, applicant);
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    applicant.setId(generatedKeys.getLong(1));
                }
            }
            return applicant;
        } catch (SQLException e) {
            throw new DaoException("Failed to create applicant.", e);
        }
    }

    public Optional<Applicant> getApplicantById(Long id) {
        Objects.requireNonNull(id, "Applicant ID must not be null.");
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
            throw new DaoException("Failed to fetch applicant by id: " + id, e);
        }
    }

    public List<Applicant> getAllApplicants() {
        List<Applicant> applicants = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL_SQL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                applicants.add(mapRow(resultSet));
            }
            return applicants;
        } catch (SQLException e) {
            throw new DaoException("Failed to fetch all applicants.", e);
        }
    }

    public boolean updateApplicant(Applicant applicant) {
        Objects.requireNonNull(applicant, "Applicant must not be null.");
        Objects.requireNonNull(applicant.getId(), "Applicant ID must not be null.");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {
            bindApplicantParameters(statement, applicant);
            statement.setLong(5, applicant.getId());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Failed to update applicant with id: " + applicant.getId(), e);
        }
    }

    public boolean deleteApplicant(Long id) {
        Objects.requireNonNull(id, "Applicant ID must not be null.");
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_SQL)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Failed to delete applicant with id: " + id, e);
        }
    }

    private void bindApplicantParameters(PreparedStatement statement, Applicant applicant) throws SQLException {
        statement.setString(1, applicant.getFullName());
        statement.setString(2, applicant.getEmail());
        statement.setString(3, applicant.getPhone());
        statement.setString(4, applicant.getCollegeName());
    }

    private Applicant mapRow(ResultSet resultSet) throws SQLException {
        return new Applicant(
                resultSet.getLong("id"),
                resultSet.getString("full_name"),
                resultSet.getString("email"),
                resultSet.getString("phone"),
                resultSet.getString("college_name"),
                toLocalDateTime(resultSet.getTimestamp("created_at")),
                toLocalDateTime(resultSet.getTimestamp("updated_at"))
        );
    }

    private LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp != null ? timestamp.toLocalDateTime() : null;
    }
}
