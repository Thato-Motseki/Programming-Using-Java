/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ubuntusure.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class MotorPolicy extends Policy {

    @Override
    public BigDecimal calculatePremium() {

        String vehicleType = getVehicleType();
        String coverType = getCoverType();

        if (vehicleType == null || coverType == null) {
            throw new IllegalStateException(
                    "Vehicle type and cover type are required.");
        }

        BigDecimal rate;

        if ("Third Party".equalsIgnoreCase(coverType)) {

            switch (vehicleType) {
                case "Motorcycle":
                    rate = new BigDecimal("0.02");
                    break;
                case "Private Car":
                    rate = new BigDecimal("0.025");
                    break;
                case "Minibus":
                    rate = new BigDecimal("0.03");
                    break;
                case "Truck":
                    rate = new BigDecimal("0.035");
                    break;
                default:
                    throw new IllegalArgumentException(
                            "Invalid vehicle type.");
            }

        } else if ("Comprehensive".equalsIgnoreCase(coverType)) {

            switch (vehicleType) {
                case "Motorcycle":
                    rate = new BigDecimal("0.04");
                    break;
                case "Private Car":
                    rate = new BigDecimal("0.05");
                    break;
                case "Minibus":
                    rate = new BigDecimal("0.06");
                    break;
                case "Truck":
                    rate = new BigDecimal("0.07");
                    break;
                default:
                    throw new IllegalArgumentException(
                            "Invalid vehicle type.");
            }

        } else {
            throw new IllegalArgumentException(
                    "Invalid cover type.");
        }

        if (getVehicleValue() == null
                || getVehicleValue().signum() <= 0) {
            throw new IllegalStateException(
                    "A valid vehicle value is required.");
        }

        return getVehicleValue()
                .multiply(rate)
                .setScale(2, RoundingMode.HALF_UP);
    }
}