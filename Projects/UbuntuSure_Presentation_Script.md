# UbuntuSure Insurance Management System — Presentation Script

**Presenter:** Thato Motseki (2437516)
**Length:** about 15–18 minutes (8 min explanation, 8–10 min live demo)

How to read this script:
- **SAY:** what you say out loud.
- **DO:** what you click or show on screen.
- **EXPECT:** what should appear. These results come from the project's own code and demo data.

---

## 0. Before the presentation (checklist — not spoken)

1. **Load the demo database.** Your local MySQL currently holds development data (users `smith`, `doe`, `white`, `tao`; 4 customers). The demo accounts below will **not** log in against it. To present on the clean submission data:
   - Back up your current data first:
     `mysqldump -u root -p ThatoMotseki2437516 > backup_before_demo.sql`
   - Drop it (in MySQL Workbench): `DROP DATABASE ThatoMotseki2437516;`
   - Start the app. It sees that the database is missing and re-creates it from `src/db/ThatoMotseki2437516.sql`.
2. **Email (optional but impressive).** Set `UBUNTUSURE_EMAIL` and `UBUNTUSURE_APP_PASSWORD` (a Gmail App Password), then restart NetBeans. To show a real email arriving, temporarily change one demo customer's email to an inbox you can open on screen. Without this, the app still works and tells you the email could not be sent.
3. In NetBeans: **Clean and Build**, then do one trial run.
4. Keep these open in tabs: MySQL Workbench (the schema), the ERD and UML diagrams, and `MotorPolicy.java` / `PolicyService.java`.

**Demo logins** (password for all three: `UbuntuSure@123`):

| Username | Role |
|---|---|
| `admin` | Administrator |
| `insurance.officer` | Insurance Officer (Mpho Mokoena) |
| `claims.officer` | Claims Officer (Lerato Molefe) |

---

## 1. Introduction (1 min)

**SAY:**
"Good day. My name is Thato Motseki, student number 2437516. Today I'm presenting **UbuntuSure**, an insurance management system I built in Java.

An insurance company needs to register customers, sell them policies, handle their claims and pay out approved claims. It also needs to keep a record of every step. UbuntuSure is a desktop application that does all of that. It supports four insurance products, Motor, Property, Life and Health, and three staff roles, each with its own dashboard.

I'll first explain how the system is built, and then show it working from start to finish."

---

## 2. Technologies (1 min)

**SAY:**
"The system uses:
- **Java Swing** for the user interface, built in **NetBeans** with **Apache Ant**.
- **MySQL** for storage, connected through **JDBC** with MySQL Connector/J.
- **jBCrypt**, so that passwords are stored as hashes and never as plain text.
- **Jakarta Mail** over Gmail SMTP for email notifications to customers.
- **Java file I/O** to export reports to CSV, which opens in Excel."

---

## 3. Architecture (2 min)

**DO:** Show the `src/ubuntusure` package tree in NetBeans.

**SAY:**
"The code is organised in layers, and each layer has one job:

| Package | Responsibility |
|---|---|
| `ui` | 17 Swing screens: login, dashboards, forms and tables |
| `service` | Business rules and validation: authentication, customers, policies, notifications, email |
| `dao` | Data Access Objects. All SQL lives here. |
| `model` | Classes such as `Customer`, `User` and `Policy` |
| `config` | The database connection and automatic database setup |
| `util` | Helpers, such as a BCrypt hash generator |

The screens never write SQL directly. A screen calls a service, the service checks the rules, and the DAO talks to the database. If the database changed, only the DAO layer would need to change."

**SAY (startup flow):**
"When the program starts, `main` in `ThatoMotseki2437516.java` does two things.

First, it connects to MySQL. `DatabaseInitializer` checks whether the `USER` table exists. If it doesn't, the app runs the bundled SQL script itself, so the marker doesn't have to import anything by hand.

The source code contains no credentials. The app looks for them in environment variables first, then in a local `db.properties` file, and falls back to the XAMPP default. If MySQL rejects the login, a **MySQL Login** dialog appears and the details are saved for next time.

Second, it shows a splash screen with a progress bar driven by a Swing `Timer`, and then opens the login screen."

---

## 4. Database design (2 min)

**DO:** Show the ERD or the schema in MySQL Workbench.

