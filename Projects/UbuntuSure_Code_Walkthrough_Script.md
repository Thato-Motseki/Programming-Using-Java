# UbuntuSure: Code Walkthrough Script

**Presenter:** Thato Motseki (2437516)
**Companion to:** `UbuntuSure_Presentation_Script.md`
**Length:** about 12–15 minutes. You can also use single sections to answer "show me the code for that" during Q&A.

**How to use it:** each section starts with a **behaviour you showed in the demo**. Then it gives the **file and line** to open in NetBeans, the **key code**, and what to **SAY** about it. Press `Ctrl+G` in NetBeans to jump to a line number.

All paths are relative to `src/`.

---

## Opening (30 sec)

**SAY:**
"In the demo you saw *what* the system does. Now I'll show *why* it behaves that way. For each behaviour I'll open the few lines of code that cause it. Most of them are in the service and DAO layers, because that's where the business rules live, not in the screens."

---

## 1. "The database creates itself on first run"

**Behaviour:** On a machine with no UbuntuSure database, the app builds all 15 tables and the demo data without you importing anything.

**Open:** `thatomotseki2437516/ThatoMotseki2437516.java`, line 30, then line 52.

```java
connectToDatabase();                                  // line 30, the first thing main() does
...
if (DatabaseInitializer.initialise()) {              // line 52
```

**Open:** `ubuntusure/config/DatabaseInitializer.java`, lines 42, 59, 87 and 105.

```java
if (isInstalled(connection)) { return false; }                  // line 42
... "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'USER'"            // line 59
if (!line.trim().startsWith("--")) {                             // line 87
for (String sql : script.split(";")) { stmt.execute(sql.trim()); } // line 105
```

**SAY:**
"Startup asks one question: does the `USER` table exist in `information_schema`? If it does, nothing happens. If it doesn't, the app reads the SQL script bundled inside the program, skips the comment lines, splits it on semicolons and runs each statement. I check for a table rather than the database name, so even an empty database left behind by a failed import gets repaired."

---

## 2. "If MySQL rejects the login, the app asks for credentials"

**Behaviour:** On a MySQL Workbench install where root has a password, a *MySQL Login* dialog appears once, and you are never asked again.

**Open:** `ubuntusure/config/DatabaseConnection.java`, lines 49 and 64–67.

```java
private static final int ACCESS_DENIED = 1045;              // line 49
user     = setting("UBUNTUSURE_DB_USER",     file.getProperty("db.user", "root")); // line 64
password = setting("UBUNTUSURE_DB_PASSWORD", file.getProperty("db.password", "")); // line 66
```

**Open:** `ThatoMotseki2437516.java`, lines 58 and 67.

```java
DatabaseConnection.saveCredentials();                // line 58: written to db.properties
if (!DatabaseConnection.isAccessDenied(e)) {         // line 67: error 1045?
```

**SAY:**
"There are no passwords in the source code. The app looks in three places in order: environment variables, then a local `db.properties` file, then the XAMPP default of root with no password. If MySQL answers with error **1045, access denied**, the app shows the login dialog instead of crashing. A successful login is saved to `db.properties`, so it only asks once. Any other error, for example MySQL not running, shows a clear message and exits."

---

## 3. "Splash screen, then login"

**Open:** `ubuntusure/ui/Splash.java`, lines 39, 50 and 56.

```java
javax.swing.Timer timer = new javax.swing.Timer(interval, event -> { ... }); // line 39
if (progress >= 100) {                                                       // line 50
    LoginFrame loginFrame = new LoginFrame();                                // line 56
```

**SAY:**
"The progress bar uses a `javax.swing.Timer`, not `Thread.sleep`. The Timer fires on the Event Dispatch Thread, so the window keeps repainting smoothly. At 100% it stops itself, opens the login screen and closes the splash."

---

## 4. "Wrong password, inactive user and blank fields are all refused"

**Behaviour:** `admin` with `wrongpass` gives *"Invalid username or password."*. A deactivated user gets the same message.

**Open:** `ubuntusure/service/AuthenticationService.java`, lines 38, 44 and 51.

```java
User user = userDAO.findByUsername(username.trim());               // line 38
if (!user.isActive()) { return null; }                             // line 44
|| !BCrypt.checkpw(new String(password), storedHash)) { return null; } // line 51
```

