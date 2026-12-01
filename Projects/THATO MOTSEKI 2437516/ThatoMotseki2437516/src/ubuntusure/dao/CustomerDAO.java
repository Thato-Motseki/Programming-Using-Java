/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ubuntusure.dao;

/**
 *
 * @author thato
 */
import ubuntusure.config.DatabaseConnection;
import ubuntusure.model.Customer;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    private static final String CUSTOMER_COLUMNS
            = "customer_ID, registered_by_user_ID, firstname, surname, "
            + "national_ID, DOB, gender, phone_number, email, address, is_active ";

    public boolean registerCustomer(Customer customer)
            throws SQLException {

        String sql = "INSERT INTO CUSTOMER "
                + "(registered_by_user_ID, firstname, surname, "
                + "national_ID, DOB, gender, phone_number, email, address) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection connection
                = DatabaseConnection.getConnection(); PreparedStatement statement
                = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, customer.getRegisteredByUserID());
            statement.setString(2, customer.getFirstname());
            statement.setString(3, customer.getSurname());
            statement.setString(4, customer.getNationalID());
            statement.setDate(5, Date.valueOf(customer.getDateOfBirth()));
            statement.setString(6, customer.getGender());
            statement.setString(7, customer.getPhoneNumber());
            statement.setString(8, customer.getEmail());
            statement.setString(9, customer.getAddress());

            int rowsInserted = statement.executeUpdate();

            if (rowsInserted == 1) {
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        customer.setCustomerID(keys.getInt(1));
                    }
                }
                return true;
            }

            return false;
        }
    }

    public boolean nationalIDExists(String nationalID) throws Exception {

        String sql = "SELECT COUNT(*) FROM CUSTOMER WHERE national_ID = ?";

        try (java.sql.Connection connection
                = ubuntusure.config.DatabaseConnection.getConnection(); java.sql.PreparedStatement statement
                = connection.prepareStatement(sql)) {

            statement.setString(1, nationalID.trim());

            try (java.sql.ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    /**
     * All customers, active and deactivated, newest first.
     */
    public List<Customer> getAllCustomers() throws SQLException {
        return findCustomers("SELECT " + CUSTOMER_COLUMNS
                + "FROM CUSTOMER ORDER BY customer_ID DESC");
    }

    /**
     * Only active customers (use when creating new policies).
     */
    public List<Customer> getActiveCustomers() throws SQLException {
        return findCustomers("SELECT " + CUSTOMER_COLUMNS
                + "FROM CUSTOMER WHERE is_active = TRUE "
                + "ORDER BY customer_ID DESC");
    }

    public Customer getCustomerByID(int customerID) throws SQLException {

        String sql = "SELECT " + CUSTOMER_COLUMNS
                + "FROM CUSTOMER WHERE customer_ID = ?";

        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerID);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapCustomer(resultSet) : null;
            }
        }
    }

    public List<Object[]> getRecentCustomers() throws SQLException {

        List<Object[]> customers = new ArrayList<>();

        String sql = """
        SELECT
            CONCAT(firstname, ' ', surname) AS customer_name,
            phone_number,
            email,
            is_active
        FROM CUSTOMER
        ORDER BY customer_ID DESC
        LIMIT 5
        """;

        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql); ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                Object[] row = {
                    resultSet.getString("customer_name"),
                    resultSet.getString("phone_number"),
                    resultSet.getString("email"),
                    resultSet.getBoolean("is_active") ? "Active" : "Inactive"
                };

                customers.add(row);
            }
        }

        return customers;
    }

    // ------------------------------------------------------------------
    // Deactivating and deleting customers
    // ------------------------------------------------------------------

    /**
     * Counts what a customer owns: {policies, active policies, claims}.
     */
    public int[] getCustomerRecordCounts(int customerID) throws SQLException {

        String sql = """
        SELECT
            (SELECT COUNT(*) FROM INSURANCE_POLICY
              WHERE customer_ID = ?) AS policies,
            (SELECT COUNT(*) FROM INSURANCE_POLICY
              WHERE customer_ID = ? AND status = 'ACTIVE') AS active_policies,
            (SELECT COUNT(*) FROM CLAIM cl
              INNER JOIN INSURANCE_POLICY p ON cl.policy_id = p.policy_ID
              WHERE p.customer_ID = ?) AS claims
        """;

        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerID);
            statement.setInt(2, customerID);
            statement.setInt(3, customerID);

            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                return new int[]{
                    rs.getInt("policies"),
                    rs.getInt("active_policies"),
                    rs.getInt("claims")
                };
            }
        }
    }

    /**
     * Marks the customer inactive and cancels all of their policies.
     * Nothing is deleted, so history, claims and payments are kept.
     *
     * @return number of policies that were cancelled
     */
    public int deactivateCustomer(int customerID, int changedByUserID)
            throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE CUSTOMER SET is_active = FALSE WHERE customer_ID = ?")) {

                    statement.setInt(1, customerID);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Customer could not be found.");
                    }
                }

                int cancelled = PolicyDAO.cancelPolicies(
                        connection, "customer_ID", customerID,
                        changedByUserID, "Customer account deactivated");

                connection.commit();
                return cancelled;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    /**
     * Makes a deactivated customer active again. Their cancelled policies
     * stay cancelled; new policies can be created for them.
     */
    public boolean reactivateCustomer(int customerID) throws SQLException {

        String sql = "UPDATE CUSTOMER SET is_active = TRUE WHERE customer_ID = ?";

        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, customerID);
            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Permanently deletes a customer and all of their policies, claims,
     * assessments, payments, status history and email notifications,
     * in one transaction.
     *
     * @return number of policies deleted with the customer
     */
    public int deleteCustomer(int customerID) throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int deletedPolicies = PolicyDAO.deletePolicies(
                        connection, "customer_ID", customerID);

                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM EMAIL_NOTIFICATION WHERE customer_ID = ?")) {
                    statement.setInt(1, customerID);
                    statement.executeUpdate();
                }

                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM CUSTOMER WHERE customer_ID = ?")) {

                    statement.setInt(1, customerID);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Customer could not be found.");
                    }
                }

                connection.commit();
                return deletedPolicies;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    // ------------------------------------------------------------------

    private List<Customer> findCustomers(String sql) throws SQLException {

        List<Customer> customers = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection(); PreparedStatement statement = connection.prepareStatement(sql); ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                customers.add(mapCustomer(resultSet));
            }
        }

        return customers;
    }

    private Customer mapCustomer(ResultSet resultSet) throws SQLException {

        Customer customer = new Customer();

        customer.setCustomerID(resultSet.getInt("customer_ID"));
        customer.setRegisteredByUserID(resultSet.getInt("registered_by_user_ID"));
        customer.setFirstname(resultSet.getString("firstname"));
        customer.setSurname(resultSet.getString("surname"));
        customer.setNationalID(resultSet.getString("national_ID"));

        java.sql.Date dob = resultSet.getDate("DOB");
        if (dob != null) {
            customer.setDateOfBirth(dob.toLocalDate());
        }

        customer.setGender(resultSet.getString("gender"));
        customer.setPhoneNumber(resultSet.getString("phone_number"));
        customer.setEmail(resultSet.getString("email"));
        customer.setAddress(resultSet.getString("address"));
        customer.setActive(resultSet.getBoolean("is_active"));

        return customer;
    }

}
