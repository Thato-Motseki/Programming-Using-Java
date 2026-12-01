/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ubuntusure.dao;

import ubuntusure.config.DatabaseConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

public class ClaimPaymentDAO {

    public boolean processPayment(int claimID, int processedByUserID)
            throws SQLException {

        String checkSQL = """
        SELECT c.status, ca.approved_amount
            FROM CLAIM c
            JOIN CLAIM_ASSESSMENT ca
                ON c.claim_ID = ca.claim_ID
            WHERE c.claim_ID = ?
            AND ca.decision = 'APPROVED'
            AND NOT EXISTS (
                SELECT 1
                FROM CLAIM_PAYMENT cp
                WHERE cp.claim_ID = c.claim_ID
            )
            FOR UPDATE
            """;

        String insertSQL = """
        INSERT INTO CLAIM_PAYMENT
        (claim_ID, processed_by_user_ID, payment_reference,
         payment_status, payment_amount)
        VALUES (?, ?, ?, 'COMPLETED', ?)
        """;

        String updateSQL = """
        UPDATE CLAIM
        SET status = 'PAID'
        WHERE claim_ID = ?
        AND status = 'APPROVED'
        """;

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {
                BigDecimal approvedAmount;

                try (PreparedStatement checkStmt
                        = conn.prepareStatement(checkSQL)) {

                    checkStmt.setInt(1, claimID);

                    try (ResultSet rs = checkStmt.executeQuery()) {

                        if (!rs.next()) {
                            throw new SQLException(
                                    "This claim is either not approved or has already been paid.");
                        }

                        if (!"APPROVED".equals(rs.getString("status"))) {
                            throw new SQLException(
                                    "Only approved claims can be paid.");
                        }

                        approvedAmount = rs.getBigDecimal("approved_amount");

                        if (approvedAmount == null
                                || approvedAmount.compareTo(BigDecimal.ZERO) <= 0) {
                            throw new SQLException(
                                    "Invalid approved claim amount.");
                        }
                    }
                }

                String paymentReference = "UBS-PAY-"
                        + UUID.randomUUID().toString()
                                .substring(0, 12).toUpperCase();

                try (PreparedStatement insertStmt
                        = conn.prepareStatement(insertSQL)) {

                    insertStmt.setInt(1, claimID);
                    insertStmt.setInt(2, processedByUserID);
                    insertStmt.setString(3, paymentReference);
                    insertStmt.setBigDecimal(4, approvedAmount);

                    insertStmt.executeUpdate();
                }

                try (PreparedStatement updateStmt
                        = conn.prepareStatement(updateSQL)) {

                    updateStmt.setInt(1, claimID);

                    if (updateStmt.executeUpdate() != 1) {
                        throw new SQLException(
                                "Could not update claim payment status.");
                    }
                }

                conn.commit();
                return true;

            } catch (Exception e) {

                conn.rollback();

                if (e instanceof SQLException) {
                    throw (SQLException) e;
                }

                throw new SQLException("Payment processing failed.", e);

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

    public Object[] getPaymentNotificationDetails(int claimID)
            throws SQLException {

        String sql = """
        SELECT
            c.customer_ID,
            c.firstname,
            c.surname,
            c.email,
            cl.claim_number,
            cp.payment_reference,
            cp.payment_date,
            cp.payment_amount
        FROM CLAIM_PAYMENT cp
        INNER JOIN CLAIM cl
            ON cp.claim_ID = cl.claim_ID
        INNER JOIN INSURANCE_POLICY p
            ON cl.policy_id = p.policy_ID
        INNER JOIN CUSTOMER c
            ON p.customer_ID = c.customer_ID
        WHERE cp.claim_ID = ?
        AND cp.payment_status = 'COMPLETED'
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
                        rs.getString("payment_reference"),
                        rs.getTimestamp("payment_date"),
                        rs.getBigDecimal("payment_amount")
                    };
                }
            }
        }

        return null;
    }

}
