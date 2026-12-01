/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ubuntusure.service;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Sends plain-text emails through Gmail SMTP.
 *
 * The sender address and Gmail App Password are looked up in this order:
 * 1. JVM system properties  -DUBUNTUSURE_EMAIL=... -DUBUNTUSURE_APP_PASSWORD=...
 * 2. Environment variables  UBUNTUSURE_EMAIL / UBUNTUSURE_APP_PASSWORD
 * 3. An "email.properties" file in the project folder (the folder NetBeans
 *    runs the app from) containing the same two keys.
 *
 * NetBeans only sees environment variables that existed when NetBeans was
 * started, so if emails fail with "Email configuration is missing", restart
 * NetBeans or use option 1 or 3.
 */
public class EmailService {

    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final String SMTP_PORT = "587";
    private static final String TIMEOUT_MS = "15000";

    private static final String EMAIL_KEY = "UBUNTUSURE_EMAIL";
    private static final String PASSWORD_KEY = "UBUNTUSURE_APP_PASSWORD";
    private static final String CONFIG_FILE = "email.properties";

    private EmailService() {
    }

    /**
     * Sends an email and returns true on success. Kept for existing callers.
     */
    public static boolean sendEmail(
            String recipient,
            String subject,
            String messageBody) {

        try {
            send(recipient, subject, messageBody);
            return true;
        } catch (MessagingException e) {
            System.out.println("Email sending failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Sends an email, throwing an exception that explains why it failed.
     */
    public static void send(
            String recipient,
            String subject,
            String messageBody) throws MessagingException {

        if (recipient == null || recipient.trim().isEmpty()) {
            throw new MessagingException("The customer has no email address.");
        }

        Properties config = loadFileConfig();

        String senderEmail = lookup(EMAIL_KEY, config);
        String appPassword = lookup(PASSWORD_KEY, config);

        if (senderEmail == null || appPassword == null) {
            throw new MessagingException(
                    "Email configuration is missing. Set " + EMAIL_KEY
                    + " and " + PASSWORD_KEY
                    + " (restart NetBeans after setting them).");
        }

        // Gmail App Passwords are shown with spaces; SMTP needs them without.
        String password = appPassword.replace(" ", "");

        Properties properties = new Properties();

        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.starttls.required", "true");
        properties.put("mail.smtp.host", SMTP_HOST);
        properties.put("mail.smtp.port", SMTP_PORT);
        properties.put("mail.smtp.ssl.trust", SMTP_HOST);
        properties.put("mail.smtp.connectiontimeout", TIMEOUT_MS);
        properties.put("mail.smtp.timeout", TIMEOUT_MS);
        properties.put("mail.smtp.writetimeout", TIMEOUT_MS);

        Session session = Session.getInstance(
                properties,
                new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(
                                senderEmail,
                                password
                        );
                    }
                }
        );

        MimeMessage email = new MimeMessage(session);

        try {
            email.setFrom(new InternetAddress(
                    senderEmail, "UbuntuSure Insurance", "UTF-8"));
        } catch (java.io.UnsupportedEncodingException e) {
            email.setFrom(new InternetAddress(senderEmail));
        }

        email.setRecipients(
                Message.RecipientType.TO,
                InternetAddress.parse(recipient.trim())
        );

        email.setSubject(subject, "UTF-8");
        email.setText(messageBody, "UTF-8");
        email.setSentDate(new java.util.Date());

        Transport.send(email);

        System.out.println("Email sent successfully to: " + recipient);
    }

    private static String lookup(String key, Properties fileConfig) {

        String value = System.getProperty(key);

        if (isBlank(value)) {
            value = System.getenv(key);
        }

        if (isBlank(value)) {
            value = fileConfig.getProperty(key);
        }

        return isBlank(value) ? null : value.trim();
    }

    private static Properties loadFileConfig() {

        Properties config = new Properties();
        Path file = Paths.get(CONFIG_FILE);

        if (Files.isRegularFile(file)) {
            try (InputStream in = new FileInputStream(file.toFile())) {
                config.load(new java.io.InputStreamReader(
                        in, StandardCharsets.UTF_8));
            } catch (IOException e) {
                System.out.println("Could not read " + CONFIG_FILE
                        + ": " + e.getMessage());
            }
        }

        return config;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
