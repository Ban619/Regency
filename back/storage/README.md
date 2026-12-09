# Storage

`admin\accounts.db` stores Admin credentials, `member\accounts.db` stores Member credentials, and `applicant\accounts.db` stores temporary Applicant credentials. Each record contains a username, role, password-hash parameters, random salt, and PBKDF2-HMAC-SHA256 password hash; plaintext passwords are never saved. Stores use OS-level permissions restricted to the current user where POSIX file permissions are supported. On startup, the app migrates older combined or role-split account files into these role-specific stores. `admin\account-controls.db` persists account deactivation and required-password-change flags.

Role permissions are defined in Java by `back\src\auth\RolePermissions.java`, separately from these credential files. Admin accounts manage accounts and settings, review membership applications, and access the Agency Directory, documents, and Activity Log. Member accounts own the operational workspace and receive/process Citizen submissions.

`admin-settings.properties` persists Admin workflow settings, including audit retention, rejection-note requirements, Applicant cancellation, and in-app decision notifications. `activity-log.db` persists Admin and Member activity events; the configured retention period removes older events. Both files are local and unencrypted.

`guest-requests.db` stores public-service request submissions and status history so tracking works after restarting the app. It is local and unencrypted; each random tracking code grants access to the matching request. Do not place real personal or sensitive data in this directory.

`membership-applications.db` stores applicant details and membership decisions. Uploaded resumes are copied to `membership-applications\resumes` using generated filenames; accepted types are PDF, DOC, and DOCX up to 5 MB. Successful submissions create a temporary Applicant login and show its generated password once; the password is not persisted. Applicants can cancel their application, which also deletes its resume and temporary account. Approved applications receive a one-time activation code, but this prototype has no email integration, so Admin must provide the code to the applicant. Activation converts the Applicant account into a Member account. Application details and resumes are stored locally without encryption; avoid using real sensitive identity data in this prototype.

`public-reports.db` stores reports submitted by Citizen sessions and their Member review history. Reports may include contact information; the local store is unencrypted. Members review and process these reports; Admin does not have access to that queue in the application.

`documents\documents.db` stores document metadata and review status; uploaded PDF, PNG, JPG, and JPEG files (up to 25 MB) are copied to `documents\attachments` with generated filenames. The document directory and attachments use current-user POSIX permissions where supported. Document metadata and files are stored locally without encryption.

Most other portal records and workflow changes, including tasks, appointments, internal service requests, and civil-registry records, remain in memory and reset when the application closes. Do not manually edit these stores or place plaintext passwords, secrets, or real personal data in this directory.