**SAY:**
"The database has 15 tables in five groups:
1. **Access control:** `ROLE` and `USER`.
2. **Customers:** `CUSTOMER`.
3. **Policies:** a general `INSURANCE_POLICY` table, plus one detail table per product: `MOTOR_POLICY`, `PROPERTY_POLICY`, `LIFE_POLICY` and `HEALTH_POLICY`. Each detail table shares the parent's primary key, which mirrors the inheritance in the Java code.
4. **Claims:** `CLAIM`, `CLAIM_ASSESSMENT` and `CLAIM_PAYMENT`.
5. **Audit:** `EMAIL_NOTIFICATION`, `POLICY_STATUS_HISTORY` and `CLAIM_STATUS_HISTORY`.

The database enforces integrity, not only the Java code:
- **Foreign keys** with `ON DELETE RESTRICT`, so you cannot delete a user who created records.
- **CHECK constraints**: coverage must be above zero, the end date must be after the start date, and an approved assessment must have an amount but no rejection reason (a rejected one is the reverse).
- **UNIQUE constraints** on national ID, policy number, vehicle registration and payment reference. A claim can also be paid only once, because `claim_ID` is unique in `CLAIM_PAYMENT`.
- **ENUM** statuses. A claim moves through `SUBMITTED → UNDER_REVIEW → APPROVED / REJECTED → PAID`."

---

## 5. Object-oriented design (2 min)

**DO:** Open `Policy.java`, then `MotorPolicy.java`.

**SAY:**
"`Policy` is the base class. `MotorPolicy`, `PropertyPolicy`, `LifePolicy` and `HealthPolicy` **inherit** from it, and each one **overrides** `calculatePremium()` with its own pricing rule:

| Product | Premium rule |
|---|---|
| Motor | Vehicle value × a rate that depends on vehicle type and cover type. Third Party: 2% motorcycle, 2.5% car, 3% minibus, 3.5% truck. Comprehensive: 4%, 5%, 6%, 7%. |
| Property | 2% of the coverage amount |
| Health | 4% of the coverage amount |
| Life | Depends on the customer's age: 1% up to 30, 1.5% up to 40, 2% up to 50, 3% up to 60, 4% up to 65. Only customers aged 18–65 qualify. |

In `PolicyService.createPolicy` the code simply calls `policy.calculatePremium()`. Java picks the right version at runtime, which is **runtime polymorphism**. Money is handled with `BigDecimal` and rounded half-up to two decimals, so there are no floating-point rounding errors.

**Encapsulation:** all fields are private and accessed through getters and setters."

**DO (optional):** Show this output, which I captured by running the real model classes:

```
Motor  Private Car, Comprehensive, value M250000 -> M12500.00
Motor  Private Car, Third Party,   value M250000 -> M6250.00
Property cover M500000 (2%) -> M10000.00
Health   cover M500000 (4%) -> M20000.00
  Policy ref -> MotorPolicy.calculatePremium()    = M6250.00
  Policy ref -> PropertyPolicy.calculatePremium() = M10000.00
  Policy ref -> HealthPolicy.calculatePremium()   = M20000.00
Life without age-based premium -> Life premium must be calculated using the customer's age.
```

**SAY:** "The last three lines are the same variable type, `Policy`, giving three different results. That is polymorphism."

---

## 6. Security and reliability (1 min)

**SAY:**
"Four points on security and reliability:
1. **Passwords** are hashed with **BCrypt**. At login, `AuthenticationService` loads the user and calls `BCrypt.checkpw`. Inactive accounts are refused. The password is kept in a `char[]` and wiped after use.
2. Every query uses a **PreparedStatement**, which protects against SQL injection.
3. Operations with several steps run as **transactions**: `setAutoCommit(false)`, then `commit`, or `rollback` on any error. For example, paying a claim inserts the payment and marks the claim PAID in one transaction. It also uses `SELECT … FOR UPDATE`, so two officers can't pay the same claim at the same time.
4. **SwingWorker** loads the customer, claim and payment tables in background threads, so the window doesn't freeze while it waits for the database."

---

## 7. Live demonstration (8–10 min)

### 7.1 Startup and login

**DO:** Run the project.
**EXPECT:** The splash screen shows "UbuntuSure — INSURANCE MANAGEMENT SYSTEM" and counts 0% → 100%. Then the login screen appears.

**DO:** Enter `admin` with the password `wrongpass`, then click **Sign In**.
**EXPECT:** The feedback label shows **"Invalid username or password."**

**DO:** Leave the username blank and click **Sign In**.
**EXPECT:** **"Please enter your username."**

