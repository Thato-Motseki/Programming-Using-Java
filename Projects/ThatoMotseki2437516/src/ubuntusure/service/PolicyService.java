/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ubuntusure.service;

import ubuntusure.dao.PolicyDAO;
import ubuntusure.model.Policy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.sql.SQLException;

public class PolicyService {

    private final PolicyDAO policyDAO;

    public PolicyService() {
        this.policyDAO = new PolicyDAO();
    }

    public boolean createPolicy(Policy policy) throws Exception {

        if (policy == null) {
            throw new IllegalArgumentException(
                    "Policy information cannot be empty.");
        }

        if ("LIFE".equalsIgnoreCase(policy.getPolicyType())) {
            calculateLifePremium(policy);
        }

        // Runtime polymorphism
        policy.setAnnualPremium(policy.calculatePremium());

        validatePolicy(policy);

        return policyDAO.createPolicy(policy);
    }

    private void validatePolicy(Policy policy) {

        if (policy == null) {
            throw new IllegalArgumentException(
                    "Policy information cannot be empty.");
        }

        if (policy.getCustomerID() <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid customer.");
        }

        if (policy.getCreatedByUserID() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid user session. Please log in again.");
        }

        if (policy.getPolicyType() == null
                || policy.getPolicyType().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Please select a policy type.");
        }

        if (policy.getStartDate() == null
                || policy.getEndDate() == null) {
            throw new IllegalArgumentException(
                    "Policy start and end dates are required.");
        }

        if (!policy.getEndDate().isAfter(policy.getStartDate())) {
            throw new IllegalArgumentException(
                    "Policy end date must be after its start date.");
        }

        if (policy.getCoverageAmount() == null
                || policy.getCoverageAmount().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Coverage amount must be greater than zero.");
        }

        if (policy.getAnnualPremium() == null
                || policy.getAnnualPremium().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Please calculate a valid premium.");
        }

        switch (policy.getPolicyType()) {

            case "MOTOR":
                validateMotorPolicy(policy);
                break;

            case "PROPERTY":
                validatePropertyPolicy(policy);
                break;

            case "LIFE":
                validateLifePolicy(policy);
                break;

            case "HEALTH":
                validateHealthPolicy(policy);
                break;

            default:
                throw new IllegalArgumentException(
                        "Unsupported policy type.");
        }
    }

    private void validateMotorPolicy(Policy policy) {

        requireText(policy.getVehicleRegistration(),
                "Vehicle registration is required.");

        requireText(policy.getMake(),
                "Vehicle make is required.");

        requireText(policy.getModel(),
                "Vehicle model is required.");

        if (policy.getVehicleYear() <= 0) {
            throw new IllegalArgumentException(
                    "Please enter a valid vehicle year.");
        }

        if (policy.getVehicleValue() == null
                || policy.getVehicleValue().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Vehicle value must be greater than zero.");
        }

        requireText(policy.getVehicleType(),
                "Please select a vehicle type.");

        requireText(policy.getCoverType(),
                "Please select a cover type.");
    }

    private void validatePropertyPolicy(Policy policy) {

        requireText(policy.getPropertyAddress(),
                "Property address is required.");

        requireText(policy.getPropertyType(),
                "Please select a property type.");

        if (policy.getPropertyValue() == null
                || policy.getPropertyValue().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Property value must be greater than zero.");
        }

        if (policy.getContentsValue() == null
                || policy.getContentsValue().signum() < 0) {
            throw new IllegalArgumentException(
                    "Contents value cannot be negative.");
        }
    }

    private void validateLifePolicy(Policy policy) {

        requireText(policy.getOccupation(),
                "Occupation is required.");

        requireText(policy.getBeneficiaryName(),
                "Beneficiary name is required.");

        requireText(policy.getBeneficiaryContact(),
                "Beneficiary contact is required.");
    }

    private void validateHealthPolicy(Policy policy) {

        requireText(policy.getHealthPlan(),
                "Please select a health plan.");

        if (policy.getNumberOfDependants() < 0) {
            throw new IllegalArgumentException(
                    "Number of dependants cannot be negative.");
        }
    }

    private void requireText(String value, String message) {

        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
    }

    private void calculateLifePremium(Policy policy) throws SQLException {

        PolicyDAO dao = new PolicyDAO();

        LocalDate dateOfBirth
                = dao.getCustomerDateOfBirth(policy.getCustomerID());

        int age = Period.between(dateOfBirth, LocalDate.now()).getYears();

        if (age < 18 || age > 65) {
            throw new IllegalArgumentException(
                    "Life Insurance is only available to customers aged 18 to 65."
            );
        }

        BigDecimal rate;

        if (age <= 30) {
            rate = new BigDecimal("0.010");
        } else if (age <= 40) {
            rate = new BigDecimal("0.015");
        } else if (age <= 50) {
            rate = new BigDecimal("0.020");
        } else if (age <= 60) {
            rate = new BigDecimal("0.030");
        } else {
            rate = new BigDecimal("0.040");
        }

        BigDecimal premium = policy.getCoverageAmount()
                .multiply(rate)
                .setScale(2, RoundingMode.HALF_UP);

        policy.setAnnualPremium(premium);
    }
}