**SAY:**
"Line 51 is the heart of the login. The database never stores the password itself, only a BCrypt hash. `checkpw` hashes what the user typed, using the salt stored in that hash, and compares the results. Line 44 is why a deactivated account can't log in even with the correct password. Every kind of failure returns the same `null`, so the user always sees one generic message. That way an attacker can't tell whether a username exists."

**Open:** `ubuntusure/ui/LoginFrame.java`, line 219.

```java
Arrays.fill(password, '\0');                         // line 219, in the finally block
```

**SAY:** "The password is read as a `char[]` rather than a `String`, and it's overwritten in memory as soon as we're done with it, whether the login succeeded or not."

**Where passwords are created:** `ubuntusure/dao/UserManagementDAO.java`, lines 94–95.

```java
String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt(12));
```

**SAY:** "When the administrator adds a user, the password is hashed with a fresh random salt and a work factor of 12. Every extra point of work factor doubles the cost of a brute-force attack."

---

## 5. "Each role sees a different dashboard"

**Open:** `ubuntusure/ui/LoginFrame.java`, lines 167, 174 and 183.

```java
if (roleID == 3) { new AdminDashboard(userID) ... }                    // line 167
else if (roleID == 2) { new ClaimsOfficerDashboard(userID) ... }       // line 174
else if (roleID == 1) { new InsuranceOfficerDashboard(userID) ... }    // line 183
```

**Open:** `ubuntusure/ui/ViewClaimsFrame.java`, lines 132–137.

```java
boolean claimsOfficer = roleID == 2;
viewDetailsButton.setVisible(claimsOfficer);       // only claims officers approve or reject
processPaymentsButton.setVisible(claimsOfficer);   // only claims officers pay
createClaimButton.setVisible(roleID == 1 || roleID == 2);
```

**SAY:**
"Role-based access happens at two levels. At login, the role ID decides which dashboard opens. Inside shared screens like *View Claims*, buttons are hidden by role. The Claims screen is the same window for everyone, but only a Claims Officer sees **View Details** and **Process Payments**. That's why the administrator can view claims but can't approve them."

---

## 6. "The premium is calculated automatically": polymorphism

**Behaviour:** A private car worth M250,000 with Comprehensive cover gives a premium of **M12,500.00**.

**Open:** `ubuntusure/ui/CreatePolicyFrame.java`, lines 939–948 and 1036.

```java
Policy selectedPolicy;                                              // line 939
case "Motor":    selectedPolicy = new ubuntusure.model.MotorPolicy();    break;
case "Property": selectedPolicy = new ubuntusure.model.PropertyPolicy(); break;
...
premium = selectedPolicy.calculatePremium();                        // line 1036
```

**Open:** `ubuntusure/model/MotorPolicy.java`, lines 10, 45, 51 and 77.

```java
public class MotorPolicy extends Policy {                          // line 10
} else if ("Comprehensive".equalsIgnoreCase(coverType)) {          // line 45
    case "Private Car": rate = new BigDecimal("0.05");             // line 51
return getVehicleValue().multiply(rate).setScale(2, RoundingMode.HALF_UP); // line 77
```

**SAY:**
"Line 939 declares the variable as the parent type, `Policy`. The `switch` decides which *subclass* object goes into it. Then line 1036 calls `calculatePremium()` without knowing which kind of policy it is. Java decides at runtime: a `MotorPolicy` uses the vehicle-rate table, a `PropertyPolicy` uses 2% (`PropertyPolicy.java` line 18), and a `HealthPolicy` uses 4% (`HealthPolicy.java` line 18). That is **runtime polymorphism**. Adding a fifth product would mean writing one new subclass, without touching this line.

For the demo: Comprehensive plus Private Car gives a rate of 0.05, and 250,000 × 0.05 = **12,500.00**. I use `BigDecimal`, not `double`, because money must never have floating-point rounding errors, and I round half-up to two decimals."

---

## 7. "Life cover is priced by age, and only for ages 18 to 65"

**Behaviour:** Thabo, aged 38, with M500,000 of cover pays **M7,500**. A customer aged 17 or 70 is refused.

