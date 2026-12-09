# Storage

`admin\accounts.db` stores Admin credentials, `member\accounts.db` stores Member credentials, and `applicant\accounts.db` stores temporary Applicant credentials. Each record contains a username, role, password-hash parameters, random salt, and PBKDF2-HMAC-SHA256 password hash; plaintext passwords are never saved. Stores use OS-level permissions restricted to the current user where POSIX file permissions are supported. On startup, the app migrates older combined or role-split account files into these role-specific stores.

The current account stores contain one Admin account and three Member accounts; no Applicant account store is present until a Citizen submits a membership application. Role permissions are defined in Java by `back\src\auth\RolePermissions.java`, separately from these credential files. Admin accounts review membership applications. Member accounts own the operational workspace and receive/process Citizen submissions.

`guest-requests.db` stores public-service request submissions and status history so tracking works after restarting the app. It is local and unencrypted; each random tracking code grants access to the matching request. Do not place real personal or sensitive data in this directory.

`membership-applications.db` stores applicant details and membership decisions. Uploaded resumes are copied to `membership-applications\resumes` using generated filenames; accepted types are PDF, DOC, and DOCX up to 5 MB. Successful submissions create a temporary Applicant login and show its generated password once; the password is not persisted. Applicants can cancel their application, which also deletes its resume and temporary account. Approved applications receive a one-time activation code, but this prototype has no email integration, so Admin must provide the code to the applicant. Activation converts the Applicant account into a Member account. Application details and resumes are stored locally without encryption; avoid using real sensitive identity data in this prototype.

`public-reports.db` stores reports submitted by Citizen sessions and their Member review history. Reports may include contact information; the local store is unencrypted. Members review and process these reports; Admin does not have access to that queue in the application.

Most other portal records and workflow changes remain in memory and reset when the application closes. Do not manually edit these stores or place plaintext passwords, secrets, or real personal data in this directory.
