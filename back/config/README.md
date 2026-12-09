# Backend configuration

Role permissions are defined in Java by `RolePermissions` under `back\src\auth`; there are no external role-permission files. Application startup loads the Java permission catalog and verifies that every role has a grant and Admin has the complete permission catalog. Member handles the operational workspace and Citizen-submitted public requests and reports; Admin reviews membership applications; Citizens submit and track their own public requests and submit reports; Applicants can only view or cancel their own membership application.

Local role permissions govern this prototype's access checks and do not replace a server-side identity provider.
