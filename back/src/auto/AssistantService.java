import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class AssistantService {
    private final List<Report> reports;
    private final List<CoordinationTask> tasks;
    private final List<Agency> agencies;
    private final List<Appointment> appointments;
    private final List<CitizenRecord> citizenRecords;
    private final List<ServiceRequest> serviceRequests;

    public AssistantService(List<Report> reports, List<CoordinationTask> tasks, List<Agency> agencies,
            List<Appointment> appointments, List<CitizenRecord> citizenRecords,
            List<ServiceRequest> serviceRequests) {
        this.reports = reports;
        this.tasks = tasks;
        this.agencies = agencies;
        this.appointments = appointments;
        this.citizenRecords = citizenRecords;
        this.serviceRequests = serviceRequests;
    }

    public String answer(String question) {
        String query = normalizeText(question);
        Set<String> terms = queryTerms(query);
        if (isGreeting(query)) {
            return "Hello! Ask me about reports, tasks, agencies, appointments, service requests, " +
                    "or Civil Registry record totals.";
        }
        if (containsAny(query, "help", "what can you do", "what do you know", "suggest")) {
            return "I can answer questions using current portal data. For example:\n" +
                    "- What is happening with the weather?\n" +
                    "- Which actions are still open, and who owns them?\n" +
                    "- Is the Coast Guard connected?\n" +
                    "- How many high-priority reports are there?\n" +
                    "- How many appointments are booked?\n" +
                    "- List open service-request tickets.\n" +
                    "- How many Civil Registry records are under review?\n" +
                    "- What does the Documents workflow do?\n\n" +
                    "I work offline and cannot access live agency systems. I do not inspect uploaded " +
                    "documents or reveal document case details.";
        }
        if (containsAny(query, "private", "privacy", "secure", "save", "stored", "data")) {
            return "This prototype is not connected to agency systems. Some portal data is session-only; " +
                    "document attachments and case metadata are stored locally without encryption. " +
                    "The Assistant does not inspect or disclose uploaded documents. Do not use this " +
                    "development setup for confidential or sensitive information.";
        }

        if (asksDocuments(query)) {
            return "The Documents page supports internal local file intake and review statuses, with " +
                    "internal notes. Attachments are stored locally without encryption. The Assistant " +
                    "does not read document contents or disclose applicant names, case references, " +
                    "attachments, or review notes. This workflow does not authenticate documents " +
                    "or issue official certificates.";
        }

        if (asksAppointments(query)) {
            return answerAppointments(query);
        }
        if (asksCivilRegistry(query)) {
            return answerCivilRegistry(query);
        }
        if (asksServiceRequests(query)) {
            return answerServiceRequests(query);
        }

        boolean asksAgencies = containsAny(query, "agency", "agencies", "partner", "partners",
                "connected", "contact", "directory", "organization", "organizations");
        boolean asksActions = containsAny(query, "action", "actions", "task", "tasks",
                "follow-up", "follow up", "due", "overdue", "complete", "completed");
        boolean asksReports = containsAny(query, "report", "reports", "priority", "priorities",
                "urgent", "situation", "update", "updates", "brief", "briefing");

        if (asksAgencies && containsAny(query, "how many", "count", "number", "total")) {
            long connected = agencies.stream().filter(agency -> agency.status().equals("CONNECTED")).count();
            return connected + " of " + agencies.size()
                    + " participating agencies are marked connected in the current data; "
                    + (agencies.size() - connected) + " are on standby.";
        }
        if (asksActions && containsAny(query, "how many", "count", "number", "total")) {
            return openTaskCount() + " of " + tasks.size() + " coordination actions are still open.";
        }
        if (asksReports && containsAny(query, "how many", "count", "number", "total")) {
            long highPriority = reports.stream().filter(report -> report.priority().equals("HIGH")).count();
            return reports.size() + " reports are available, including " + highPriority
                    + " high-priority reports.";
        }

        boolean wantsStandby = containsAny(query, "standby", "offline", "disconnected");
        boolean wantsConnected = containsAny(query, "connected", "online", "available");
        if (asksAgencies && (query.contains("all") || query.contains("list")
                || query.contains("which") || query.contains("who") || terms.isEmpty())) {
            StringBuilder answer = new StringBuilder("Participating agencies");
            if (wantsStandby && !wantsConnected) {
                answer.append(" on standby");
            } else if (wantsConnected) {
                answer.append(" marked connected");
            }
            answer.append(":\n");
            for (Agency agency : agencies) {
                if (wantsStandby && !wantsConnected && agency.status().equals("CONNECTED")) {
                    continue;
                }
                if (wantsConnected && agency.status().equals("STANDBY")) {
                    continue;
                }
                answer.append("- ").append(agency.name()).append(" — ")
                        .append(agency.status().toLowerCase(Locale.ROOT))
                        .append("; ").append(agency.contact()).append('\n');
            }
            return answer.toString().trim();
        }

        if (asksActions && (query.contains("all") || query.contains("list")
                || query.contains("which") || query.contains("what") || query.contains("who owns"))) {
            boolean includeComplete = containsAny(query, "all", "complete", "completed");
            StringBuilder answer = new StringBuilder(includeComplete ? "Coordination actions:\n"
                    : openTaskCount() + " open coordination action(s):\n");
            for (CoordinationTask task : tasks) {
                if (includeComplete || !task.isComplete()) {
                    answer.append("- ").append(task.title()).append(" — ")
                            .append(task.status().toLowerCase(Locale.ROOT)).append("; lead: ")
                            .append(task.owner()).append("; due: ").append(task.due()).append('\n');
                }
            }
            return answer.toString().trim();
        }

        String priority = requestedPriority(query);
        boolean askingForReportList = asksReports && (query.contains("all") || query.contains("list")
                || query.contains("which") || query.contains("show"));
        if (asksReports && askingForReportList) {
            List<Report> matchingReports = reports.stream()
                    .filter(report -> priority == null || report.priority().equals(priority)).toList();
            if (matchingReports.isEmpty()) {
                return "There are no " + priority.toLowerCase(Locale.ROOT) + "-priority reports in the current data.";
            }
            StringBuilder answer = new StringBuilder(matchingReports.size())
                    .append(priority == null ? " report(s):\n"
                            : " " + priority.toLowerCase(Locale.ROOT) + "-priority report(s):\n");
            for (Report report : matchingReports) {
                answer.append("- ").append(report.id()).append(" — ").append(report.title())
                        .append(" (").append(report.source()).append(", ").append(report.priority()).append(")\n");
            }
            return answer.toString().trim();
        }

        if (asksReports || asksActions || asksAgencies || !terms.isEmpty()) {
            String matchingRecord = bestMatchingRecord(terms, asksReports, asksActions, asksAgencies);
            if (matchingRecord != null) {
                return matchingRecord;
            }
            if (asksReports && priority != null) {
                long count = reports.stream().filter(report -> report.priority().equals(priority)).count();
                return "There are " + count + " " + priority.toLowerCase(Locale.ROOT)
                        + "-priority report(s). Ask me to list them to see their titles.";
            }
        }
        return "I couldn't find a matching item in the current data. I can answer about reports, " +
                "tasks, agency contacts, appointments, service requests, Civil Registry totals, " +
                "and the Documents workflow. Ask \"help\" to see examples.";
    }

    private String answerAppointments(String query) {
        long booked = appointments.stream()
                .filter(appointment -> !appointment.isCancelled()).count();
        long cancelled = appointments.size() - booked;
        if (containsAny(query, "how many", "count", "number", "total")) {
            if (containsAny(query, "booked", "active", "upcoming")) {
                return booked + " appointments are currently booked.";
            }
            if (containsAny(query, "cancelled", "canceled")) {
                return cancelled + " appointments are cancelled.";
            }
            return appointments.size() + " appointments are listed: " + booked + " booked and "
                    + cancelled + " cancelled.";
        }
        StringBuilder answer = new StringBuilder("Appointments (citizen details omitted):\n");
        for (Appointment appointment : appointments) {
            if (containsAny(query, "cancelled", "canceled") && !appointment.isCancelled()) {
                continue;
            }
            if (containsAny(query, "booked", "active", "upcoming") && appointment.isCancelled()) {
                continue;
            }
            answer.append("- ").append(appointment.reference()).append(" — ")
                    .append(appointment.service()).append("; ").append(appointment.slot())
                    .append("; ").append(appointment.status()).append('\n');
        }
        return answer.toString().trim();
    }

    private String answerCivilRegistry(String query) {
        if (!containsAny(query, "how many", "count", "number", "total", "status",
                "type", "types", "record")) {
            return "Civil Registry contains " + citizenRecords.size()
                    + " sample records. I can summarize record types or statuses, but I won't list names.";
        }
        if (containsAny(query, "type", "types")) {
            return summarize(citizenRecords.stream().map(CitizenRecord::recordType).toList(),
                    "Civil Registry records by type");
        }
        if (containsAny(query, "status", "review", "verified", "new")) {
            return summarize(citizenRecords.stream().map(CitizenRecord::status).toList(),
                    "Civil Registry records by status");
        }
        return citizenRecords.size() + " Civil Registry sample records are currently listed.";
    }

    private String answerServiceRequests(String query) {
        if (containsAny(query, "how many", "count", "number", "total")) {
            return serviceRequests.size() + " service-request tickets are listed: "
                    + summarizeCounts(serviceRequests.stream().map(ServiceRequest::status).toList()) + ".";
        }
        boolean includeResolved = containsAny(query, "all", "resolved", "closed", "complete");
        StringBuilder answer = new StringBuilder(includeResolved
                ? "Service-request tickets:\n" : "Open service-request tickets:\n");
        for (ServiceRequest request : serviceRequests) {
            if (!includeResolved && containsAny(request.status().toLowerCase(Locale.ROOT),
                    "resolved", "closed", "complete")) {
                continue;
            }
            answer.append("- ").append(request.ticket()).append(" — ").append(request.service())
                    .append("; ").append(request.priority()).append(" priority; ")
                    .append(request.status()).append('\n');
        }
        return answer.toString().trim();
    }

    private static String summarize(List<String> values, String heading) {
        return heading + ":\n" + summarizeCounts(values);
    }

    private static String summarizeCounts(List<String> values) {
        java.util.Map<String, Long> counts = values.stream().collect(
                java.util.stream.Collectors.groupingBy(value -> value, java.util.TreeMap::new,
                        java.util.stream.Collectors.counting()));
        return counts.entrySet().stream()
                .map(entry -> entry.getKey() + ": " + entry.getValue())
                .collect(java.util.stream.Collectors.joining(", "));
    }

    private static boolean asksAppointments(String query) {
        return containsAny(query, "appointment", "appointments", "booking", "booked", "time slot");
    }

    private static boolean asksCivilRegistry(String query) {
        return containsAny(query, "civil registry", "registry record", "registry records");
    }

    private static boolean asksServiceRequests(String query) {
        return containsAny(query, "service request", "service requests", "ticket queue", "ticket", "tickets");
    }

    private static boolean asksDocuments(String query) {
        return containsAny(query, "document", "documents", "attachment", "attachments");
    }

    private String bestMatchingRecord(Set<String> terms, boolean asksReports,
                                      boolean asksActions, boolean asksAgencies) {
        String bestAnswer = null;
        int bestScore = 0;
        int secondScore = 0;

        if (!asksActions && !asksAgencies) {
            for (Report report : reports) {
                int score = matchScore(terms, report.id(), report.title(), report.source(),
                        report.category(), report.priority(), report.summary());
                if (score > bestScore) {
                    secondScore = bestScore;
                    bestScore = score;
                    bestAnswer = report.id() + " — " + report.title() + "\n"
                            + "Source: " + report.source() + " | Category: " + report.category()
                            + " | Priority: " + report.priority() + " | Updated: " + report.updated()
                            + "\n" + report.summary();
                } else if (score > secondScore) {
                    secondScore = score;
                }
            }
        }
        if (!asksReports && !asksAgencies) {
            for (CoordinationTask task : tasks) {
                int score = matchScore(terms, task.title(), task.owner(), task.due(), task.status());
                if (score > bestScore) {
                    secondScore = bestScore;
                    bestScore = score;
                    bestAnswer = task.title() + "\nStatus: " + task.status() + " | Lead: "
                            + task.owner() + " | Due: " + task.due();
                } else if (score > secondScore) {
                    secondScore = score;
                }
            }
        }
        if (!asksReports && !asksActions) {
            for (Agency agency : agencies) {
                int score = matchScore(terms, agency.name(), agency.group(), agency.contact(), agency.status());
                if (score > bestScore) {
                    secondScore = bestScore;
                    bestScore = score;
                    bestAnswer = agency.name() + "\nGroup: " + agency.group() + " | Status: "
                            + agency.status() + " | Contact: " + agency.contact();
                } else if (score > secondScore) {
                    secondScore = score;
                }
            }
        }
        return bestScore >= 1 && (bestScore > secondScore || bestScore >= 2) ? bestAnswer : null;
    }

    private int matchScore(Set<String> terms, String... fields) {
        Set<String> recordTerms = new HashSet<>();
        for (String field : fields) {
            recordTerms.addAll(queryTerms(normalizeText(field)));
        }
        int score = 0;
        for (String term : terms) {
            if (recordTerms.contains(term)) {
                score += term.length() >= 7 ? 2 : 1;
            }
        }
        return score;
    }

    private int openTaskCount() {
        return (int) tasks.stream().filter(task -> !task.isComplete()).count();
    }

    private String requestedPriority(String query) {
        if (containsAny(query, "high", "urgent", "critical")) {
            return "HIGH";
        }
        if (query.contains("medium")) {
            return "MEDIUM";
        }
        if (containsAny(query, "low", "routine")) {
            return "LOW";
        }
        return null;
    }

    private String normalizeText(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}@.-]+", " ").trim();
    }

    private Set<String> queryTerms(String text) {
        Set<String> ignored = Set.of("a", "an", "and", "are", "about", "can", "could", "do", "does",
                "for", "from", "give", "has", "have", "i", "in", "is", "it", "me", "of", "on",
                "please", "show", "tell", "the", "there", "this", "to", "was", "what", "when",
                "where", "which", "who", "why", "with", "would", "you", "your", "many", "much",
                "all", "list", "find", "get", "current", "latest", "some", "any", "number", "count",
                "total", "how", "status", "know", "happening");
        Set<String> terms = new HashSet<>();
        for (String word : text.split("\\s+")) {
            if (word.isBlank() || ignored.contains(word)) {
                continue;
            }
            if (word.equals("agencies")) {
                terms.add("agency");
            } else if (word.endsWith("ies") && word.length() > 4) {
                terms.add(word.substring(0, word.length() - 3) + "y");
            } else if (word.endsWith("s") && word.length() > 3 && !word.endsWith("ss")) {
                terms.add(word.substring(0, word.length() - 1));
            } else {
                terms.add(word);
            }
        }
        return terms;
    }

    private static boolean containsAny(String text, String... terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }

    private boolean isGreeting(String query) {
        return query.matches("^(hello|hi|hey)(\\s.*)?$")
                || query.startsWith("good morning")
                || query.startsWith("good afternoon");
    }
}
