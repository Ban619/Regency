import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

public final class SampleDataSeeder {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private SampleDataSeeder() {}

    public static void seedAdditional(List<Agency> agencies, List<Report> reports,
                                      List<CoordinationTask> tasks, List<AuditEvent> auditEvents,
                                      List<CitizenRecord> citizenRecords, List<Appointment> appointments,
                                      List<ServiceRequest> serviceRequests, RbacService accessControl) {
        seedAgencies(agencies);
        seedReports(agencies, reports);
        seedTasks(agencies, tasks, accessControl);
        seedCitizenRecords(citizenRecords);
        seedAppointments(citizenRecords, appointments, accessControl);
        seedServiceRequests(citizenRecords, serviceRequests, accessControl);
        seedAuditEvents(reports, auditEvents, appointments, citizenRecords, serviceRequests);
    }

    private static void seedAgencies(List<Agency> agencies) {
        String[][] partners = {
                {"National Archives of the Philippines", "Archives and Records Coordination", "archives@nap.example", "NA"},
                {"National Library of the Philippines", "Public Information and Research", "coordination@library.example", "NL"},
                {"Philippine Ports Authority", "Port Operations", "operations@ports.example", "PP"},
                {"Civil Aviation Authority of the Philippines", "Civil Aviation Coordination", "response@aviation.example", "CA"},
                {"Philippine Information Agency", "Public Information Coordination", "updates@pia.example", "PI"},
                {"Department of Budget and Management", "Government Resource Coordination", "coordination@budget.example", "BM"},
                {"Philippine Drug Enforcement Agency", "Public Safety Coordination", "liaison@pdea.example", "PD"}
        };
        for (String[] partner : partners) {
            if (agencies.size() >= 50) {
                break;
            }
            agencies.add(new Agency(partner[0], partner[1], partner[2],
                    agencies.size() % 3 == 0 ? "STANDBY" : "CONNECTED", partner[3]));
        }
    }

    private static void seedReports(List<Agency> agencies, List<Report> reports) {
        String[] titles = {
                "Regional coordination status brief", "Community service continuity update",
                "Partner resource availability summary", "Public information alignment note",
                "Exercise logistics coordination report", "Local readiness checklist",
                "Inter-agency follow-up summary", "Community access status update",
                "Partner capacity planning brief", "Regional meeting decisions"
        };
        String[] categories = {"Situation Update", "Coordination", "Resource Request", "Meeting Notes"};
        String[] priorities = {"LOW", "MEDIUM", "HIGH"};
        int nextId = reports.stream().map(Report::id)
                .mapToInt(id -> Integer.parseInt(id.substring("RPT-".length())))
                .min().orElse(2398) - 1;
        int index = 0;
        while (reports.size() < 50) {
            Agency source = agencies.get(index % agencies.size());
            String title = titles[index % titles.length] + " — Sample "
                    + String.format(Locale.ROOT, "%02d", index + 1);
            String summary = "Fictional coordination exercise entry. " + source.name()
                    + " is sharing a sample update for planning and interface testing only; "
                    + "confirm all operational details through authorized channels.";
            reports.add(new Report("RPT-" + nextId--, title, source.name(),
                    categories[index % categories.length], priorities[index % priorities.length],
                    "Sample day " + (index % 12 + 1) + ", "
                            + String.format(Locale.ROOT, "%02d:00", 8 + index % 10),
                    summary));
            index++;
        }
    }

    private static void seedTasks(List<Agency> agencies, List<CoordinationTask> tasks,
                                  RbacService accessControl) {
        String[] actions = {
                "Confirm partner focal-point roster", "Review sample resource availability",
                "Share exercise readiness checklist", "Validate contact-tree entries",
                "Prepare cross-agency briefing notes", "Confirm public advisory channels",
                "Review transport access assumptions", "Update partner coordination schedule",
                "Check service continuity plan", "Consolidate regional exercise feedback"
        };
        int index = 1;
        while (tasks.size() < 50) {
            Agency owner = agencies.get(index % agencies.size());
            String status = switch (index % 4) {
                case 0 -> "COMPLETE";
                case 1 -> "IN PROGRESS";
                default -> "OPEN";
            };
            tasks.add(new CoordinationTask(actions[(index - 1) % actions.length]
                    + " — Sample " + String.format(Locale.ROOT, "%02d", index),
                    owner.name(), LocalDateTime.now().plusDays(index % 14 + 1)
                    .format(DateTimeFormatter.ofPattern("dd MMM yyyy")), status, accessControl));
            index++;
        }
    }

