package ubuntusure.dao;

import ubuntusure.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.sql.Statement;

import ubuntusure.model.Policy;

import ubuntusure.dao.PolicyDAO;
import java.sql.SQLException;
import java.util.List;
import javax.swing.table.DefaultTableModel;
import javax.swing.JOptionPane;

public class PolicyDAO {

    public List<Object[]> getAllPolicies() throws SQLException {

        List<Object[]> policies = new ArrayList<>();

        String sql = """
            SELECT
                p.policy_ID,
                p.policy_number,
                CONCAT(c.firstname, ' ', c.surname) AS customer_name,
                p.policy_type,
                p.coverage_amount,
                p.annual_premium,
                p.start_date,
                p.end_date,
                p.status
            FROM INSURANCE_POLICY p
            INNER JOIN CUSTOMER c
                ON p.customer_ID = c.customer_ID
            ORDER BY p.created_at DESC
            """;

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql); ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {

                Object[] row = {
                    rs.getInt("policy_ID"),
                    rs.getString("policy_number"),
                    rs.getString("customer_name"),
                    rs.getString("policy_type"),
                    rs.getBigDecimal("coverage_amount"),
                    rs.getBigDecimal("annual_premium"),
                    rs.getDate("start_date"),
                    rs.getDate("end_date"),
                    rs.getString("status")
                };

                policies.add(row);
            }
        }

        return policies;
    }

    public boolean createPolicy(Policy policy) throws SQLException {

        String policyNumber = "UBS-"
                + java.util.UUID.randomUUID()
                        .toString().substring(0, 12).toUpperCase();

        String sql = """
        INSERT INTO INSURANCE_POLICY
        (customer_ID, created_by_user_ID, policy_number,
         policy_type, start_date, end_date,
         coverage_amount, annual_premium, status)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE')
        """;

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {

                int policyID;

                // Insert main policy record
                try (PreparedStatement stmt = conn.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {

                    stmt.setInt(1, policy.getCustomerID());
                    stmt.setInt(2, policy.getCreatedByUserID());
                    stmt.setString(3, policyNumber);
                    stmt.setString(4, policy.getPolicyType());
                    stmt.setDate(5,
                            java.sql.Date.valueOf(policy.getStartDate()));
                    stmt.setDate(6,
                            java.sql.Date.valueOf(policy.getEndDate()));
                    stmt.setBigDecimal(7, policy.getCoverageAmount());
                    stmt.setBigDecimal(8, policy.getAnnualPremium());

                    int rows = stmt.executeUpdate();

                    if (rows != 1) {
                        throw new SQLException(
                                "Unable to create the main policy record.");
                    }

                    try (ResultSet keys = stmt.getGeneratedKeys()) {

                        if (!keys.next()) {
                            throw new SQLException(
                                    "Unable to retrieve the generated policy ID.");
                        }

                        policyID = keys.getInt(1);
                    }
                }

                // Insert insurance-specific details
                switch (policy.getPolicyType()) {

                    case "MOTOR":
                        insertMotorPolicy(conn, policyID, policy);
                        break;

                    case "PROPERTY":
                        insertPropertyPolicy(conn, policyID, policy);
                        break;

                    case "LIFE":
                        insertLifePolicy(conn, policyID, policy);
                        break;

                    case "HEALTH":
                        insertHealthPolicy(conn, policyID, policy);
                        break;

                    default:
                        throw new SQLException("Invalid policy type.");
                }

                conn.commit();

                policy.setPolicyID(policyID);
                policy.setPolicyNumber(policyNumber);

                return true;

            } catch (SQLException | RuntimeException e) {

                conn.rollback();
                throw e;
            }
        }
    }

// MOTOR POLICY
    private void insertMotorPolicy(
            Connection conn, int policyID, Policy policy)
            throws SQLException {

        String sql = """
        INSERT INTO MOTOR_POLICY
        (policy_ID, vehicle_registration, make, model,
         vehicle_year, vehicle_value, vehicle_type, cover_type)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, policyID);
            stmt.setString(2, policy.getVehicleRegistration());
            stmt.setString(3, policy.getMake());
            stmt.setString(4, policy.getModel());
            stmt.setInt(5, policy.getVehicleYear());
            stmt.setBigDecimal(6, policy.getVehicleValue());
            stmt.setString(7, policy.getVehicleType());
            stmt.setString(8, policy.getCoverType());

            stmt.executeUpdate();
        }
    }

// PROPERTY POLICY
    private void insertPropertyPolicy(
            Connection conn, int policyID, Policy policy)
            throws SQLException {

        String sql = """
        INSERT INTO PROPERTY_POLICY
        (policy_ID, property_address, property_type,
         property_value, contents_value, contents_covered)
        VALUES (?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, policyID);
            stmt.setString(2, policy.getPropertyAddress());
            stmt.setString(3, policy.getPropertyType());
            stmt.setBigDecimal(4, policy.getPropertyValue());
            stmt.setBigDecimal(5, policy.getContentsValue());
            stmt.setBoolean(6, policy.isContentsCovered());

            stmt.executeUpdate();
        }
    }

