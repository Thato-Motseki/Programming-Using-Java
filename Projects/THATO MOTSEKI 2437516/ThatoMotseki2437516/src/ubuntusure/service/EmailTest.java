/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ubuntusure.service;

public class EmailTest {

    public static void main(String[] args) {

        boolean sent = EmailService.sendEmail(
                "ubuntusureinsurances@gmail.com",
                "UbuntuSure Email Test",
                "Congratulations! UbuntuSure's email notification "
                + "service is working successfully."
        );

        if (sent) {
            System.out.println("TEST PASSED: Email sent successfully.");
        } else {
            System.out.println("TEST FAILED: Email could not be sent.");
        }
    }
}