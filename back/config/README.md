# Backend configuration

Role permissions are defined in Java by `RolePermissions` under `back\src\auth`; there are no external role-permission files. Application startup loads the Java permission catalog and verifies that every role has a grant and Admin has the complete permission catalog.

Members manage appointments, coordination tasks, civil-registry records, internal service requests, documents, and Citizen submissions, including reviewing Citizen-submitted reports. Admin has a separate Dashboard, account management, membership-application review, Agency Directory, document review, Activity Log, and admin settings. Citizens can submit and track their own public-service requests and submit reports. Applicants can only view or cancel their own membership application through Applications. The Barangays directory is available to Members.

Local role permissions govern this prototype's access checks and do not replace a server-side identity provider.