// LIFE POLICY
    private void insertLifePolicy(
            Connection conn, int policyID, Policy policy)
            throws SQLException {

        String sql = """
        INSERT INTO LIFE_POLICY
        (policy_ID, occupation, beneficiary_name, beneficiary_contact)
        VALUES (?, ?, ?, ?)
        """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, policyID);
            stmt.setString(2, policy.getOccupation());
            stmt.setString(3, policy.getBeneficiaryName());
            stmt.setString(4, policy.getBeneficiaryContact());

            stmt.executeUpdate();
        }
    }

// HEALTH POLICY
    private void insertHealthPolicy(
            Connection conn, int policyID, Policy policy)
            throws SQLException {

        String sql = """
        INSERT INTO HEALTH_POLICY
        (policy_ID, health_plan, number_of_dependants)
        VALUES (?, ?, ?)
        """;

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, policyID);
            stmt.setString(2, policy.getHealthPlan());
            stmt.setInt(3, policy.getNumberOfDependants());

            stmt.executeUpdate();
        }
    }

    public List<Policy> getActivePolicies() throws SQLException {

        List<Policy> policies = new ArrayList<>();

        String sql = """
        SELECT
            policy_ID,
            customer_ID,
            policy_number,
            policy_type,
            start_date,
            end_date,
            coverage_amount,
            annual_premium,
            status
        FROM INSURANCE_POLICY
        WHERE status = 'ACTIVE'
        ORDER BY policy_number
        """;

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql); ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {

                Policy policy = new Policy();

                policy.setPolicyID(rs.getInt("policy_ID"));
                policy.setCustomerID(rs.getInt("customer_ID"));
                policy.setPolicyNumber(rs.getString("policy_number"));
                policy.setPolicyType(rs.getString("policy_type"));

                policy.setStartDate(
                        rs.getDate("start_date").toLocalDate()
                );

                policy.setEndDate(
                        rs.getDate("end_date").toLocalDate()
                );

                policy.setCoverageAmount(
                        rs.getBigDecimal("coverage_amount")
                );

                policy.setAnnualPremium(
                        rs.getBigDecimal("annual_premium")
                );

                policy.setStatus(rs.getString("status"));

                policies.add(policy);
            }
        }

        return policies;
    }
    
    public List<Policy> getActivePoliciesByCustomerID(int customerID)
        throws SQLException {

    List<Policy> policies = new ArrayList<>();

    String sql = """
        SELECT
            policy_ID,
            customer_ID,
            policy_number,
            policy_type,
            start_date,
            end_date,
            coverage_amount,
            annual_premium,
            status
        FROM INSURANCE_POLICY
        WHERE customer_ID = ?
          AND status = 'ACTIVE'
        ORDER BY policy_number
        """;

    try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)) {

        stmt.setInt(1, customerID);

        try (ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {

                Policy policy = new Policy();

                policy.setPolicyID(rs.getInt("policy_ID"));
                policy.setCustomerID(rs.getInt("customer_ID"));
                policy.setPolicyNumber(rs.getString("policy_number"));
                policy.setPolicyType(rs.getString("policy_type"));
                policy.setStartDate(rs.getDate("start_date").toLocalDate());
                policy.setEndDate(rs.getDate("end_date").toLocalDate());
                policy.setCoverageAmount(rs.getBigDecimal("coverage_amount"));
                policy.setAnnualPremium(rs.getBigDecimal("annual_premium"));
                policy.setStatus(rs.getString("status"));

                policies.add(policy);
            }
        }
    }

    return policies;
}

    public java.time.LocalDate getCustomerDateOfBirth(int customerID)
            throws SQLException {

        String sql = """
        SELECT DOB
        FROM CUSTOMER
        WHERE customer_ID = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, customerID);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {
                    return rs.getDate("DOB").toLocalDate();
                }

                throw new SQLException("Customer could not be found.");
            }
        }
    }

    // ------------------------------------------------------------------
    // Cancelling (deactivating) and deleting policies
    // ------------------------------------------------------------------

    /** Cancels one policy and records it in POLICY_STATUS_HISTORY. */
    public boolean cancelPolicy(int policyID, int changedByUserID, String reason)
            throws SQLException {

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                int changed = cancelPolicies(
                        conn, "policy_ID", policyID, changedByUserID, reason);
                conn.commit();
                return changed > 0;

            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Permanently deletes one policy with its claims, assessments, payments,
     * status history and email notifications.
     */
    public boolean deletePolicy(int policyID) throws SQLException {

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                int deleted = deletePolicies(conn, "policy_ID", policyID);
                conn.commit();
                return deleted > 0;

            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /** Number of claims on a policy (shown before deleting). */
    public int countClaimsForPolicy(int policyID) throws SQLException {

        String sql = "SELECT COUNT(*) FROM CLAIM WHERE policy_id = ?";

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, policyID);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Sets every non-cancelled policy where column = id to CANCELLED and
     * writes a POLICY_STATUS_HISTORY row for each. Uses the caller's
     * connection so it can be part of a larger transaction.
     *
     * @param column "policy_ID" or "customer_ID"
     * @return number of policies cancelled
     */
    static int cancelPolicies(Connection conn, String column, int id,
            int changedByUserID, String reason) throws SQLException {

        checkColumn(column);

        if (changedByUserID > 0) {
            String history = "INSERT INTO POLICY_STATUS_HISTORY "
                    + "(policy_ID, changed_by_user_ID, previous_status, "
                    + "new_status, reason) "
                    + "SELECT policy_ID, ?, status, 'CANCELLED', ? "
                    + "FROM INSURANCE_POLICY "
                    + "WHERE " + column + " = ? AND status <> 'CANCELLED'";

            try (PreparedStatement stmt = conn.prepareStatement(history)) {
                stmt.setInt(1, changedByUserID);
                stmt.setString(2, reason);
                stmt.setInt(3, id);
                stmt.executeUpdate();
            }
        }

        String update = "UPDATE INSURANCE_POLICY SET status = 'CANCELLED' "
                + "WHERE " + column + " = ? AND status <> 'CANCELLED'";

        try (PreparedStatement stmt = conn.prepareStatement(update)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate();
        }
    }

    /**
     * Deletes every policy where column = id and everything that refers to
     * it, child tables first so no foreign key blocks the delete. Uses the
     * caller's connection (caller commits / rolls back).
     *
     * @param column "policy_ID" or "customer_ID"
     * @return number of policies deleted
     */
    static int deletePolicies(Connection conn, String column, int id)
            throws SQLException {

        checkColumn(column);

        String policies = "SELECT policy_ID FROM INSURANCE_POLICY WHERE "
                + column + " = ?";

        String claims = "SELECT claim_ID FROM CLAIM WHERE policy_id IN ("
                + policies + ")";

        String[] statements = {
            "DELETE FROM EMAIL_NOTIFICATION WHERE claim_ID IN (" + claims + ")",
            "DELETE FROM EMAIL_NOTIFICATION WHERE policy_ID IN (" + policies + ")",
            "DELETE FROM CLAIM_STATUS_HISTORY WHERE claim_ID IN (" + claims + ")",
            "DELETE FROM CLAIM_PAYMENT WHERE claim_ID IN (" + claims + ")",
            "DELETE FROM CLAIM_ASSESSMENT WHERE claim_ID IN (" + claims + ")",
            "DELETE FROM CLAIM WHERE policy_id IN (" + policies + ")",
            "DELETE FROM POLICY_STATUS_HISTORY WHERE policy_ID IN (" + policies + ")",
            // MOTOR/PROPERTY/LIFE/HEALTH_POLICY rows go via ON DELETE CASCADE.
            "DELETE FROM INSURANCE_POLICY WHERE " + column + " = ?"
        };

        int deletedPolicies = 0;

        for (String sql : statements) {
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, id);
                deletedPolicies = stmt.executeUpdate(); // last one = policies
            }
        }

        return deletedPolicies;
    }

    private static void checkColumn(String column) {
        if (!"policy_ID".equals(column) && !"customer_ID".equals(column)) {
            throw new IllegalArgumentException("Unsupported column: " + column);
        }
    }

}