**Open:** `ubuntusure/service/PolicyService.java`, lines 31, 199, 201 and 209.

```java
if ("LIFE".equalsIgnoreCase(policy.getPolicyType())) { calculateLifePremium(policy); } // line 31
int age = Period.between(dateOfBirth, LocalDate.now()).getYears();                     // line 199
if (age < 18 || age > 65) { throw new IllegalArgumentException(                       // line 201
        "Life Insurance is only available to customers aged 18 to 65."); }
if (age <= 30) { rate = 0.010 } else if (age <= 40) { rate = 0.015 } ...              // line 209
```

**Open:** `ubuntusure/model/LifePolicy.java`.

```java
if (getAnnualPremium() == null) {
    throw new IllegalStateException("Life premium must be calculated using the customer's age.");
}
return getAnnualPremium();
```

**SAY:**
"Life is the one product whose price depends on the *customer*, not just the policy. So the service first loads the customer's date of birth from the database and works out their exact age with `Period.between`. Age 38 falls in the 31-to-40 band, which is 1.5%, and 500,000 × 0.015 = 7,500. `LifePolicy.calculatePremium()` refuses to return anything if that age-based step was skipped. That guard is how the class protects itself from being used wrongly."

---

## 8. "Bad data never reaches the database": validation

**Behaviour:** *"Enter a valid email address."*, *"A customer with this national ID … already exists."* and *"Policy end date must be after its start date."*

**Open:** `ubuntusure/service/CustomerService.java`, lines 44, 79, 93 and 100.

```java
if (customerDAO.nationalIDExists(customer.getNationalID())) {        // line 44: duplicate check
if (!customer.getDateOfBirth().isBefore(LocalDate.now())) {          // line 79: DOB must be in the past
        .matches("[+]?[0-9() -]{7,20}")                              // line 93: phone format
Pattern.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", ...) // line 100: email format
```

**Open:** `ubuntusure/service/PolicyService.java`, lines 35–39 and 71.

```java
policy.setAnnualPremium(policy.calculatePremium());   // line 35: recalculated on the server side
validatePolicy(policy);                               // line 37
return policyDAO.createPolicy(policy);                // line 39
if (!policy.getEndDate().isAfter(policy.getStartDate())) {   // line 71
```

**SAY:**
"Validation sits in the **service layer**, so it doesn't matter which screen calls it. Each rule throws an `IllegalArgumentException` carrying a readable message, and the screen just shows `e.getMessage()`.

Line 35 matters most here. Even if the premium field on the form were edited by hand, the service **recalculates the premium itself** before saving. The user interface is never trusted for money.

The database is the last line of defence: the `CHECK` and `UNIQUE` constraints in the SQL script enforce the same rules again."

---

## 9. "A policy saves both its parts, or nothing": transactions

**Behaviour:** Saving a Motor policy writes one row to `INSURANCE_POLICY` and one row to `MOTOR_POLICY`, and you get a policy number like `UBS-XXXXXXXX-XXX`.

**Open:** `ubuntusure/dao/PolicyDAO.java`, lines 69, 82, 90, 124, 144, 147 and 153.

```java
String policyNumber = "UBS-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(); // line 69
conn.setAutoCommit(false);                                        // line 82: start the transaction
conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)       // line 90: get the new policy_ID
case "MOTOR": insertMotorPolicy(conn, policyID, policy);          // line 124: child row, same connection
conn.commit();                                                    // line 144: both rows saved together
policy.setPolicyNumber(policyNumber);                             // line 147: used by the email
conn.rollback();                                                  // line 153: on any error, undo both
```

**SAY:**
"A policy is stored across two tables: the general details, and the product-specific details. Line 82 turns off auto-commit, so both inserts become **one transaction**. Line 90 asks MySQL for the auto-generated `policy_ID`, which becomes the key of the child row. If the second insert fails, for example because of a duplicate vehicle registration, line 153 rolls back the first insert too. You never get a half-saved policy. The policy number comes from a UUID, so it is effectively unique without having to query the database for the last number used."

---

## 10. "Claims are only accepted on active policies, and life claims need the right beneficiary"

**Open:** `ubuntusure/dao/ClaimDAO.java`, lines 160, 217, 220 and 243.

