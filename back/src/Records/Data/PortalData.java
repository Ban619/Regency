import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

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
        seedDemoData();
    }

    private void seedDemoData() {
        String[] givenNames = {"Maria", "Jose", "Ana", "Juan", "Rosa", "Miguel", "Liza",
                "Carlos", "Elena", "Ramon"};
        String[] surnames = {"Example", "Sample", "Garcia", "Mendoza", "Cruz", "Dela Cruz",
                "Bautista", "Ramos", "Aquino", "Citizen"};
        String[] recordTypes = {"Birth record", "Marriage record", "Death record",
                "Record correction", "Certified copy"};
        String[] services = {"Birth record inquiry", "Marriage record inquiry",
                "Certified copy request", "Record correction inquiry",
                "General registry consultation"};
        String[] taskTitles = {"Confirm regional focal points", "Review registry records",
                "Coordinate service coverage", "Prepare weekly status update",
                "Verify document submissions", "Schedule partner coordination"};
        String[] taskStatuses = {"OPEN", "IN PROGRESS", "COMPLETE"};
        String[] requestStatuses = {"OPEN", "IN PROGRESS", "RESOLVED"};
        String[] priorities = {"NORMAL", "HIGH"};
        String[] timeSlots = {"09:00", "10:00", "11:00", "13:00", "14:00"};
        String[] locations = {"Patag", "Carmen", "Macasandig", "Lapasan", "Kauswagan",
                "Balulang", "Iponan", "Gusa", "Nazareth", "Canitoan"};
        List<String> allBarangays = CdoBarangays.all();
        int scheduleOffset = randomInt(1, 21);
        for (int index = 0; index < agencies.size(); index++) {
            Agency agency = agencies.get(index);
            agencies.set(index, new Agency(agency.name(), agency.group(), agency.contact(),
                    randomItem(new String[]{"CONNECTED", "STANDBY", "PENDING"}),
                    agency.initials()));
        }
        while (agencies.size() < 100) {
            int number = agencies.size() + 1;
            agencies.add(new Agency("Demo Partner Office " + number + " - "
                    + randomItem(locations), "Demonstration Coordination",
                    "demo" + number + "@partners.example",
                    randomItem(new String[]{"CONNECTED", "STANDBY", "PENDING"}),
                    "D" + number));
        }

        for (int index = 0; index < 100; index++) {
            String citizenId = "SAMPLE-" + (1001 + index);
            String surname = surnames[index % surnames.length];
            String fullName = (index < 10 ? randomItem(givenNames) + " " + surname
                    : "Demo " + randomItem(givenNames) + " " + surname + " " + (index + 1));
            String date = LocalDate.now().minusDays(randomInt(0, 181))
                    .format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
            String recordStatus = randomItem(new String[]{"NEW", "UNDER REVIEW", "REGISTERED",
                    "CORRECTION REQUESTED"});
            citizenRecords.add(new CitizenRecord(citizenId, fullName,
                    randomItem(recordTypes), date, recordStatus));

            String taskStatus = index == 0 ? "OPEN"
                    : index == 1 ? "IN PROGRESS"
                    : index % 5 == 4 ? "COMPLETE" : randomItem(taskStatuses);
            tasks.add(new CoordinationTask("Demo: " + randomItem(taskTitles)
                    + " #" + (index + 1) + " / " + randomItem(locations),
                    allBarangays.get(randomInt(0, allBarangays.size())),
                    "Demo Coordinator " + randomInt(1, 16),
                    LocalDate.now().plusDays(randomInt(0, 31)).format(
                            DateTimeFormatter.ofPattern("dd MMM yyyy")),
                    taskStatus, accessControl));

            String service = services[index % services.length];
            String serviceStatus = index == 0 || index == 9 ? "OPEN"
                    : index == 1 ? "IN PROGRESS" : randomItem(requestStatuses);
            serviceRequests.add(new ServiceRequest("SR-" + (2001 + index), citizenId, service,
                    "Demo request for " + service.toLowerCase() + " at " + randomItem(locations)
                            + ". Reference " + randomInt(100, 10000) + ".",
                    randomItem(priorities), serviceStatus, accessControl));

            int dayIndex = index / timeSlots.length;
            LocalDate appointmentDate = LocalDate.now().plusDays(scheduleOffset + dayIndex);
            int timeIndex = (index % timeSlots.length + scheduleOffset) % timeSlots.length;
            String slot = appointmentDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                    + ", " + timeSlots[timeIndex];
            String status = index % 5 == 4 ? "CANCELLED" : "BOOKED";
            appointments.add(new Appointment("APT-" + (1001 + index), citizenId, surname,
                    "", service, slot, status, accessControl));

            reports.add(new Report("RPT-" + (2409 + index),
                    "Demo: " + randomItem(taskTitles) + " #" + (index + 1),
                    "Demo Coordination Desk - " + randomItem(locations),
                    randomItem(new String[]{"Coordination", "Service Update", "Registry Follow-up",
                            "Document Review"}),
                    randomItem(priorities),
                    LocalDateTime.now().minusHours(randomInt(0, 24 * 60)).format(DATE_TIME),
                    "Synthetic demonstration report for "
                            + allBarangays.get(randomInt(0, allBarangays.size()))
                            + ". Demo reference " + randomInt(1000, 10000)
                            + "; no real incident or citizen information."));

            auditEvents.add(new AuditEvent(
                    LocalDateTime.now().minusMinutes(randomInt(0, 60 * 24 * 14)).format(DATE_TIME),
                    "Demo Member " + randomInt(1, 9), randomItem(new String[]{
                            "Demo activity", "Demo record review", "Demo follow-up"}),
                    "Synthetic demonstration event " + (index + 1) + " at "
                            + randomItem(locations) + "."));
        }
    }

    private static String randomItem(String[] items) {
        return items[randomInt(0, items.length)];
    }

    private static int randomInt(int minimum, int maximumExclusive) {
        return ThreadLocalRandom.current().nextInt(minimum, maximumExclusive);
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
        Appointment appointment = new Appointment(reference, citizenId,
                citizenSurname(citizenId), "", service, slot, "BOOKED", accessControl);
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
                boolean requestAlreadyScheduled = appointments.stream()
                                .anyMatch(appointment -> requestReference.equals(
                                                appointment.requestReference())
                                                && !appointment.isCancelled());
                if (requestAlreadyScheduled) {
                        throw new IllegalArgumentException(
                                        "This request already has an active appointment.");
                }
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

        public void updateAppointment(Appointment appointment, String service, String slot) {
                accessControl.requirePermission(Permission.UPDATE_APPOINTMENTS);
                requireAppointment(appointment);
                if (appointment.isCancelled()) {
                        throw new IllegalArgumentException("Cancelled appointments cannot be edited.");
                }
                requireText(service, "Appointment service");
                requireText(slot, "Appointment slot");
                boolean slotTaken = appointments.stream().anyMatch(existing -> existing != appointment
                                && !existing.isCancelled() && existing.slot().equals(slot.trim()));
                if (slotTaken) {
                        throw new IllegalArgumentException("The selected appointment slot is already booked.");
                }
                appointment.update(service.trim(), slot.trim());
                addAudit("Updated appointment", appointment.reference() + " / " + slot.trim());
        }

        public void deleteAppointment(Appointment appointment) {
                accessControl.requirePermission(Permission.DELETE_APPOINTMENTS);
                requireAppointment(appointment);
                appointments.remove(appointment);
                addAudit("Deleted appointment", appointment.reference());
        }

        private void requireAppointment(Appointment appointment) {
                if (appointment == null || !appointments.contains(appointment)) {
                        throw new IllegalArgumentException("Appointment does not belong to this portal.");
                }
        }

    public CitizenRecord addCitizenRecord(String fullName, String recordType) {
        accessControl.requirePermission(Permission.CREATE_CITIZENS);
        requireText(fullName, "Citizen name");
        requireText(recordType, "Record type");
        String id = "CIT-" + nextSequence(
                citizenRecords.stream().map(CitizenRecord::recordId).toList(), "CIT-", 1001);
        CitizenRecord record = new CitizenRecord(id, fullName, recordType,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")), "NEW");
        citizenRecords.add(0, record);
        addAudit("Created civil registry record", id);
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
                return createTask(title, barangays.get(0), owner, due, status);
        }

        public CoordinationTask createTask(String title, String barangay, String owner, String due, String status) {
        accessControl.requirePermission(Permission.CREATE_TASKS);
                requireBarangay(barangay);
        CoordinationTask task = new CoordinationTask(
                requireTaskText(title, "Task title"),
                                barangay.trim(),
                requireTaskText(owner, "Task owner"),
                requireTaskText(due, "Due date"),
                CoordinationTask.validStatus(status), accessControl);
        tasks.add(0, task);
        addAudit("Created task", task.title());
        return task;
    }

    public void updateTask(CoordinationTask task, String title, String owner,
            String due, String status) {
                updateTask(task, title, task == null ? "" : task.barangay(), owner, due, status);
        }

        public void updateTask(CoordinationTask task, String title, String barangay, String owner,
                        String due, String status) {
        accessControl.requirePermission(Permission.UPDATE_TASKS);
        requireTask(task);
                requireBarangay(barangay);
                task.update(title, barangay.trim(), owner, due, status);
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

        private void requireBarangay(String value) {
                String selected = value == null ? "" : value.trim();
                if (!barangays.contains(selected)) {
                        throw new IllegalArgumentException("Select a Barangay from the directory.");
                }
        }

    private void requireCitizen(String citizenId) {
                requireText(citizenId, "Citizen record ID");
        if (citizenRecords.stream().noneMatch(record -> record.recordId().equals(citizenId))) {
                        throw new IllegalArgumentException("Citizen record does not exist: " + citizenId);
        }
    }

        private String citizenSurname(String citizenId) {
                String fullName = citizenRecords.stream()
                                .filter(record -> record.recordId().equals(citizenId))
                                .map(CitizenRecord::fullName)
                                .findFirst()
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Citizen record does not exist: " + citizenId));
                String[] parts = fullName.trim().split("\\s+");
                return parts[parts.length - 1];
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
