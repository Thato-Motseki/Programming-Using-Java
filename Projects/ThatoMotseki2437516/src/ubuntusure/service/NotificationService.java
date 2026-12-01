package ubuntusure.service;

import ubuntusure.dao.CustomerDAO;
import ubuntusure.dao.EmailNotificationDAO;
import ubuntusure.model.Customer;
import ubuntusure.model.Policy;
import java.sql.SQLException;

public class NotificationService {

    public static final String CUSTOMER_REGISTRATION = "CUSTOMER_REGISTRATION";
    public static final String POLICY_CREATED = "POLICY_ASSIGNMENT";

    private final EmailNotificationDAO notificationDAO;

    private String lastError;

    public NotificationService() {
        notificationDAO = new EmailNotificationDAO();
    }

    /**
     * Why the last notification failed, or null if it succeeded.
     */
    public String getLastError() {
        return lastError;
    }

    public boolean sendNotification(int customerID, Integer policyID, Integer claimID,
            String notificationType, String recipientEmail,
            String subject, String messageBody) {

        lastError = null;
        Integer notificationID = null;

        // Step 1: Record notification as PENDING
        try {
            notificationID = notificationDAO.createNotification(
                    customerID, policyID, claimID, notificationType, recipientEmail);
        } catch (SQLException e) {
            System.out.println("Could not record notification: " + e.getMessage());
        }

        // Step 2: Attempt email delivery
        boolean sent;
        try {
            EmailService.send(recipientEmail, subject, messageBody);
            sent = true;
        } catch (Exception | LinkageError e) {
            sent = false;
            lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            System.out.println("Email sending failed (" + notificationType
                    + " to " + recipientEmail + "): " + lastError);
        }

        // Step 3: Update delivery status
        if (notificationID != null) {
            try {
                notificationDAO.updateNotificationStatus(notificationID,
                        sent ? "SENT" : "FAILED",
                        sent ? null : truncate(lastError));
            } catch (SQLException e) {
                System.out.println("Could not update notification status: " + e.getMessage());
            }
        }

        return sent;
    }

    public boolean notifyCustomerRegistered(Customer customer) {
        return sendNotification(
                customer.getCustomerID(), null, null,
                CUSTOMER_REGISTRATION,
                customer.getEmail(),
                "Welcome to UbuntuSure Insurance",
                "Dear " + customer.getFirstname() + " " + customer.getSurname() + ",\n\n"
                + "Welcome to UbuntuSure Insurance!\n\n"
                + "Your customer registration has been completed successfully.\n"
                + "We are pleased to welcome you to the UbuntuSure family.\n\n"
                + "You can now explore our insurance products and services "
                + "through our insurance officers.\n\n"
                + "Thank you for choosing UbuntuSure Insurance.\n\n"
                + "Kind regards,\n"
                + "UbuntuSure Insurance Team");
    }

    /**
     * Emails the policy holder. The policy must already have its ID and number.
     */
    public boolean notifyPolicyCreated(Policy policy) {

        lastError = null;
        Customer customer;

        try {
            customer = new CustomerDAO().getCustomerByID(policy.getCustomerID());
        } catch (SQLException e) {
            lastError = "Could not load customer details: " + e.getMessage();
            return false;
        }

        if (customer == null) {
            lastError = "Customer could not be found.";
            return false;
        }

        return sendNotification(
                customer.getCustomerID(), policy.getPolicyID(), null,
                POLICY_CREATED,
                customer.getEmail(),
                "UbuntuSure - Policy Successfully Created",
                "Dear " + customer.getFirstname() + " " + customer.getSurname() + ",\n\n"
                + "Your insurance policy has been successfully created.\n\n"
                + "POLICY DETAILS\n"
                + "------------------------------\n"
                + "Policy Number: " + policy.getPolicyNumber() + "\n"
                + "Policy Type: " + policy.getPolicyType() + "\n"
                + "Coverage Amount: M" + policy.getCoverageAmount() + "\n"
                + "Annual Premium: M" + policy.getAnnualPremium() + "\n"
                + "Start Date: " + policy.getStartDate() + "\n"
                + "End Date: " + policy.getEndDate() + "\n\n"
                + "Thank you for choosing UbuntuSure Insurance.\n\n"
                + "Kind regards,\n"
                + "UbuntuSure Insurance Team");
    }

    /**
     * Text for the success dialog: sent, or why it failed.
     */
    public String describeResult(boolean sent, String recipient) {
        if (sent) {
            return "Confirmation email sent to " + recipient + ".";
        }
        return "The record was saved, but the email could not be sent"
                + (lastError == null ? "." : ":\n" + lastError);
    }

    private static String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() > 1000 ? text.substring(0, 1000) : text;
    }
}
