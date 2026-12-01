
package ubuntusure.service;

import java.util.Scanner;

public class NotificationTest {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter recipient email address: ");
        String recipientEmail = scanner.nextLine().trim();

        NotificationService notificationService =
                new NotificationService();

        boolean result = notificationService.sendNotification(
                1,
                null,
                null,
                "TEST",
                recipientEmail,
                "UbuntuSure Notification Test",
                "Your email notification system is working successfully."
        );

        if (result) {
            System.out.println("NOTIFICATION TEST PASSED.");
        } else {
            System.out.println("NOTIFICATION TEST FAILED.");
        }

        scanner.close();
    }
}

