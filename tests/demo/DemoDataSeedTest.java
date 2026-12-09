import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DemoDataSeedTest {
    private DemoDataSeedTest() {}

    public static void main(String[] args) throws Exception {
        RbacService access = RbacService.load();
        access.setCurrentRole(Role.MEMBER);
        PortalData data = new PortalData(access);
        check(data.agencies().size() == 100, "The agency directory should contain 100 demo entries.");
        check(data.tasks().size() == 100, "The task area should contain 100 demo entries.");
        check(data.reports().size() == 100, "The internal report area should contain 100 demo entries.");
        check(data.citizenRecords().size() == 100, "The registry should contain 100 demo entries.");
        check(data.serviceRequests().size() == 100, "The service queue should contain 100 demo entries.");
        check(data.appointments().size() == 100, "Appointments should contain 100 demo entries.");
        check(data.appointments().stream().allMatch(appointment ->
                        data.citizenRecords().stream().anyMatch(record ->
                                record.recordId().equals(appointment.citizenId()))),
                "Demo appointments should reference existing demo citizens.");
        check(data.agencies().stream().noneMatch(agency -> containsDemo(
                        agency.name() + " " + agency.group() + " " + agency.contact()))
                        && data.citizenRecords().stream().noneMatch(record ->
                                containsDemo(record.fullName()))
                        && data.tasks().stream().noneMatch(task -> containsDemo(
                                task.title() + " " + task.owner()))
                        && data.serviceRequests().stream().noneMatch(request -> containsDemo(
                                request.description()))
                        && data.reports().stream().noneMatch(report -> containsDemo(
                                report.title() + " " + report.source() + " " + report.summary()))
                        && data.overviewAuditEvents().stream().noneMatch(event ->
                                containsDemo(event.user() + " " + event.action() + " " + event.detail())),
                "Generated operational records should not expose the removed label.");
        check(data.tasks().stream().map(CoordinationTask::title).distinct().count() == 100,
                "Demo task titles should be distinct.");
        check(data.reports().stream().map(Report::summary).distinct().count() == 100,
                "Demo report details should be distinct.");

        Path storage = Files.createTempDirectory("regency-demo-seed-");
        try {
            Path publicReportStore = storage.resolve("public-reports.db");
            PublicReportService reports = new PublicReportService(
                    publicReportStore, access);
            access.setCurrentRole(Role.GUEST);
            PublicReport userReport = reports.submit("[SYNTHETIC] Citizen-submitted report", "Suggestion",
                    "Carmen", "A real user-submitted test fixture.", "", "test-citizen");
            access.setCurrentRole(Role.MEMBER);
            reports.ensureDemoData(100);
            String firstDemoReference = reports.allReports().stream()
                    .filter(PublicReport::isDemo)
                    .findFirst().orElseThrow().reference();

            List<String> legacyStore = new ArrayList<>();
            legacyStore.add("#NICA-PUBLIC-REPORTS-1");
            legacyStore.add(encodeLegacyReport(userReport));
            for (PublicReport report : reports.allReports()) {
                if (report.isDemo()) {
                    PublicReport oldGeneratedReport = new PublicReport(report.reference(),
                            "[DEMO] Legacy sample report", report.category(), report.location(),
                            "Synthetic demonstration report about a legacy sample.", "",
                            "Demo Citizen 01", List.of(new PublicReport.Event(report.status(),
                                    report.history().get(0).timestamp(),
                                    "Synthetic demo record; status varies each launch.")));
                    legacyStore.add(encodeLegacyReport(oldGeneratedReport));
                }
            }
            Files.write(publicReportStore, legacyStore);
            reports = new PublicReportService(publicReportStore, access);
            reports.ensureDemoData(100);
            check(reports.allReports().size() == 100
                            && reports.allReports().stream().anyMatch(report ->
                                    report.reference().equals(userReport.reference())
                                            && !report.isDemo()
                                            && report.title().startsWith("[SYNTHETIC]"))
                            && reports.allReports().stream().noneMatch(report ->
                                    report.reference().equals(firstDemoReference)),
                    "Public reports should rotate demo entries and preserve user submissions. "
                            + "Count=" + reports.allReports().size()
                            + ", user preserved=" + reports.allReports().stream().anyMatch(report ->
                                    report.reference().equals(userReport.reference()))
                            + ", previous demo preserved=" + reports.allReports().stream().anyMatch(report ->
                                    report.reference().equals(firstDemoReference)));
            PublicReportService reloadedReports = new PublicReportService(
                    publicReportStore, access);
            reloadedReports.ensureDemoData(100);
            check(reloadedReports.allReports().size() == 100
                            && reloadedReports.allReports().stream().anyMatch(report ->
                                    report.reference().equals(userReport.reference())
                                            && !report.isDemo())
                            && reloadedReports.allReports().stream()
                                    .filter(PublicReport::isDemo)
                                    .noneMatch(report -> containsDemo(report.title() + " "
                                            + report.location() + " " + report.details()
                                            + " " + report.submittedBy()
                                            + " " + report.history().get(0).note())),
                    "A prefixed user report should remain persisted through demo refresh and reload.");
            check(Files.readAllLines(publicReportStore).get(0)
                            .equals("#NICA-PUBLIC-REPORTS-2"),
                    "Legacy report stores should be migrated to the explicit demo-marker format.");

            GuestRequestService requests = new GuestRequestService(
                    storage.resolve("guest-requests.db"), access);
            access.setCurrentRole(Role.GUEST);
            PublicServiceRequest userRequest = requests.submit(
                    PublicServiceRequest.Type.HEARING, "Test Citizen", "555-0101",
                    "User-submitted test request.", "test-citizen");
            access.setCurrentRole(Role.MEMBER);
            requests.ensureDemoData(100);
            String firstDemoRequest = requests.allRequests().stream()
                    .filter(request -> request.submittedBy().equals("SYNTHETIC"))
                    .findFirst().orElseThrow().reference();
            requests.ensureDemoData(100);
            check(requests.allRequests().size() == 100
                            && requests.allRequests().stream().anyMatch(request ->
                                    request.reference().equals(userRequest.reference()))
                            && requests.allRequests().stream().noneMatch(request ->
                                    request.reference().equals(firstDemoRequest))
                            && requests.allRequests().stream()
                                    .filter(request -> request.submittedBy().equals("SYNTHETIC"))
                                    .noneMatch(request -> containsDemo(request.applicantName()
                                            + " " + request.contact() + " " + request.details()
                                            + " " + request.submittedBy()
                                            + " " + request.history().get(0).note())),
                    "Public-service requests should rotate demo entries and preserve user submissions.");

            LocalDocumentService documents = new LocalDocumentService(
                    storage.resolve("documents"), access);
            documents.ensureDemoData(100);
            String firstDemoDocument = documents.documents().get(0).id();
            documents.ensureDemoData(100);
            check(documents.documents().size() == 100
                            && documents.documents().stream().noneMatch(document ->
                                    document.id().equals(firstDemoDocument))
                            && documents.documents().stream()
                                    .filter(document -> document.submittedBy().equals("SYNTHETIC"))
                                    .noneMatch(document -> containsDemo(document.applicantName()
                                            + " " + document.caseReference() + " "
                                            + document.originalFileName() + " "
                                            + document.reviewNote())),
                    "Document demos should be refreshed on each launch.");
            Path attachment = documents.attachmentPath(documents.documents().get(0));
            check(Files.isRegularFile(attachment)
                            && new String(Files.readAllBytes(attachment), StandardCharsets.US_ASCII)
                                    .startsWith("%PDF-1.4")
                            && new String(Files.readAllBytes(attachment), StandardCharsets.US_ASCII)
                                    .contains("SYNTHETIC DOCUMENT"),
                    "Demo document attachments should be readable PDF files.");
        } finally {
            try (var paths = Files.walk(storage)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
        System.out.println("PASS: Demo datasets are populated, linked, and idempotent.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static boolean containsDemo(String value) {
        return value.toLowerCase(java.util.Locale.ROOT).contains("demo");
    }

    private static String encodeLegacyReport(PublicReport report) {
        List<String> fields = new ArrayList<>(List.of(report.reference(), report.title(),
                report.category(), report.location(), report.details(), report.contact(),
                report.submittedBy()));
        String history = report.history().stream().map(event -> String.join(".",
                encodeValue(event.status().name()), encodeValue(event.timestamp()),
                encodeValue(event.note()))).reduce((first, second) -> first + "~" + second)
                .orElseThrow();
        fields.add(history);
        return fields.stream().map(DemoDataSeedTest::encodeValue)
                .reduce((first, second) -> first + "\t" + second).orElseThrow();
    }

    private static String encodeValue(String value) {
        return java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}