```java
WHERE p.policy_ID = ? FOR UPDATE                                   // line 160: lock the policy row
"Claims can only be submitted against active policies."            // line 217
boolean isLife = "LIFE".equalsIgnoreCase(policyType);              // line 220
"The beneficiary details do not match the registered Life Insurance beneficiary." // line 243
```

**SAY:**
"Before inserting a claim, the DAO reads the policy **with `FOR UPDATE`**, which locks the row until the transaction finishes, so the policy can't be cancelled halfway through. The policy must have status ACTIVE and today's date must fall between its start and end dates. For a Life claim, the beneficiary name and contact typed in must match the beneficiary registered on the policy. That stops someone else from claiming."

---

## 11. "You can't approve more than the cover, and you can't assess a claim twice"

**Behaviour:** Approving M200,000 on a policy with M180,000 of cover gives *"Approved amount cannot exceed the policy coverage limit of 180000.00."*

**Open:** `ubuntusure/dao/ClaimDAO.java`, lines 326, 344, 365–368, 372, 380 and 419.

```java
FOR UPDATE                                                         // line 326
conn.setAutoCommit(false);                                         // line 344
if (!"SUBMITTED".equals(currentStatus) && !"UNDER_REVIEW".equals(currentStatus)) {
    throw new SQLException("This claim has already been assessed."); // lines 365–368
}
if ("APPROVED".equals(decision) && approvedAmount.compareTo(coverageLimit) > 0) // line 372
if (... "LIFE" ... && approvedAmount.compareTo(coverageLimit) != 0)           // line 380
conn.commit();                                                     // line 419
```

**SAY:**
"Three rules are enforced here.

First, the **state machine**: a claim can only be assessed while it is SUBMITTED or UNDER_REVIEW. Once it's approved or rejected, it can't be assessed again.

Second, the **coverage limit**: `compareTo(coverageLimit) > 0` blocks approving more than the policy covers. I use `compareTo` because `BigDecimal.equals` would treat 180000.0 and 180000.00 as different.

Third, **life policies pay out in full**. A life claim must be approved for exactly the cover amount, because a life policy pays a fixed benefit.

The assessment insert and the claim status update are committed together on line 419."

---

## 12. "Payment uses the approved amount and can only happen once"

**Behaviour:** Paying CLM-DEMO-0001 creates `UBS-PAY-…` for **M40,000**, and the claim disappears from the payment list.

**Open:** `ubuntusure/dao/ClaimPaymentDAO.java`, lines 19–34, 53, 86, 111 and 116.

```java
SELECT c.status, ca.approved_amount FROM CLAIM c
JOIN CLAIM_ASSESSMENT ca ON c.claim_ID = ca.claim_ID
WHERE c.claim_ID = ? AND ca.decision = 'APPROVED'
AND NOT EXISTS (SELECT 1 FROM CLAIM_PAYMENT cp WHERE cp.claim_ID = c.claim_ID)
FOR UPDATE                                                         // line 34
...
insertStmt.setBigDecimal(4, approvedAmount);                       // from the database, not the screen
UPDATE CLAIM SET status = 'PAID' WHERE claim_ID = ? AND status = 'APPROVED'
conn.commit();                                                     // line 111
```

**SAY:**
"This is the most protected piece of code in the system, because it moves money. The `NOT EXISTS` subquery means a claim that has already been paid isn't found at all. `FOR UPDATE` stops two officers from paying the same claim at the same moment. The amount comes from the **assessment record in the database**, not from a text box. The `UPDATE … AND status = 'APPROVED'` only succeeds if the claim is still approved. As a final safety net, the database has a `UNIQUE` constraint on `CLAIM_PAYMENT.claim_ID`. So even a bug in Java couldn't produce a second payment."

**Called from:** `ubuntusure/ui/ProcessPaymentFrame.java`, line 269: `dao.processPayment(claimID, currentUserID);`

---

## 13. "Cancel keeps history; delete removes everything"

**Open:** `ubuntusure/dao/PolicyDAO.java`, lines 410 and 425.

```java
INSERT INTO POLICY_STATUS_HISTORY (policy_ID, changed_by_user_ID, previous_status, new_status, reason)
SELECT policy_ID, ?, status, 'CANCELLED', ? FROM INSURANCE_POLICY WHERE ... AND status <> 'CANCELLED'  // line 410
UPDATE INSURANCE_POLICY SET status = 'CANCELLED' WHERE ... AND status <> 'CANCELLED'                 // line 425
```