    private static void seedCitizenRecords(List<CitizenRecord> citizenRecords) {
        String[] recordTypes = {"Birth record", "Marriage record", "Death record", "Other registry record"};
        String[] statuses = {"VERIFIED (SAMPLE)", "UNDER REVIEW (SAMPLE)", "NEW (SAMPLE)"};
        while (citizenRecords.size() < 50) {
            int sequence = 1001 + citizenRecords.size();
            citizenRecords.add(new CitizenRecord("SAMPLE-" + sequence,
                    "Sample Citizen " + String.format(Locale.ROOT, "%03d", sequence - 1000),
                    recordTypes[(sequence - 1001) % recordTypes.length],
                    LocalDateTime.now().minusDays(sequence % 365)
                            .format(DateTimeFormatter.ofPattern("dd MMM yyyy")),
                    statuses[(sequence - 1001) % statuses.length]));
        }
    }

    private static void seedAppointments(List<CitizenRecord> citizenRecords, List<Appointment> appointments,
                                         RbacService accessControl) {
        String[] services = {"Birth record inquiry", "Certified copy request", "Record correction inquiry",
                "Marriage record inquiry", "General registry consultation"};
        String[] times = {"09:00", "10:00", "11:00", "13:00", "14:00"};
        DateTimeFormatter slotFormat = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);
        int index = 1;
        while (appointments.size() < 50) {
            int sequence = 1001 + appointments.size();
            LocalDateTime slot = LocalDateTime.now().plusDays(index / times.length + 1)
                    .withHour(Integer.parseInt(times[index % times.length].substring(0, 2)))
                    .withMinute(0).withSecond(0).withNano(0);
            appointments.add(new Appointment("APT-" + sequence,
                    "SAMPLE-" + (1001 + index % citizenRecords.size()),
                    services[index % services.length], slot.format(slotFormat),
                    index % 11 == 0 ? "CANCELLED" : "BOOKED", accessControl));
            index++;
        }
    }

    private static void seedServiceRequests(List<CitizenRecord> citizenRecords,
                                           List<ServiceRequest> serviceRequests, RbacService accessControl) {
        String[] services = {"Certified copy request", "Record correction inquiry",
                "Appointment assistance", "Document verification inquiry", "General registry question"};
        String[] descriptions = {
                "Requests a certified copy of a civil registry record and asks about collection requirements.",
                "Reports an error in a registry entry and asks which supporting documents are needed.",
                "Needs help booking or confirming an appointment for registry services.",
                "Asks whether submitted documents meet the requirements for the requested service.",
                "Asks about registry service requirements, processing steps, or expected turnaround time."
        };
        String[] statuses = {"OPEN", "IN PROGRESS", "RESOLVED"};
        while (serviceRequests.size() < 50) {
            int sequence = 2001 + serviceRequests.size();
            serviceRequests.add(new ServiceRequest("SR-" + sequence,
                    "SAMPLE-" + (1001 + (sequence - 2001) % citizenRecords.size()),
                    services[(sequence - 2001) % services.length],
                    descriptions[(sequence - 2001) % descriptions.length],
                    sequence % 4 == 0 ? "HIGH" : "NORMAL",
                    statuses[(sequence - 2001) % statuses.length], accessControl));
        }
    }

    private static void seedAuditEvents(List<Report> reports, List<AuditEvent> auditEvents,
                                        List<Appointment> appointments, List<CitizenRecord> citizenRecords,
                                        List<ServiceRequest> serviceRequests) {
        String[] actions = {"Viewed report", "Updated service ticket", "Reviewed sample checklist",
                "Viewed agency directory", "Updated action item", "Booked appointment",
                "Shared coordination note", "Reviewed sample registry record"};
        int index = 1;
        while (auditEvents.size() < 50) {
            String detail = switch (index % 4) {
                case 0 -> "RPT-" + (2408 - index % reports.size());
                case 1 -> "SR-" + (2001 + index % serviceRequests.size());
                case 2 -> "SAMPLE-" + (1001 + index % citizenRecords.size());
                default -> "APT-" + (1001 + index % appointments.size());
            };
            auditEvents.add(new AuditEvent(
                    LocalDateTime.now().minusHours(index * 3L).format(DATE_TIME),
                    index % 2 == 0 ? "A. Reyes" : "G. 8",
                    actions[index % actions.length], detail + " (fictional sample event)"));
            index++;
        }
    }
}
