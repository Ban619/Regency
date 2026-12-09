import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class PortalData {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private final List<Report> reports = new ArrayList<>();
    private final List<CoordinationTask> tasks = new ArrayList<>();
    private final List<AuditEvent> auditEvents = new ArrayList<>();
    private final List<Appointment> appointments = new ArrayList<>();
    private final List<CitizenRecord> citizenRecords = new ArrayList<>();
    private final List<ServiceRequest> serviceRequests = new ArrayList<>();
    private final List<String> barangays = CdoBarangays.all();
    private final RbacService accessControl;
    private final AdminSettingsService adminSettings;
    private final AuditLogService auditLog;
    private final String currentUsername;
    private final List<Agency> agencies = new ArrayList<>(List.of(
            new Agency("National Disaster Risk Reduction Council", "Emergency Management",
                    "coordination@ndrrc.example", "CONNECTED", "DR"),
            new Agency("Department of Health", "Public Health",
                    "interagency@doh.example", "CONNECTED", "DH"),
            new Agency("Department of Social Welfare and Development", "Humanitarian Response",
                    "response@dswd.example", "CONNECTED", "SW"),
            new Agency("Philippine Coast Guard", "Maritime Safety",
                    "operations@coastguard.example", "STANDBY", "CG"),
            new Agency("Office of Civil Defense", "Civil Protection",
                    "liaison@ocd.example", "CONNECTED", "CD"),
            new Agency("Department of Foreign Affairs", "External Coordination",
                    "coordination@dfa.example", "CONNECTED", "FA"),
            new Agency("Department of the Interior and Local Government", "Local Government Coordination",
                    "coordination@dilg.example", "CONNECTED", "IL"),
            new Agency("Department of Public Works and Highways", "Infrastructure and Access",
                    "response@dpwh.example", "CONNECTED", "PW"),
            new Agency("Department of Science and Technology - PAGASA", "Weather and Climate",
                    "forecast@pagasa.example", "CONNECTED", "PG"),
            new Agency("Department of Education", "Education and School Safety",
                    "coordination@deped.example", "STANDBY", "ED"),
            new Agency("Department of Environment and Natural Resources", "Environment and Natural Resources",
                    "response@denr.example", "CONNECTED", "EN"),
            new Agency("Department of Agriculture", "Agriculture and Food Security",
                    "coordination@da.example", "STANDBY", "AG"),
            new Agency("Department of Transportation", "Transport and Mobility",
                    "operations@dotr.example", "CONNECTED", "TR"),
            new Agency("Department of Information and Communications Technology", "Communications and Connectivity",
                    "coordination@dict.example", "CONNECTED", "IC"),
            new Agency("Philippine National Police", "Public Safety",
                    "liaison@pnp.example", "CONNECTED", "PN"),
            new Agency("Bureau of Fire Protection", "Fire and Rescue",
                    "response@bfp.example", "STANDBY", "FP"),
            new Agency("Department of National Defense", "National Defense and Response",
                    "coordination@dnd.example", "CONNECTED", "ND"),
            new Agency("Philippine Red Cross", "Humanitarian Assistance",
                    "response@redcross.example", "CONNECTED", "RC"),
            new Agency("Metropolitan Manila Development Authority", "Metro Manila Coordination",
                    "operations@mmda.example", "STANDBY", "MM"),
            new Agency("Department of Finance", "Public Finance Coordination",
                    "coordination@dof.example", "CONNECTED", "DF"),
            new Agency("Department of Justice", "Legal Coordination",
                    "liaison@doj.example", "STANDBY", "DJ"),
            new Agency("Department of Energy", "Energy Continuity",
                    "response@doe.example", "CONNECTED", "DE"),
            new Agency("Department of Tourism", "Tourism and Visitor Assistance",
                    "coordination@tourism.example", "STANDBY", "DT"),
            new Agency("Department of Labor and Employment", "Worker Assistance",
                    "response@dole.example", "CONNECTED", "DL"),
            new Agency("Department of Trade and Industry", "Business Continuity",
                    "coordination@dti.example", "CONNECTED", "DI"),
            new Agency("Commission on Higher Education", "Higher Education Coordination",
                    "liaison@ched.example", "STANDBY", "HE"),
            new Agency("Technical Education and Skills Development Authority", "Skills and Workforce",
                    "coordination@tesda.example", "CONNECTED", "TS"),
            new Agency("National Commission on Indigenous Peoples", "Indigenous Community Coordination",
                    "liaison@indigenous.example", "STANDBY", "IP"),
            new Agency("Philippine Commission on Women", "Gender and Inclusion",
                    "coordination@women.example", "CONNECTED", "CW"),
            new Agency("National Economic and Development Authority", "Development Planning",
                    "coordination@planning.example", "CONNECTED", "EP"),
            new Agency("Philippine Statistics Authority", "Statistics and Population Data",
                    "liaison@statistics.example", "STANDBY", "PS"),
            new Agency("National Privacy Commission", "Data Privacy Coordination",
                    "privacy@npc.example", "CONNECTED", "PC"),
            new Agency("Office of the Ombudsman", "Public Accountability",
                    "liaison@ombudsman.example", "STANDBY", "OM"),
            new Agency("Commission on Human Rights", "Human Rights Protection",
                    "coordination@chr.example", "CONNECTED", "HR"),
            new Agency("National Housing Authority", "Housing and Resettlement",
                    "response@housing.example", "STANDBY", "NH"),
            new Agency("National Electrification Administration", "Electricity Service Coordination",
                    "operations@nea.example", "CONNECTED", "NE"),
            new Agency("Manila Waterworks and Sewerage System", "Water and Sanitation",
                    "response@water.example", "CONNECTED", "WS"),
            new Agency("Philippine Institute of Volcanology and Seismology", "Volcano, Earthquake and Tsunami Monitoring",
                    "alerts@volcanology.example", "STANDBY", "PV"),
            new Agency("International Organization for Migration - Philippines", "Migration and Displacement",
                    "coordination@iom.example", "CONNECTED", "IM"),
            new Agency("United Nations High Commissioner for Refugees - Philippines",
                    "Refugee Protection and Assistance", "response@unhcr.example", "STANDBY", "UR"),
            new Agency("World Health Organization - Philippines", "International Public Health",
                    "coordination@who.example", "CONNECTED", "WH"),
            new Agency("United Nations Children's Fund - Philippines", "Child Protection and Humanitarian Aid",
                    "response@unicef.example", "STANDBY", "UC"),
            new Agency("World Food Programme - Philippines", "Food Assistance and Logistics",
                    "coordination@wfp.example", "CONNECTED", "WF")));

    public PortalData(RbacService accessControl) {
        this(accessControl, null, null, "");
    }

    public PortalData(RbacService accessControl, AdminSettingsService adminSettings) {
        this(accessControl, adminSettings, null, "");
    }

    public PortalData(RbacService accessControl, AdminSettingsService adminSettings,
            AuditLogService auditLog, String currentUsername) {
        this.accessControl = accessControl;
        this.adminSettings = adminSettings;
        this.auditLog = auditLog;
        this.currentUsername = currentUsername == null ? "" : currentUsername.trim();
        reports.add(new Report("RPT-2408", "Regional weather disruption update", "OCD - Region IV-A",
                "Situation Update", "HIGH", "Today, 09:42",
                "Regional partners report localized flooding and transport delays after sustained rainfall. " +
                        "Agencies are coordinating public advisories and resource availability."));
        reports.add(new Report("RPT-2407", "Inter-agency health response status", "Department of Health",
                "Coordination", "MEDIUM", "Today, 08:15",
                "Health offices shared current response capacity and requested updated points of contact " +
                        "for the next coordination call."));
        reports.add(new Report("RPT-2406", "Coastal community assistance request", "DSWD Field Office",
                "Resource Request", "HIGH", "Yesterday, 16:30",
                "A partner office requested a consolidated view of available relief supplies and delivery " +
                        "windows for affected coastal communities."));
        reports.add(new Report("RPT-2405", "Weekly partner coordination notes", "NICA Coordination Desk",
                "Meeting Notes", "LOW", "Yesterday, 11:05",
                "Working group leads reviewed open actions, confirmed next week's meeting schedule, and " +
                        "identified items requiring agency follow-up."));
        reports.add(new Report("RPT-2404", "Public information alignment", "Department of Foreign Affairs",
                "Coordination", "MEDIUM", "10 Nov 2026, 14:20",
                "Partner communications teams are aligning public-facing information and escalation contacts."));
        reports.add(new Report("RPT-2403", "River monitoring and flood readiness", "PAGASA - Hydrology Desk",
                "Situation Update", "HIGH", "10 Nov 2026, 10:10",
                "Sample monitoring notes identify communities for routine readiness checks. Local focal points " +
                        "are asked to confirm public advisory channels and report any access constraints."));
        reports.add(new Report("RPT-2402", "Relief inventory coordination summary", "Philippine Red Cross",
                "Resource Request", "MEDIUM", "09 Nov 2026, 15:40",
                "Partner organizations are comparing sample relief inventory totals and delivery windows " +
                        "to reduce duplicate dispatches in the exercise."));
        reports.add(new Report("RPT-2401", "School facility readiness checklist", "Department of Education",
                "Situation Update", "LOW", "09 Nov 2026, 11:25",
                "Education partners shared a fictional checklist covering facility access, contact-tree " +
                        "confirmation, and continuity planning."));
        reports.add(new Report("RPT-2400", "Transport access and route status", "Department of Transportation",
                "Coordination", "MEDIUM", "08 Nov 2026, 16:05",
                "The exercise coordination desk is collecting route status updates and requests partners " +
                        "to flag planned service interruptions."));
        reports.add(new Report("RPT-2399", "Community health capacity snapshot", "Department of Health",
                "Situation Update", "HIGH", "08 Nov 2026, 09:30",
                "Fictional partner updates summarize available response capacity and identify details that " +
                        "should be confirmed during the next coordination briefing."));
        reports.add(new Report("RPT-2398", "Partner meeting actions and decisions", "NICA Coordination Desk",
                "Meeting Notes", "LOW", "07 Nov 2026, 14:15",
                "Working group leads reviewed open exercise actions, assigned follow-ups, and confirmed " +
                        "the next partner check-in."));
        tasks.add(new CoordinationTask("Confirm regional focal points", "OCD - Region IV-A",
                "Today, 14:00", "IN PROGRESS", accessControl));
        tasks.add(new CoordinationTask("Consolidate relief availability", "DSWD Field Office",
                "Today, 16:30", "OPEN", accessControl));
        tasks.add(new CoordinationTask("Share updated health capacity brief", "Department of Health",
                "12 Nov 2026", "OPEN", accessControl));
        tasks.add(new CoordinationTask("Confirm flood advisory distribution list", "PAGASA - Hydrology Desk",
                "13 Nov 2026", "OPEN", accessControl));
        tasks.add(new CoordinationTask("Review sample relief delivery schedule", "Philippine Red Cross",
                "13 Nov 2026", "IN PROGRESS", accessControl));
        tasks.add(new CoordinationTask("Share school-facility readiness summary", "Department of Education",
                "14 Nov 2026", "OPEN", accessControl));
        tasks.add(new CoordinationTask("Validate exercise transport route updates", "Department of Transportation",
                "14 Nov 2026", "OPEN", accessControl));
        tasks.add(new CoordinationTask("Circulate partner meeting action notes", "NICA Coordination Desk",
                "15 Nov 2026", "COMPLETE", accessControl));
        tasks.add(new CoordinationTask("Confirm community health briefing attendees", "Department of Health",
                "15 Nov 2026", "OPEN", accessControl));
        auditEvents.add(new AuditEvent("Today, 09:42", "G. 8", "Viewed report", "RPT-2408"));
        auditEvents.add(new AuditEvent("Today, 09:18", "A. Reyes", "Updated action item", "Confirm regional focal points"));
        auditEvents.add(new AuditEvent("Today, 08:15", "G. 8", "Added report", "RPT-2407"));
        auditEvents.add(new AuditEvent("Yesterday, 16:30", "J. Cruz", "Added report", "RPT-2406"));
        auditEvents.add(new AuditEvent("Yesterday, 15:10", "G. 8", "Viewed report", "RPT-2405"));
        auditEvents.add(new AuditEvent("Yesterday, 13:45", "A. Reyes", "Updated agency contact", "Department of Health"));
        auditEvents.add(new AuditEvent("10 Nov 2026, 14:20", "G. 8", "Added report", "RPT-2404"));
        auditEvents.add(new AuditEvent("10 Nov 2026, 11:35", "J. Cruz", "Shared coordination note", "Weekly partner meeting"));
        auditEvents.add(new AuditEvent("10 Nov 2026, 09:05", "A. Reyes", "Viewed agency directory", "43 participating agencies"));
        auditEvents.add(new AuditEvent("09 Nov 2026, 16:40", "G. 8", "Updated service ticket", "SR-2002 / IN PROGRESS"));
        auditEvents.add(new AuditEvent("09 Nov 2026, 15:10", "J. Cruz", "Booked appointment", "APT-1001 / SAMPLE-1001"));
        auditEvents.add(new AuditEvent("09 Nov 2026, 13:20", "A. Reyes", "Reviewed sample document checklist", "SAMPLE-1002"));
        auditEvents.add(new AuditEvent("09 Nov 2026, 11:25", "G. 8", "Added report", "RPT-2401"));
        auditEvents.add(new AuditEvent("08 Nov 2026, 16:05", "J. Cruz", "Added report", "RPT-2400"));
        auditEvents.add(new AuditEvent("08 Nov 2026, 14:30", "A. Reyes", "Completed coordination action", "Weekly partner action notes"));
        auditEvents.add(new AuditEvent("07 Nov 2026, 14:15", "G. 8", "Added meeting notes", "RPT-2398"));
        citizenRecords.add(new CitizenRecord("SAMPLE-1001", "Alex Sample", "Birth record",
                "12 Mar 2020", "VERIFIED (SAMPLE)"));
        citizenRecords.add(new CitizenRecord("SAMPLE-1002", "Jordan Example", "Marriage record",
                "08 Jul 2018", "UNDER REVIEW (SAMPLE)"));
        citizenRecords.add(new CitizenRecord("SAMPLE-1003", "Casey Placeholder", "Birth record",
                "21 Nov 2016", "VERIFIED (SAMPLE)"));
        citizenRecords.add(new CitizenRecord("SAMPLE-1004", "Riley Example", "Marriage record",
                "03 Feb 2019", "NEW (SAMPLE)"));
        citizenRecords.add(new CitizenRecord("SAMPLE-1005", "Taylor Fiction", "Birth record",
                "17 Aug 2017", "UNDER REVIEW (SAMPLE)"));
        citizenRecords.add(new CitizenRecord("SAMPLE-1006", "Morgan Sample", "Death record",
                "29 May 2021", "VERIFIED (SAMPLE)"));
        citizenRecords.add(new CitizenRecord("SAMPLE-1007", "Avery Placeholder", "Marriage record",
                "11 Dec 2015", "NEW (SAMPLE)"));
        citizenRecords.add(new CitizenRecord("SAMPLE-1008", "Quinn Example", "Birth record",
                "06 Apr 2022", "UNDER REVIEW (SAMPLE)"));
        citizenRecords.add(new CitizenRecord("SAMPLE-1009", "Jamie Fiction", "Other registry record",
                "22 Sep 2014", "VERIFIED (SAMPLE)"));
        appointments.add(new Appointment("APT-1001", "SAMPLE-1001", "Birth record inquiry",
                "12 Nov 2026, 09:00", "BOOKED", accessControl));
        appointments.add(new Appointment("APT-1002", "SAMPLE-1002", "Marriage record inquiry",
                "12 Nov 2026, 10:00", "BOOKED", accessControl));
        appointments.add(new Appointment("APT-1003", "SAMPLE-1004", "Certified copy request",
                "12 Nov 2026, 13:00", "BOOKED", accessControl));
        appointments.add(new Appointment("APT-1004", "SAMPLE-1005", "Record correction inquiry",
                "13 Nov 2026, 09:00", "BOOKED", accessControl));
        appointments.add(new Appointment("APT-1005", "SAMPLE-1003", "General registry consultation",
                "13 Nov 2026, 11:00", "CANCELLED", accessControl));
        serviceRequests.add(new ServiceRequest("SR-2001", "SAMPLE-1002", "Certified copy request",
                "Requests a certified copy of a civil registry record and asks about collection requirements.",
                "NORMAL", "OPEN", accessControl));
        serviceRequests.add(new ServiceRequest("SR-2002", "SAMPLE-1001", "Record correction inquiry",
                "Reports a spelling error in a civil registry entry and asks which supporting documents are needed.",
                "HIGH", "IN PROGRESS", accessControl));
        serviceRequests.add(new ServiceRequest("SR-2003", "SAMPLE-1004", "Appointment assistance",
                "Needs help confirming the date and time for an upcoming registry-service appointment.",
                "NORMAL", "OPEN", accessControl));
        serviceRequests.add(new ServiceRequest("SR-2004", "SAMPLE-1005", "Document verification inquiry",
                "Asks whether the submitted supporting document meets the requirements for the requested service.",
                "HIGH", "IN PROGRESS",
                accessControl));
        serviceRequests.add(new ServiceRequest("SR-2005", "SAMPLE-1003", "Certified copy request",
                "Requests a certified copy and asks about pickup instructions after processing.",
                "NORMAL", "RESOLVED", accessControl));
        serviceRequests.add(new ServiceRequest("SR-2006", "SAMPLE-1006", "General registry question",
                "Asks which documents to bring and how long a registry request typically takes.",
                "NORMAL", "OPEN",
                accessControl));
        serviceRequests.add(new ServiceRequest("SR-2007", "SAMPLE-1007", "Record correction inquiry",
                "Requests guidance on correcting a registry entry and the documents needed to support the change.",
                "HIGH", "OPEN", accessControl));
        serviceRequests.add(new ServiceRequest("SR-2008", "SAMPLE-1008", "Appointment assistance",
                "Requests help finding an available appointment time for registry services.",
                "NORMAL", "RESOLVED", accessControl));
        SampleDataSeeder.seedAdditional(agencies, reports, tasks, auditEvents,
                citizenRecords, appointments, serviceRequests, accessControl);
        pruneAuditEvents();
    }

    public List<Report> reports() {
        accessControl.requirePermission(Permission.VIEW_REPORTS);
        return List.copyOf(reports);
    }

    public List<CoordinationTask> tasks() {
        accessControl.requirePermission(Permission.VIEW_TASKS);
        return List.copyOf(tasks);
    }

    public List<CoordinationTask> overviewTasks() {
        accessControl.requirePermission(Permission.VIEW_TASK_SUMMARY);
        return tasks.stream().filter(task -> !task.isComplete()).limit(3).toList();
    }

    public List<AuditEvent> auditEvents() {
        accessControl.requirePermission(Permission.VIEW_ACTIVITY_LOG);
        if (auditLog == null) {
            return List.copyOf(auditEvents);
        }
        List<AuditEvent> events = new ArrayList<>(auditLog.events());
        events.addAll(auditEvents);
        return List.copyOf(events);
    }

    public List<AuditEvent> overviewAuditEvents() {
        accessControl.requirePermission(Permission.VIEW_ACTIVITY_PREVIEW);
        return auditEvents.stream().limit(10).toList();
    }

    public List<Agency> agencies() {
        accessControl.requirePermission(Permission.VIEW_AGENCIES);
        return List.copyOf(agencies);
    }

    public List<String> barangays() {
        accessControl.requirePermission(Permission.VIEW_BARANGAYS);
        return barangays;
    }

    public List<Appointment> appointments() {
        accessControl.requirePermission(Permission.VIEW_APPOINTMENTS);
        return List.copyOf(appointments);
    }

    public List<CitizenRecord> citizenRecords() {
        accessControl.requirePermission(Permission.VIEW_CITIZENS);
        return List.copyOf(citizenRecords);
    }

    public List<ServiceRequest> serviceRequests() {
        accessControl.requirePermission(Permission.VIEW_SERVICE_REQUESTS);
        return List.copyOf(serviceRequests);
    }

    public int openTaskCount() {
        requireAnyPermission(Permission.VIEW_TASKS, Permission.VIEW_TASK_SUMMARY);
        return (int) tasks.stream().filter(task -> !task.isComplete()).count();
    }

    public int connectedAgencyCount() {
        requireAnyPermission(Permission.VIEW_OVERVIEW, Permission.VIEW_AGENCIES);
        return (int) agencies.stream().filter(agency -> agency.status().equals("CONNECTED")).count();
    }

    public void recordReportViewed(String reportId) {
        accessControl.requirePermission(Permission.VIEW_REPORTS);
        addAudit("Viewed report", reportId);
    }

    public void recordAdminAction(String action, String detail) {
        accessControl.requirePermission(Permission.VIEW_ACTIVITY_LOG);
        addAudit(action, detail);
    }

    public void recordAdminAction(String action, String detail, String administrator) {
        accessControl.requirePermission(Permission.VIEW_ACTIVITY_LOG);
        requireText(administrator, "Administrator");
        appendAudit(new AuditEvent(LocalDateTime.now().format(DATE_TIME),
                administrator.trim(), action, detail));
    }

    private void addAudit(String action, String detail) {
        String actor = currentUsername.isBlank()
                ? accessControl.currentRole().displayName() : currentUsername;
        appendAudit(new AuditEvent(LocalDateTime.now().format(DATE_TIME), actor, action, detail));
    }

    private void appendAudit(AuditEvent event) {
        if (auditLog != null) {
            auditLog.append(event);
            return;
        }
        auditEvents.add(0, event);
        pruneAuditEvents();
    }

    private void pruneAuditEvents() {
        if (adminSettings != null) {
            int retentionDays = adminSettings.settingsForWorkflow().auditRetentionDays();
            if (retentionDays > 0) {
                LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
                auditEvents.removeIf(event -> {
                    try {
                        return LocalDateTime.parse(event.time(), DATE_TIME).isBefore(cutoff);
                    } catch (java.time.DateTimeException exception) {
                        return false;
                    }
                });
            }
        }
    }

    public Report createReport(String title, String source, String category,
                               String priority, String summary) {
        accessControl.requirePermission(Permission.CREATE_REPORTS);
        requireText(title, "Report title");
        requireText(source, "Report source");
        requireText(category, "Report category");
        requireText(priority, "Report priority");
        requireText(summary, "Report summary");
        int nextId = nextSequence(reports.stream().map(Report::id).toList(), "RPT-", 2409);
        String id = "RPT-" + nextId;
        Report report = new Report(id, title, source, category, priority,
                LocalDateTime.now().format(DATE_TIME), summary);
        reports.add(0, report);
        addAudit("Added report", id);
        return report;
    }

    public Appointment bookAppointment(String citizenId, String service, String slot) {
        accessControl.requirePermission(Permission.BOOK_APPOINTMENTS);
        requireCitizen(citizenId);
        requireText(service, "Appointment service");
        requireText(slot, "Appointment slot");
        boolean slotTaken = appointments.stream()
                .anyMatch(appointment -> !appointment.isCancelled() && appointment.slot().equals(slot));
        if (slotTaken) {
            throw new IllegalArgumentException("The selected appointment slot is already booked.");
        }
        String reference = "APT-" + nextSequence(
                appointments.stream().map(Appointment::reference).toList(), "APT-", 1001);
        Appointment appointment = new Appointment(reference, citizenId, service, slot, "BOOKED", accessControl);
        appointments.add(0, appointment);
        addAudit("Booked appointment", reference + " / " + citizenId);
        return appointment;
    }

        public Appointment bookAppointmentForRequest(String requestReference, String applicantName,
                        String service, String slot) {
                accessControl.requirePermission(Permission.BOOK_APPOINTMENTS);
                requireText(requestReference, "Request tracking code");
                requireText(applicantName, "Applicant name");
                requireText(service, "Appointment service");
                requireText(slot, "Appointment slot");
                boolean slotTaken = appointments.stream()
                                .anyMatch(appointment -> !appointment.isCancelled() && appointment.slot().equals(slot));
                if (slotTaken) {
                        throw new IllegalArgumentException("The selected appointment slot is already booked.");
                }
                String reference = "APT-" + nextSequence(
                                appointments.stream().map(Appointment::reference).toList(), "APT-", 1001);
                Appointment appointment = new Appointment(reference, "", applicantName, requestReference,
                                service, slot, "BOOKED", accessControl);
                appointments.add(0, appointment);
                addAudit("Booked appointment for public request", reference + " / " + requestReference);
                return appointment;
        }

    public void cancelAppointment(Appointment appointment) {
        accessControl.requirePermission(Permission.CANCEL_APPOINTMENTS);
        if (!appointments.contains(appointment)) {
            throw new IllegalArgumentException("Appointment does not belong to this portal.");
        }
        appointment.cancel();
        addAudit("Cancelled appointment", appointment.reference());
    }

    public CitizenRecord addCitizenRecord(String fullName, String recordType) {
        accessControl.requirePermission(Permission.CREATE_CITIZENS);
        requireText(fullName, "Sample citizen name");
        requireText(recordType, "Record type");
        String id = "SAMPLE-" + nextSequence(
                citizenRecords.stream().map(CitizenRecord::recordId).toList(), "SAMPLE-", 1001);
        CitizenRecord record = new CitizenRecord(id, fullName, recordType,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")), "NEW (SAMPLE)");
        citizenRecords.add(0, record);
        addAudit("Created sample citizen record", id);
        return record;
    }

    public ServiceRequest createServiceRequest(String citizenId, String service,
                                               String description, String priority) {
        accessControl.requirePermission(Permission.CREATE_SERVICE_REQUESTS);
        requireCitizen(citizenId);
        requireText(service, "Service request type");
        requireText(description, "Service request description");
        requireText(priority, "Service request priority");
        String ticket = "SR-" + nextSequence(
                serviceRequests.stream().map(ServiceRequest::ticket).toList(), "SR-", 2001);
        ServiceRequest request = new ServiceRequest(ticket, citizenId, service,
                description, priority, "OPEN", accessControl);
        serviceRequests.add(0, request);
        addAudit("Created service request", ticket + " / " + service);
        return request;
    }

    public void updateServiceRequest(ServiceRequest request, String status) {
        accessControl.requirePermission(Permission.UPDATE_SERVICE_REQUESTS);
        if (!serviceRequests.contains(request)) {
            throw new IllegalArgumentException("Service request does not belong to this portal.");
        }
        requireText(status, "Service request status");
        if (!List.of("OPEN", "IN PROGRESS", "RESOLVED").contains(status)) {
            throw new IllegalArgumentException("Unsupported service request status: " + status);
        }
        request.setStatus(status);
        addAudit("Updated service request", request.ticket() + " -> " + status);
    }

    public void completeTask(CoordinationTask task) {
        accessControl.requirePermission(Permission.COMPLETE_TASKS);
        requireTask(task);
        task.markComplete();
        addAudit("Completed action", task.title());
    }

    public CoordinationTask createTask(String title, String owner, String due, String status) {
        accessControl.requirePermission(Permission.CREATE_TASKS);
        CoordinationTask task = new CoordinationTask(
                requireTaskText(title, "Task title"),
                requireTaskText(owner, "Task owner"),
                requireTaskText(due, "Due date"),
                CoordinationTask.validStatus(status), accessControl);
        tasks.add(0, task);
        addAudit("Created task", task.title());
        return task;
    }

    public void updateTask(CoordinationTask task, String title, String owner,
            String due, String status) {
        accessControl.requirePermission(Permission.UPDATE_TASKS);
        requireTask(task);
        task.update(title, owner, due, status);
        addAudit("Updated task", task.title());
    }

    public void deleteTask(CoordinationTask task) {
        accessControl.requirePermission(Permission.DELETE_TASKS);
        requireTask(task);
        tasks.remove(task);
        addAudit("Deleted task", task.title());
    }

    private void requireTask(CoordinationTask task) {
        if (task == null || !tasks.contains(task)) {
            throw new IllegalArgumentException("Task does not belong to this portal.");
        }
    }

    private static String requireTaskText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    private void requireCitizen(String citizenId) {
        requireText(citizenId, "Sample citizen ID");
        if (citizenRecords.stream().noneMatch(record -> record.recordId().equals(citizenId))) {
            throw new IllegalArgumentException("Sample citizen does not exist: " + citizenId);
        }
    }

    private void requireAnyPermission(Permission... permissions) {
        for (Permission permission : permissions) {
            if (accessControl.hasPermission(permission)) {
                return;
            }
        }
        throw new SecurityException("Role " + accessControl.currentRole().displayName()
                + " is not authorized to read this data.");
    }

    private static void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
    }

    private static int nextSequence(List<String> ids, String prefix, int firstSequence) {
        int maximum = ids.stream()
                .filter(id -> id.startsWith(prefix))
                .map(id -> id.substring(prefix.length()))
                .filter(suffix -> !suffix.isEmpty()
                        && suffix.chars().allMatch(Character::isDigit))
                .mapToInt(Integer::parseInt)
                .max()
                .orElse(firstSequence - 1);
        return maximum + 1;
    }

}