**Open:** `ubuntusure/dao/CustomerDAO.java`, the `deactivateCustomer` method.

```java
UPDATE CUSTOMER SET is_active = FALSE WHERE customer_ID = ?
int cancelled = PolicyDAO.cancelPolicies(connection, "customer_ID", customerID, changedByUserID,
        "Customer account deactivated");
connection.commit();
```

**SAY:**
"Cancelling a policy first writes an **audit row** recording who changed it, from which status to which, and why, and then marks the policy CANCELLED. Nothing is deleted. Deactivating a customer **reuses the same method** on the same connection, so the customer and all of their policies change in one transaction. Permanent delete exists too, but it removes child tables first so that no foreign key blocks it, and it also runs inside a single transaction."

---

## 14. "Emails are sent, and failures are logged instead of crashing"

**Behaviour:** After a registration, policy or assessment, the customer is emailed. If email isn't configured, you see *"The record was saved, but the email could not be sent…"*.

**Open:** `ubuntusure/service/NotificationService.java`, lines 53, 69, 76, 87 and 92.

```java
// Step 1: Record notification as PENDING          line 53
// Step 2: Attempt email delivery                  line 69
} catch (Exception | LinkageError e) {             // line 76
// Step 3: Update delivery status                  line 87
sent ? "SENT" : "FAILED",                          // line 92
```

**Open:** `ubuntusure/service/EmailService.java`, lines 75, 80, 86, 91 and 131.

```java
String senderEmail = lookup(EMAIL_KEY, config);                 // line 75: env var or email.properties
"Email configuration is missing. Set " + EMAIL_KEY ...          // line 80
String password = appPassword.replace(" ", "");                 // line 86: Gmail app-password format
properties.put("mail.smtp.starttls.enable", "true");            // line 91: encrypted connection
Transport.send(email);                                          // line 131
```

**SAY:**
"Notification follows three steps. First it writes a **PENDING** row to `EMAIL_NOTIFICATION`. Then it tries to send. Then it updates the row to **SENT**, or to **FAILED** with the error message. Line 76 also catches `LinkageError`, so even a missing mail library can't crash the app. The important design decision is that **the business action is never undone because an email failed**. The claim is still approved. We just log that the email didn't go. Email goes through Gmail on port 587 with STARTTLS, so it is encrypted, and the sender credentials come from the environment, never from the code."

---

## 15. "The screen doesn't freeze while loading": SwingWorker

**Open:** `ubuntusure/ui/CustomersFrame.java`, line 294. The same pattern is in `ViewClaimsFrame` line 59, `ViewPoliciesFrame` line 66 and `ProcessPaymentFrame` line 48.

```java
new SwingWorker<List<Customer>, Void>() {
    protected List<Customer> doInBackground() throws Exception {
        return new CustomerDAO().getAllCustomers();       // runs on a background thread
    }
    protected void done() {
        List<Customer> customers = get();                 // back on the Event Dispatch Thread
        for (Customer customer : customers) { model.addRow(...); }
    }
}.execute();
```

**SAY:**
"Swing has a single thread that draws the window, the Event Dispatch Thread. If I ran a database query on it, the window would freeze until the query returned. `doInBackground()` runs the query on a worker thread. `done()` then runs back on the Event Dispatch Thread, which is the only safe place to update the table. That's **multithreading**, used where it actually makes a difference to the user."

---

## 16. "Dashboard numbers and reports come straight from the database"

**Open:** `ubuntusure/dao/DashboardDAO.java`, the pending-claims query.

```java
"SELECT COUNT(*) FROM CLAIM WHERE status IN ('SUBMITTED', 'UNDER_REVIEW')"
```

**Open:** `ubuntusure/dao/ReportsDAO.java`, lines 34–40.

```java
if (fromDate != null) { sql += " AND p.start_date >= ?"; }    // line 35
if (toDate   != null) { sql += " AND p.start_date <= ?"; }    // line 40
```

