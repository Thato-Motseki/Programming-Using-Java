/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ubuntusure.model;

import java.math.BigDecimal;

public class LifePolicy extends Policy {

    @Override
    public BigDecimal calculatePremium() {
        if (getAnnualPremium() == null) {
            throw new IllegalStateException(
                    "Life premium must be calculated using the customer's age.");
        }

        return getAnnualPremium();
    }
}
