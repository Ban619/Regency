# NICA Government Agency

A desktop coordination-portal prototype built with Java Swing and AWT. The interface includes an overview dashboard, appointment scheduler, report register, shared task tracker, Cagayan de Oro barangay directory, synthetic civil registry, service-request queue, document-review checklist, clearance-draft preview, and transaction activity viewer.

The offline assistant matches questions against the current sample reports, coordination actions, and partner-agency data. It can summarize matching records and answer supported counts and status questions; it does not use a language model, access the internet, or answer general-knowledge questions.

## Role-based access

Role permissions are defined in Java by `RolePermissions` under `back\src\auth`. Permissions are applied to page navigation, action controls, data reads, and data mutations. Members own the operational workspace (Overview, appointments, task coordination, Barangays, civil registry, internal service queue, document review, and public-submission processing). The Barangays directory is available to both Members and Admins. Citizens can submit public-service requests and track their own requests by tracking code. Members receive/process public-service requests and review Citizen-submitted reports. Admins have a Dashboard, account management, Barangays, application review, document review, searchable activity log, and admin settings. Temporary Applicant accounts use the same Applications page to view and cancel only their associated membership application. The assistant is available only to Admin and Member.

## Accounts

The app opens on a login screen with account setup and Citizen access. The first account created in an empty store becomes the initial Admin. A citizen membership application creates a temporary Applicant account; its generated username and password are shown once after successful submission. Applicants can sign in to monitor the application and cancel it when the Admin policy allows; cancellation removes the application, resume, and temporary account. After Admin approval, an Applicant uses the application reference, email, and one-time activation code to create a Member account; activation converts the temporary account and removes its Applicant role. Applications include contact, education, experience, skills, a statement, and a resume upload (PDF/DOC/DOCX up to 5 MB); only Admin can review them or open uploaded resumes. Admin account recovery can generate a random temporary password or set a custom temporary password; either reset invalidates the previous password and requires the member to choose a new password before portal access. Accounts can be deactivated/reactivated; the last active Admin and the currently signed-in Admin cannot be deactivated. Admin workflow settings include rejection-note requirements, Applicant cancellation, in-app rejection confirmations, and audit retention. Citizen reports are stored at `back\storage\public-reports.db`; this local file is unencrypted, so do not include sensitive information. Usernames must be 3–32 letters, numbers, dots, underscores, or hyphens; passwords must be 3–128 characters. Citizen access does not create an account. Roles cannot be selected or changed from the workspace UI. Member, Admin, and temporary Applicant hashes are stored under `back\storage\member`, `back\storage\admin`, and `back\storage\applicant`; stores use salted PBKDF2-HMAC-SHA256 hashes, never plaintext passwords, and are restricted to the current OS user where POSIX file permissions are supported. Membership application details, resumes, and audit history persist locally under `back\storage` without encryption; avoid entering real sensitive data. Public-service requests are stored locally at `back\storage\guest-requests.db`.

This local desktop app does not have a server-side identity provider. Anyone with access to the machine and account store can modify local files, so the app is not suitable for protecting real or sensitive records.

## Code organization

- Swing/AWT interface code and the application entry point are under `front\src`.
- Business services, domain models, shared in-memory data, and persistence code are under `back\src`.
- Java role configuration is under `back\src`; account/application/request/report data are under `back\storage`.
- Frontend screen files use short `_ui.java` names (for example, `Documents\Review\dc_ui.java`, `Records\guestRequests\gm_ui.java`, and `Applicants\aa_ui.java`); each public screen class uses the matching name.
- UI and backend Java sources use the default package and are compiled together; this keeps existing class references intact while separating files by responsibility.
- `Portal.java` compiles Java files recursively from both `front\src` and `back\src` into `build\classes`, then starts the desktop application. `bin` is not used by the current launcher.
- Java regression tests and their preserved local data are under `tests`; generated compiler outputs stay under the ignored `build` directory.

## Requirements

- Java 17 or newer

## Run

Open PowerShell in this project folder and run:

```powershell
java Portal.java
```

The launcher compiles Java files under `front\src` and `back\src` into `build\classes` and starts the Swing app. A JDK 17 or newer is required; the project has no external library dependencies. To compile without opening the desktop window, run `java Portal.java --compile-only`.

## Tests

From the project folder, compile the application and run all Java regression tests with:

```powershell
.\tests\run-tests.ps1
```

The test runner compiles the application and all Java regression tests, then runs the UI, persistence, workflow, and access-control checks in headless mode. Test classes and temporary account stores are created in a unique system temporary directory and removed when the runner exits. Existing test fixtures and local application data are preserved.

## Demo data

The application is a demo environment using synthetic operational records, identified in the application bar. The Overview, Reports, Appointments, Task, Civil Registry, Service Requests, Request review, and Documents areas are populated with demo records; the agency directory, citizen, appointment, task, internal service-request, and internal report datasets each start with 100 varied, linked demo records. Persisted public-report, public-service-request, and document stores refresh their synthetic entries on each startup to provide 100 demo records while preserving user-submitted records; demo content is labeled and is not from real citizens. Demo task changes and other in-memory operational records reset when the application closes. Account credentials, user-submitted records, admin settings, and the activity log persist locally. Request tracking codes are bearer references: anyone with a code can view that request, so do not share one publicly. Request data is stored locally without encryption. Data accessors return read-only list snapshots; record creation and workflow changes go through data operations that validate fields and allowed transitions. The document checklist is not identity or document verification and its generated preview is not an official clearance or certificate. This demo does not provide production-grade identity management, encrypted server-side storage, legal approval, or a connection to agency systems. Do not enter real personal, confidential, or sensitive information.

The Barangays page lists Cagayan de Oro City's 80 barangays (40 numbered and 40 named), based on the [Philippine Statistics Authority Philippine Standard Geographic Code](https://psa.gov.ph/classification/psgc/barangays/1030500000). Use the search field to find a barangay by name.
