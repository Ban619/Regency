import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;

public final class ap_ui {
    private static final String[] SERVICES = {
            "Birth record inquiry",
            "Certified copy request",
            "Record correction inquiry",
            "Marriage record inquiry",
            "General registry consultation"
    };
    private static final LocalTime[] APPOINTMENT_TIMES = {
            LocalTime.of(9, 0),
            LocalTime.of(10, 0),
            LocalTime.of(11, 0),
            LocalTime.of(13, 0),
            LocalTime.of(14, 0)
    };
    private static final DateTimeFormatter SLOT_FORMATTER =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private ap_ui() {}

    public static JPanel create(PortalData data, RbacService accessControl, Runnable onChanged) {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(UiTheme.CANVAS);
        page.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 24, 18, 24));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Appointment Scheduling", JLabel.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 30));
        title.setForeground(Color.BLACK);
        header.add(title, BorderLayout.CENTER);
        page.add(header, BorderLayout.NORTH);

        Object[][] rows = data.appointments().stream()
                .map(appointment -> new Object[]{
                        appointment.reference(),
                        appointment.citizenId(),
                        appointment.service(),
                        appointment.slot(),
                        appointment.status()
                })
                .toArray(Object[][]::new);
        JTable table = UiComponents.table(
                new String[]{"REFERENCE", "SAMPLE CITIZEN", "SERVICE", "TIME SLOT", "STATUS"},
                rows);
        table.setRowHeight(40);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.getViewport().setBackground(UiTheme.WHITE);
        page.add(tableScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        if (accessControl.hasPermission(Permission.CANCEL_APPOINTMENTS)) {
            JButton cancelButton = UiComponents.secondaryButton("Cancel selected");
            cancelButton.addActionListener(event -> cancelSelectedAppointment(table, page, data, onChanged));
            footer.add(cancelButton);
        }
        if (accessControl.hasPermission(Permission.BOOK_APPOINTMENTS)) {
            JButton bookButton = UiComponents.primaryButton("+  Book appointment");
            bookButton.addActionListener(event -> showBookingDialog(data, onChanged, accessControl));
            footer.add(bookButton);
        }
        if (footer.getComponentCount() > 0) {
            page.add(footer, BorderLayout.SOUTH);
        }
        return page;
    }

    private static void cancelSelectedAppointment(
            JTable table, JPanel page, PortalData data, Runnable onChanged) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(
                    page,
                    "Select a booked appointment first.",
                    "No appointment selected",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int modelRow = table.convertRowIndexToModel(selectedRow);
        List<Appointment> appointments = data.appointments();
        if (modelRow < appointments.size() && !appointments.get(modelRow).isCancelled()) {
            data.cancelAppointment(appointments.get(modelRow));
            onChanged.run();
        }
    }

    private static void showBookingDialog(PortalData data, Runnable onChanged, RbacService accessControl) {
        accessControl.requirePermission(Permission.BOOK_APPOINTMENTS);
        JComboBox<String> citizen = new JComboBox<>(data.citizenRecords().stream()
                .map(record -> record.recordId() + " — " + record.fullName())
                .toArray(String[]::new));
        JComboBox<String> service = new JComboBox<>(SERVICES);

        List<String> available = availableSlots(data);
        data.appointments().stream()
                .filter(appointment -> !appointment.isCancelled())
                .map(Appointment::slot)
                .forEach(available::remove);
        if (available.isEmpty()) {
            JOptionPane.showMessageDialog(
                    null,
                    "There are no appointment slots available.",
                    "No available appointments",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JComboBox<String> slot = new JComboBox<>(available.toArray(String[]::new));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 12));
        form.add(UiComponents.fieldLabel("Sample citizen"));
        form.add(citizen);
        form.add(UiComponents.fieldLabel("Service"));
        form.add(service);
        form.add(UiComponents.fieldLabel("Available slot"));
        form.add(slot);
        form.add(new JLabel(" "));
        int result = JOptionPane.showConfirmDialog(
                null,
                form,
                "Book appointment",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String selectedCitizen = (String) citizen.getSelectedItem();
        if (selectedCitizen == null) {
            JOptionPane.showMessageDialog(
                    null,
                    "No sample citizens are available.",
                    "No citizen available",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String citizenId = selectedCitizen.substring(0, selectedCitizen.indexOf(" — "));
        data.bookAppointment(
                citizenId,
                (String) service.getSelectedItem(),
                (String) slot.getSelectedItem());
        onChanged.run();
    }

    private static List<String> availableSlots(PortalData data) {
        List<String> slots = new ArrayList<>();
        for (int day = 1; day <= 30; day++) {
            LocalDate date = LocalDate.now().plusDays(day);
            for (LocalTime time : APPOINTMENT_TIMES) {
                slots.add(date.atTime(time).format(SLOT_FORMATTER));
            }
        }
        return slots;
    }
}