**SAY:** "The error message doesn't say which part was wrong. That's deliberate, so an attacker can't use it to find out which usernames exist."

---

### 7.2 Insurance Officer

**DO:** Log in as `insurance.officer` / `UbuntuSure@123`.
**EXPECT:** The **INSURANCE OFFICER DASHBOARD**, "Welcome, Insurance Officer", with these cards: **Total Customers 5, Total Policies 8, Total Claims 5, Pending Claims 2**, and a Recent Customers table.

**SAY:** "These figures come live from the database through `DashboardDAO`. Pending means claims that are SUBMITTED or UNDER_REVIEW."

**a) Register a customer**
**DO:** Open **Manage Customers**, then **+ Register Customer**.
- First, type the email as `not-an-email` and save.
  **EXPECT:** **"Enter a valid email address."** (The phone number and date of birth are checked in the same way.)
- Then fill in valid details and save.
  **EXPECT:** A success message and a welcome email to the customer. If email isn't configured, the message says *"The record was saved, but the email could not be sent: Email configuration is missing…"*.
- Try to register the same National ID again.
  **EXPECT:** **"A customer with this national ID or passport number already exists."**

**b) Create a policy, with the premium calculated automatically**
**DO:** Open **Manage Policies**, then **Create Policy**. Choose **Motor**, vehicle type **Private Car**, cover **Comprehensive**, vehicle value **250000**. Click **Calculate Premium**.
**EXPECT:** **Premium M 12500.00** (5% of 250,000). Save.
**EXPECT:** A generated policy number such as `UBS-XXXXXXXX-XXX`, and a "Policy Successfully Created" email listing the coverage, premium and dates.

**SAY:** "Life cover is priced by age. Customer Thabo Molefe was born in April 1988, so he's 38 today. That puts him in the 1.5% band, and M500,000 of cover costs M7,500 a year, which matches demo policy UB-LIF-0001. A customer younger than 18 or older than 65 gets *'Life Insurance is only available to customers aged 18 to 65.'*"

**c) View policies**
**DO:** Show the policy table and filter it by type and by status.
**SAY:** "**Remove Policy** gives two choices. **Cancel Policy** marks it CANCELLED, keeps every record, and writes a line to the status history. **Delete Permanently** removes the policy and its claims. In a real insurer you'd almost always cancel rather than delete."

**d) Submit a claim**
**DO:** Open **View Claims**, then **Create Claim**. Pick Palesa Khumalo's motor policy **UB-MOT-0002**, enter the amount **8000** and a description, and submit.
**EXPECT:** A claim number `UBS-CLM-…` with status **SUBMITTED**.
**SAY:** "Claims are only accepted on an ACTIVE policy whose dates cover today. For a **Life** claim, the beneficiary name and contact must match the beneficiary registered on the policy. For policy UB-LIF-0001 that is *Naledi Molefe, +26650100991*. Anything else is rejected with *'The beneficiary details do not match…'*."

**DO:** Log out.

---

### 7.3 Claims Officer

**DO:** Log in as `claims.officer`.
**EXPECT:** The **CLAIMS OFFICER DASHBOARD** with **Total 5** (6 if you submitted a claim in 7.2), **Pending 2** (or 3), **Approved 1** and **Paid 1**.

**a) Assess a claim, and see the business rule stop a bad approval**
**DO:** Open **View Claims**, select **CLM-DEMO-0004** (motor, UNDER_REVIEW, on a policy with M180,000 of cover), and click **View Details**. Choose the decision **APPROVED**, enter **200000**, and click **Save Assessment**.
**EXPECT:** **"Approved amount cannot exceed the policy coverage limit of 180000.00."**
**DO:** Change the amount to **10000**, save, and confirm.
**EXPECT:** **"Claim successfully approved."** plus the result of the notification email. The claim status is now **APPROVED**.

**SAY:** "A rejection works the same way but requires a reason, which the database CHECK constraint also enforces. A claim can only be assessed once. A second attempt gives *'This claim has already been assessed.'*"

**b) Process a payment**
**DO:** Open **Process Payments**. The table lists only approved claims that haven't been paid, including **CLM-DEMO-0001** (approved at M40,000). Select it and click **PROCESS PAYMENT**.
**EXPECT:** A payment reference such as `UBS-PAY-XXXXXXXXXXXX` for **M40,000.00**. The claim moves to **PAID** and disappears from the list.
**SAY:** "The payment amount is the approved amount from the assessment, not a number the officer types in, so nobody can pay out more than was approved."

