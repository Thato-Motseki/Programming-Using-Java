/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ubuntusure.model;

import java.math.BigDecimal;

public class PropertyPolicy extends Policy {

    @Override
    public BigDecimal calculatePremium() {
        if (getCoverageAmount() == null) {
            throw new IllegalStateException("Coverage amount is required.");
        }

        return getCoverageAmount()
                .multiply(new BigDecimal("0.02"))
                .setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