**SAY:**
"The dashboard cards are plain `COUNT(*)` queries, so they're always live. The reports build their `WHERE` clause from the date filters that were filled in. Only the `?` placeholders are added, and the dates are bound as parameters, so this dynamic SQL is still safe from SQL injection."

---

## 17. "Export CSV opens in Excel"

**Open:** `ubuntusure/ui/ReportsFrame.java`, lines 489–541.

```java
chooser.setSelectedFile(new File(currentReport.toLowerCase() + "_report.csv"));
try (FileWriter writer = new FileWriter(file)) {
    writer.write(escapeCSV(model.getColumnName(col)));       // header row
    writer.write(escapeCSV(value == null ? "" : value.toString())); // data rows
}
private String escapeCSV(String value) {
    return "\"" + value.replace("\"", "\"\"") + "\"";        // line 541
}
```

**SAY:**
"The export writes exactly what's in the on-screen table: the column headings, then each row. `escapeCSV` on line 541 wraps every value in quotes and doubles any quotes inside it. That's the CSV standard, so an address like *'Maseru, Lesotho'* stays in one cell instead of splitting at the comma. `try-with-resources` makes sure the file is closed even if writing fails."

---

## Closing (30 sec)

**SAY:**
"To sum up the patterns you've seen:
- **Polymorphism** prices four products through one method call.
- **Transactions with `FOR UPDATE`** keep multi-table changes consistent and stop the same claim being paid twice.
- **Validation in the service layer**, backed by database constraints, rejects bad data.
- **BCrypt and PreparedStatements** give security.
- **SwingWorker** keeps the interface responsive.
- **Failures are logged and contained**, so an email problem never breaks a business action.

Thank you. I'm happy to open any other part of the code."

---

## Appendix: quick lookup (behaviour → file:line)

| Behaviour | File | Line(s) |
|---|---|---|
| Database created automatically | `config/DatabaseInitializer.java` | 42, 59, 105 |
| MySQL login prompt (error 1045) | `config/DatabaseConnection.java` / `ThatoMotseki2437516.java` | 49 / 67 |
| Password check | `service/AuthenticationService.java` | 51 |
| Inactive user refused | `service/AuthenticationService.java` | 44 |
| Password wiped from memory | `ui/LoginFrame.java` | 219 |
| Password hashing for new users | `dao/UserManagementDAO.java` | 94–95 |
| Routing by role | `ui/LoginFrame.java` | 167, 174, 183 |
| Buttons hidden by role | `ui/ViewClaimsFrame.java` | 132–137 |
| Polymorphic premium call | `ui/CreatePolicyFrame.java` | 939, 1036 |
| Motor rate table | `model/MotorPolicy.java` | 25–77 |
| Life premium by age, 18–65 only | `service/PolicyService.java` | 199–209 |
| Premium recalculated before saving | `service/PolicyService.java` | 35 |
| Customer validation | `service/CustomerService.java` | 44, 79, 93, 100 |
| Policy transaction | `dao/PolicyDAO.java` | 82, 144, 153 |
| Claim only on an active policy | `dao/ClaimDAO.java` | 217 |
| Life beneficiary must match | `dao/ClaimDAO.java` | 243 |
| Claim can only be assessed once | `dao/ClaimDAO.java` | 365–368 |
| Coverage limit on approval | `dao/ClaimDAO.java` | 372 |
| Life claims approved in full | `dao/ClaimDAO.java` | 380 |
| Pay once, approved amount only | `dao/ClaimPaymentDAO.java` | 19–34, 111 |
| Cancel with audit history | `dao/PolicyDAO.java` | 410, 425 |
| Email logged as PENDING → SENT / FAILED | `service/NotificationService.java` | 53, 69, 87 |
| Missing email configuration | `service/EmailService.java` | 80 |
| Background loading | `ui/CustomersFrame.java` | 294 |
| CSV quoting | `ui/ReportsFrame.java` | 541 |

---

## Be ready for this question

**"The life premium calculation appears twice. Why?"**
It does: once in `CreatePolicyFrame.java` (around line 1016), so the screen can preview the premium, and once in `PolicyService.calculateLifePremium`, which is the value actually saved. Honest answer: "The service-layer version is the one that counts, because the server never trusts the screen. With more time I'd have the screen call the service method so the age bands live in one place only."
