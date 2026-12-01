/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ubuntusure.dao;

import ubuntusure.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.math.BigDecimal;
import java.util.UUID;
import java.sql.Types;

public class ClaimDAO {

    public List<Object[]> getAllClaims() throws SQLException {

        List<Object[]> claims = new ArrayList<>();

        String sql = """
            SELECT
                cl.claim_ID,
                cl.claim_number,
                CONCAT(c.firstname, ' ', c.surname) AS customer_name,
                p.policy_number,
                cl.date_submitted,
                cl.claim_amount,
                cl.status
            FROM CLAIM cl
            INNER JOIN INSURANCE_POLICY p
                ON cl.policy_id = p.policy_ID
            INNER JOIN CUSTOMER c
                ON p.customer_ID = c.customer_ID
            ORDER BY cl.date_submitted DESC
            """;

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql); ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {

                Object[] row = {
                    rs.getInt("claim_ID"),
                    rs.getString("claim_number"),
                    rs.getString("customer_name"),
                    rs.getString("policy_number"),
                    rs.getTimestamp("date_submitted"),
                    rs.getBigDecimal("claim_amount"),
                    rs.getString("status")
                };

                claims.add(row);
            }
        }

        return claims;

    }

    public List<Object[]> getClaimsByStatus(String status) throws SQLException {

        List<Object[]> claims = new ArrayList<>();

        String sql = """
        SELECT
            cl.claim_ID,
            cl.claim_number,
            CONCAT(c.firstname, ' ', c.surname) AS customer_name,
            p.policy_number,
            cl.date_submitted,
            cl.claim_amount,
            cl.status
        FROM CLAIM cl
        INNER JOIN INSURANCE_POLICY p
            ON cl.policy_id = p.policy_ID
        INNER JOIN CUSTOMER c
            ON p.customer_ID = c.customer_ID
        WHERE cl.status = ?
        ORDER BY cl.date_submitted DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Object[] row = {
                        rs.getInt("claim_ID"),
                        rs.getString("claim_number"),
                        rs.getString("customer_name"),
                        rs.getString("policy_number"),
                        rs.getTimestamp("date_submitted"),
                        rs.getBigDecimal("claim_amount"),
                        rs.getString("status")
                    };

                    claims.add(row);
                }
            }
        }

        return claims;
    }

    public boolean submitClaim(
            int policyID,
            int submittedByUserID,
            BigDecimal claimAmount,
            String description) throws SQLException {

        return submitClaim(
                policyID,
                submittedByUserID,
                claimAmount,
                description,
                null,
                null
        );
    }

    public boolean submitClaim(
            int policyID,
            int submittedByUserID,
            BigDecimal claimAmount,
            String description,
            String beneficiaryName,
            String beneficiaryContact) throws SQLException {

        if (claimAmount == null
                || claimAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Claim amount must be greater than zero.");
        }

        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Incident description is required.");
        }

        String claimNumber = "UBS-CLM-"
                + UUID.randomUUID().toString()
                        .substring(0, 12).toUpperCase();

        String checkSQL = """
        SELECT
            p.policy_type,
            p.status,
            p.start_date,
            p.end_date,
            lp.beneficiary_name,
            lp.beneficiary_contact
        FROM INSURANCE_POLICY p
        LEFT JOIN LIFE_POLICY lp
            ON p.policy_ID = lp.policy_ID
        WHERE p.policy_ID = ?
        FOR UPDATE
        """;

        String insertSQL = """
        INSERT INTO CLAIM
        (policy_id, submitted_by_user_id, claim_number,
         claim_amount, description, status,
         beneficiary_name, beneficiary_contact)
        VALUES (?, ?, ?, ?, ?, 'SUBMITTED', ?, ?)
        """;

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                String policyType;
                String policyStatus;
                java.sql.Date startDate;
                java.sql.Date endDate;
                String registeredBeneficiary;
                String registeredContact;

                try (PreparedStatement stmt
                        = conn.prepareStatement(checkSQL)) {

                    stmt.setInt(1, policyID);

                    try (ResultSet rs = stmt.executeQuery()) {

                        if (!rs.next()) {
                            throw new SQLException(
                                    "The selected policy was not found.");
                        }

                        policyType = rs.getString("policy_type");
                        policyStatus = rs.getString("status");
                        startDate = rs.getDate("start_date");
                        endDate = rs.getDate("end_date");

                        registeredBeneficiary
                                = rs.getString("beneficiary_name");

                        registeredContact
                                = rs.getString("beneficiary_contact");
                    }
                }

                if (!"ACTIVE".equals(policyStatus)
                        || startDate == null
                        || endDate == null
                        || startDate.toLocalDate().isAfter(
                                java.time.LocalDate.now())
                        || endDate.toLocalDate().isBefore(
                                java.time.LocalDate.now())) {

                    throw new IllegalArgumentException(
                            "Claims can only be submitted against active policies.");
                }

                boolean isLife
                        = "LIFE".equalsIgnoreCase(policyType);

                if (isLife) {

                    if (beneficiaryName == null
                            || beneficiaryName.trim().isEmpty()
                            || beneficiaryContact == null
                            || beneficiaryContact.trim().isEmpty()) {

                        throw new IllegalArgumentException(
                                "Life Insurance claims require beneficiary details.");
                    }

                    if (registeredBeneficiary == null
                            || registeredContact == null
                            || !registeredBeneficiary.trim()
                                    .equalsIgnoreCase(
                                            beneficiaryName.trim())
                            || !registeredContact.trim()
                                    .equals(beneficiaryContact.trim())) {

                        throw new IllegalArgumentException(
                                "The beneficiary details do not match the registered Life Insurance beneficiary.");
                    }

                } else {
                    beneficiaryName = null;
                    beneficiaryContact = null;
                }

                try (PreparedStatement stmt
                        = conn.prepareStatement(insertSQL)) {

                    stmt.setInt(1, policyID);
                    stmt.setInt(2, submittedByUserID);
                    stmt.setString(3, claimNumber);
                    stmt.setBigDecimal(4, claimAmount);
                    stmt.setString(5, description.trim());

                    if (isLife) {
                        stmt.setString(6, beneficiaryName.trim());
                        stmt.setString(7, beneficiaryContact.trim());
                    } else {
                        stmt.setNull(6, Types.VARCHAR);
                        stmt.setNull(7, Types.VARCHAR);
                    }

                    stmt.executeUpdate();
                }

                conn.commit();
                return true;

            } catch (Exception e) {

                conn.rollback();

                if (e instanceof SQLException) {
                    throw (SQLException) e;
                }

                if (e instanceof IllegalArgumentException) {
                    throw (IllegalArgumentException) e;
                }

                throw new SQLException(
                        "Claim submission failed.", e);

            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean assessClaim(
            int claimID,
            int assessedByUserID,
            String decision,
            BigDecimal approvedAmount,
            
            String assessmentNotes) throws SQLException {

        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new IllegalArgumentException("Select a valid assessment decision.");
        }

        if ("APPROVED".equals(decision)) {
            if (approvedAmount == null
                    || approvedAmount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException(
                        "Approved amount must be greater than zero.");
            }
        }

        if ("REJECTED".equals(decision)
                && (assessmentNotes == null || assessmentNotes.trim().isEmpty())) {
            throw new IllegalArgumentException(
                    "A rejection reason is required.");
        }

        String checkSQL = """
        SELECT c.status, p.coverage_amount, p.policy_type
        FROM CLAIM c
        JOIN INSURANCE_POLICY p ON c.policy_id = p.policy_ID
        WHERE c.claim_ID = ?
        FOR UPDATE
        """;

        String insertSQL = """
        INSERT INTO CLAIM_ASSESSMENT
        (claim_ID, assessed_by_user_id, decision,
         approved_amount, assessment_notes, rejection_reason)
        VALUES (?, ?, ?, ?, ?, ?)
        """;

        String updateSQL = """
        UPDATE CLAIM
        SET status = ?
        WHERE claim_ID = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                BigDecimal coverageLimit;
                String currentStatus;
                String policyType;

                try (PreparedStatement checkStmt = conn.prepareStatement(checkSQL)) {
                    checkStmt.setInt(1, claimID);

                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Claim was not found.");
                        }

                        currentStatus = rs.getString("status");
                        coverageLimit = rs.getBigDecimal("coverage_amount");
                        policyType = rs.getString("policy_type");
                    }
                }

                if (!"SUBMITTED".equals(currentStatus)
                        && !"UNDER_REVIEW".equals(currentStatus)) {
                    throw new SQLException(
                            "This claim has already been assessed.");
                }

                if ("APPROVED".equals(decision)
                        && approvedAmount.compareTo(coverageLimit) > 0) {
                    throw new IllegalArgumentException(
                            "Approved amount cannot exceed the policy coverage limit of "
                            + coverageLimit + ".");
                }

                if ("APPROVED".equals(decision)
                        && "LIFE".equalsIgnoreCase(policyType)
                        && approvedAmount.compareTo(coverageLimit) != 0) {

                    throw new IllegalArgumentException(
                            "Life Insurance claims must be approved for the full policy coverage amount of "
                            + coverageLimit + ".");
                }

                try (PreparedStatement insertStmt
                        = conn.prepareStatement(insertSQL)) {

                    insertStmt.setInt(1, claimID);
                    insertStmt.setInt(2, assessedByUserID);
                    insertStmt.setString(3, decision);

                    if ("APPROVED".equals(decision)) {
                        insertStmt.setBigDecimal(4, approvedAmount);
                        insertStmt.setString(5, assessmentNotes);
                        insertStmt.setNull(6, Types.VARCHAR);
                    } else {
                        insertStmt.setNull(4, Types.DECIMAL);
                        insertStmt.setNull(5, Types.VARCHAR);
                        insertStmt.setString(6, assessmentNotes.trim());
                    }

                    insertStmt.executeUpdate();
                }

                try (PreparedStatement updateStmt
                        = conn.prepareStatement(updateSQL)) {

                    updateStmt.setString(1, decision);
                    updateStmt.setInt(2, claimID);

                    if (updateStmt.executeUpdate() != 1) {
                        throw new SQLException(
                                "Could not update the claim status.");
                    }
                }

                conn.commit();
                return true;

            } catch (Exception e) {
                conn.rollback();

                if (e instanceof SQLException) {
                    throw (SQLException) e;
                }

                if (e instanceof IllegalArgumentException) {
                    throw (IllegalArgumentException) e;
                }

                throw new SQLException("Claim assessment failed.", e);

            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<Object[]> getApprovedClaims() throws SQLException {

        List<Object[]> claims = new ArrayList<>();

        String sql = """
        SELECT
            cl.claim_ID,
            cl.claim_number,
            CONCAT(c.firstname, ' ', c.surname) AS customer_name,
            p.policy_number,
            ca.approved_amount,
            cl.status
        FROM CLAIM cl
        INNER JOIN CLAIM_ASSESSMENT ca
            ON cl.claim_ID = ca.claim_ID
        INNER JOIN INSURANCE_POLICY p
            ON cl.policy_id = p.policy_ID
        INNER JOIN CUSTOMER c
            ON p.customer_ID = c.customer_ID
        WHERE cl.status = 'APPROVED'
        AND ca.decision = 'APPROVED'
        ORDER BY cl.date_submitted DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql); ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {

                Object[] row = {
                    rs.getInt("claim_ID"),
                    rs.getString("claim_number"),
                    rs.getString("customer_name"),
                    rs.getString("policy_number"),
                    rs.getBigDecimal("approved_amount"),
                    rs.getString("status")
                };

                claims.add(row);
            }
        }

        return claims;
    }

    public Object[] getClaimCustomerDetails(int claimID) throws SQLException {

        String sql = """
        SELECT
            c.customer_ID,
            c.firstname,
            c.surname,
            c.email,
            cl.claim_number,
            p.policy_number
        FROM CLAIM cl
        INNER JOIN INSURANCE_POLICY p
            ON cl.policy_id = p.policy_ID
        INNER JOIN CUSTOMER c
            ON p.customer_ID = c.customer_ID
        WHERE cl.claim_ID = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, claimID);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {
                    return new Object[]{
                        rs.getInt("customer_ID"),
                        rs.getString("firstname"),
                        rs.getString("surname"),
                        rs.getString("email"),
                        rs.getString("claim_number"),
                        rs.getString("policy_number")

                    };
                }
            }
        }

        return null;
    }

    public Object[] getLatestSubmittedClaimDetails(
            int policyID, int submittedByUserID) throws SQLException {

        String sql = """
        SELECT
            c.customer_ID,
            c.firstname,
            c.surname,
            c.email,
            cl.claim_number,
            p.policy_number
        FROM CLAIM cl
        INNER JOIN INSURANCE_POLICY p
            ON cl.policy_id = p.policy_ID
        INNER JOIN CUSTOMER c
            ON p.customer_ID = c.customer_ID
        WHERE cl.policy_id = ?
        AND cl.submitted_by_user_id = ?
        ORDER BY cl.claim_ID DESC
        LIMIT 1
        """;

        try (Connection conn = DatabaseConnection.getConnection(); PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, policyID);
            stmt.setInt(2, submittedByUserID);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {
                    return new Object[]{
                        rs.getInt("customer_ID"),
                        rs.getString("firstname"),
                        rs.getString("surname"),
                        rs.getString("email"),
                        rs.getString("claim_number"),
                        rs.getString("policy_number")

                    };
                }
            }
        }

        return null;
    }
}
