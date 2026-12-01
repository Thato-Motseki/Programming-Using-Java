# UbuntuSure Insurance Management System

## 1. Project Overview

UbuntuSure Insurance Management System is a Java desktop application developed to support the management of insurance operations. The system provides functionality for customer registration, insurance policy management, claims processing, payments, reporting and user administration.

The application uses Java Swing for its graphical user interface and MySQL for relational data storage. JDBC provides communication between the application and the database.

## 2. Technologies Used

* Java
* Java Swing
* NetBeans IDE
* Apache Ant
* MySQL
* JDBC
* MySQL Connector/J
* jBCrypt for password hashing and verification
* Java file handling for CSV report exports
* SMTP for email notifications

## 3. System Modules

The application contains the following modules:

**User Management:** Supports system user administration and role-based access.

**Customer Management:** Allows Insurance Officers to register and view customer records.

**Policy Management:** Supports Motor, Property, Life and Health insurance policies, including product-specific premium calculations.

**Claims Management:** Supports claim submission, review, assessment, approval and rejection.

**Payments Management:** Supports processing and recording approved claim payments.

**Notifications:** Sends email notifications following relevant customer, policy and claim activities.

**Reports:** Generates customer, policy, claims and payment reports, with CSV export functionality.

## 4. User Roles

The system supports three user roles:

* Administrator
* Insurance Officer
* Claims Officer

Each role has access to functionality appropriate to its responsibilities.

## 5. Project Structure

The Java source code is organised into the following packages:

| Package              | Description                             |
| -------------------- | --------------------------------------- |
| `ubuntusure.config`  | Database configuration and connectivity |
| `ubuntusure.model`   | Application entities and policy classes |
| `ubuntusure.dao`     | Database access operations              |
| `ubuntusure.service` | Business logic and validation           |
| `ubuntusure.ui`      | Java Swing interfaces                   |
| `ubuntusure.util`    | Reusable utility classes                |
| `ubuntusure.reports` | Reporting functionality                 |

The project follows a layered structure to separate presentation, business logic and database operations.

## 6. Installation Requirements

Before running the application, ensure that the following are installed:

1. Java Development Kit (JDK).
2. NetBeans IDE.
3. MySQL Server 8.0 or a compatible version.
4. MySQL Workbench.
5. MySQL Connector/J.
6. jBCrypt library.
7. Other external libraries included in the project.

## 7. Database Setup

The supplied database script is:

`ThatoMotseki2437516.sql`

The script creates the database:

`ThatoMotseki2437516`

**Automatic setup (default):** the application imports the database itself. On startup it checks whether the `ThatoMotseki2437516` database exists on the MySQL server. If it does not, it runs a bundled copy of the script (`src/db/ThatoMotseki2437516.sql`). The only requirements are that MySQL Server is running and that the credentials in section 8 are set. If setup fails, the application shows the reason and closes.

**Manual setup (optional):** to import the script yourself instead:

1. Start MySQL Server.
2. Open MySQL Workbench.
3. Connect to your MySQL instance.
4. Open `ThatoMotseki2437516.sql`.
5. Execute the script.
6. Refresh the Schemas panel.
7. Confirm that the database and its tables have been created.

The script includes demonstration records for the system's main entities and workflows.

**Important:** Back up existing data before executing database scripts.

## 8. Database Connection Configuration

No code changes are needed. The source code contains no MySQL username or password.

The application connects to the `ThatoMotseki2437516` database on `localhost:3306` and finds credentials in this order:

1. The environment variables `UBUNTUSURE_DB_USER` and `UBUNTUSURE_DB_PASSWORD`, if set. Restart NetBeans after setting them.
2. A `db.properties` file in the project folder, saved automatically after you log in once (see below).
3. The XAMPP default: username `root` with no password.

**MySQL Server / Workbench users:** if root has a password, MySQL rejects the default login and the application shows a **MySQL Login** dialog at startup. Enter the username and password you use in MySQL Workbench. They are saved to `db.properties`, so you are only asked once. To change them later, delete `db.properties` and restart the application.

`db.properties` stores the password in plain text on your computer only. It is excluded from Git and must not be shared or submitted.

**Demonstration accounts** (created by the database script):

| Username | Password | Role |
| -------- | -------- | ---- |
| `admin` | `UbuntuSure@123` | Administrator |
| `insurance.officer` | `UbuntuSure@123` | Insurance Officer |
| `claims.officer` | `UbuntuSure@123` | Claims Officer |

**Using XAMPP instead of MySQL Server:**

1. Open the XAMPP Control Panel and start **MySQL**. Apache is not required.
2. Run the application. XAMPP's default account (`root`, no password) is used automatically, so no login is needed. If you have given root a password, the MySQL Login dialog asks for it. The database is created automatically. To import it manually instead, use phpMyAdmin (`http://localhost/phpmyadmin`, which needs Apache running): **Import → choose `ThatoMotseki2437516.sql` → Import**.

XAMPP uses MariaDB. The script has been tested on MariaDB 10.11 (XAMPP) and MySQL 8.0.

**If MySQL Server and XAMPP are both installed:** both use port 3306, so only one can run at a time. XAMPP's MySQL will not start while the MySQL80 Windows service is running. Either stop the MySQL80 service (Windows Services) before starting XAMPP, or change XAMPP's port (XAMPP Control Panel → MySQL → Config → `my.ini`, set `port=3307` in both places) and tell the application to use it by setting the environment variable `UBUNTUSURE_DB_PORT=3307`, or by adding `db.port=3307` to `db.properties`.

## 9. Running the Application

1. Open NetBeans IDE.
2. Select **File → Open Project**.
3. Locate the UbuntuSure project folder.
4. Open the project containing `build.xml`.
5. Confirm that all required libraries are available.
6. Configure the database connection.
7. Ensure that MySQL Server is running.
8. Select **Clean and Build**.
9. Once the build succeeds, select **Run Project**.

The application should launch and display its login interface.

## 10. Email Configuration

Email notifications require valid SMTP configuration.

Ensure that the email settings contain the appropriate SMTP server, port, sender address and authentication credentials.

The application sends email through Gmail SMTP. Set the environment variables `UBUNTUSURE_EMAIL` (sender Gmail address) and `UBUNTUSURE_APP_PASSWORD` (a Gmail App Password), then restart NetBeans. Alternatively, create an `email.properties` file in the project folder containing those two keys. If they are not set, the application still works and reports that the email could not be sent.

Do not publish actual email passwords or sensitive configuration details in the project repository.

Successful email delivery depends on valid external email configuration.

## 11. Multithreading

The application uses Java SwingWorker to execute selected database retrieval operations in background threads.

This helps prevent lengthy database operations from blocking the Swing Event Dispatch Thread and improves interface responsiveness.

## 12. Reporting

The reporting module supports customer, policy, claims and payment reports.

Reports include date filtering and CSV export functionality.

Exported files can be opened using spreadsheet applications.

## 13. Security Considerations

* Passwords are stored as hashes rather than plain-text values.
* User access is controlled through assigned roles.
* Database relationships are protected through primary and foreign keys.
* Input validation is applied to relevant operations.
* Database and email credentials should remain confidential.

## 14. Limitations

UbuntuSure is an academic insurance-management application.

Payment processing records claim payments within the application and should not be interpreted as a live banking integration.

Email notifications depend on external SMTP configuration.

## 15. Project Deliverables

The project submission includes:

* Java source code.
* MySQL database script.
* Entity Relationship Diagram.
* UML Class Diagram.
* README documentation.
* Final Project Report.
