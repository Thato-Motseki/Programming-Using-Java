/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ubuntusure.dao;

import ubuntusure.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class EmailNotificationDAO {

    public int createNotification(
            int customerID,
            Integer policyID,
            Integer claimID,
            String notificationType,
            String recipientEmail) throws SQLException {

        String sql = "INSERT INTO EMAIL_NOTIFICATION "
                + "(customer_ID, policy_ID, claim_ID, notification_type, "
                + "recipient_email, delivery_status) "
                + "VALUES (?, ?, ?, ?, ?, 'PENDING')";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     sql,
                     PreparedStatement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, customerID);

            if (policyID == null) {
                stmt.setNull(2, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(2, policyID);
            }

            if (claimID == null) {
                stmt.setNull(3, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(3, claimID);
            }

            stmt.setString(4, notificationType);
            stmt.setString(5, recipientEmail);

            stmt.executeUpdate();

            try (java.sql.ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        throw new SQLException("Failed to create email notification.");
    }

    public void updateNotificationStatus(
            int notificationID,
            String status,
            String errorMessage) throws SQLException {

        String sql = "UPDATE EMAIL_NOTIFICATION "
                + "SET delivery_status = ?, "
                + "sent_at = CASE WHEN ? = 'SENT' THEN CURRENT_TIMESTAMP "
                + "ELSE sent_at END, "
                + "error_message = ? "
                + "WHERE notification_ID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status);
            stmt.setString(2, status);
            stmt.setString(3, errorMessage);
            stmt.setInt(4, notificationID);

            stmt.executeUpdate();
        }
    }
}