**DO:** Log out.

---

### 7.4 Administrator

**DO:** Log in as `admin`.
**EXPECT:** The **Administrator Dashboard** with totals for customers, policies and claims. The sidebar has User Management, Customers, Insurance Policies, Claims and Reports.

**a) User management**
**DO:** Open **User Management**. Add a user (choose a role and set a password, which is stored as a BCrypt hash). Then select that user and **deactivate** them.
**DO:** Log out and try to log in as that user.
**EXPECT:** **"Invalid username or password."** A deactivated account can't sign in, even with the correct password.

**b) Reports and CSV export**
**DO:** Open **Reports**. Click **Customer Report**, then **Policy Report**, **Claims Report** and **Payment Report**. Set a date range and click **Generate Report**.
**EXPECT:** The table fills with the selected report. For example, the Payments report shows `PAY-DEMO-0001 | CLM-DEMO-0003 | 2026-10-03 | 20000.00 | COMPLETED`, plus the payment you just made.
**DO:** Click **Export CSV** and save it as `payments_report.csv`. Open the file in Excel.
**EXPECT:** The same columns and rows as on screen.

**c) The audit trail (optional, in Workbench)**
```sql
SELECT * FROM CLAIM_STATUS_HISTORY ORDER BY changed_at DESC;
SELECT notification_type, recipient_email, delivery_status FROM EMAIL_NOTIFICATION;
```
**SAY:** "Every status change and every email attempt is logged, including failures with the reason, so the company can always see who did what and when."

---

## 8. Limitations and future work (1 min)

**SAY:**
"This is an academic system, so a few things are simplified:
- Payments are recorded in the database. There's no real bank integration.
- Email depends on an external SMTP account being configured.
- `Policy` currently holds the fields for all four products. With more time I would move each product's fields into its own subclass.
- Next steps would be a customer self-service portal, document uploads for claims, and automatic expiry of policies whose end date has passed."

---

## 9. Conclusion (30 sec)

**SAY:**
"To summarise, UbuntuSure covers the full insurance lifecycle: register a customer, sell a policy with the correct premium, submit a claim, assess it against the policy limits, and pay it out, with role-based access, hashed passwords, transactions and a complete audit trail throughout.

Thank you. I'm happy to take questions."

---

## Appendix A: likely questions and answers

| Question | Answer |
|---|---|
| Where is polymorphism? | `PolicyService.createPolicy` calls `policy.calculatePremium()`, and the subclass version runs. |
| How do you prevent SQL injection? | Every query uses a `PreparedStatement` with `?` parameters. |
| Why BCrypt and not SHA-256? | BCrypt is deliberately slow and salted, so brute-force and rainbow-table attacks are impractical. |
| What if two officers pay the same claim? | `SELECT … FOR UPDATE` locks the row, and the UNIQUE constraint on `CLAIM_PAYMENT.claim_ID` blocks a second payment. |
| What happens if the email fails? | The record is still saved. The notification is logged as FAILED with the error, and the user is told. |
| Why SwingWorker? | Database calls run off the Event Dispatch Thread, so the interface stays responsive. |
| How is role-based access done? | After login, `LoginFrame` routes by `role_ID`: 3 opens the Admin dashboard, 2 the Claims Officer dashboard and 1 the Insurance Officer dashboard. Each dashboard only offers its role's functions. |
| How does the marker set up the database? | They don't have to. The app creates it from the bundled script on first run. |

## Appendix B: demo data reference (from the submission script)

| Claim | Policy | Amount | Status | Use it to show |
|---|---|---|---|---|
| CLM-DEMO-0001 | UB-MOT-0001 (Thabo, Toyota Corolla) | 45,000 (approved 40,000) | APPROVED | Process a payment |
| CLM-DEMO-0002 | UB-PRO-0001 (Palesa) | 30,000 | REJECTED | A rejection with a reason |
| CLM-DEMO-0003 | UB-HLT-0001 (Neo) | 25,000 (paid 20,000) | PAID | Already paid |
| CLM-DEMO-0004 | UB-MOT-0002 (Palesa, cover 180,000) | 12,000 | UNDER_REVIEW | The coverage-limit rule |
| CLM-DEMO-0005 | UB-LIF-0001 (Thabo, cover 500,000) | 60,000 | SUBMITTED | Life claims must be approved at the full cover of 500,000 |
