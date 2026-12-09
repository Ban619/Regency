import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JLabel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public final class al_ui {
    private static final DateTimeFormatter EVENT_TIME =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", java.util.Locale.ENGLISH);

    private al_ui() {}

    public static JPanel create(List<AuditEvent> events) {
        JPanel page = UiComponents.pageContainer();
        JTextField userFilter = filterField("Filter by user");
        JTextField actionFilter = filterField("Filter by action or detail");
        DatePickerField fromDate = new DatePickerField(DateTimeFormatter.ISO_LOCAL_DATE);
        DatePickerField throughDate = new DatePickerField(DateTimeFormatter.ISO_LOCAL_DATE);
        JLabel filterError = new JLabel(" ");
        filterError.setFont(UiTheme.SMALL);
        filterError.setForeground(new java.awt.Color(175, 58, 58));
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"TIME", "USER", "ACTION", "DETAIL / ID"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        for (AuditEvent event : events) {
            model.addRow(new Object[]{event.time(), event.user(), event.action(), event.detail()});
        }
        JTable table = new JTable(model);
        UiComponents.styleTable(table);
        table.setRowHeight(42);
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(javax.swing.BorderFactory.createLineBorder(UiTheme.LINE));
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        Runnable filter = () -> {
            List<RowFilter<Object, Object>> filters = new ArrayList<>();
            addTextFilter(filters, userFilter.getText(), 1);
            addTextFilter(filters, actionFilter.getText(), 2, 3);
            try {
                LocalDate start = fromDate.getDate();
                LocalDate end = throughDate.getDate();
                if (start != null && end != null && start.isAfter(end)) {
                    throw new IllegalArgumentException("From date must be on or before through date.");
                }
                if (start != null || end != null) {
                    filters.add(new RowFilter<>() {
                        @Override
                        public boolean include(Entry<? extends Object, ? extends Object> entry) {
                                LocalDate date = eventDate(entry.getStringValue(0));
                                return (start == null || !date.isBefore(start))
                                    && (end == null || !date.isAfter(end));
                        }
                    });
                }
                sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
                filterError.setText(" ");
            } catch (IllegalArgumentException exception) {
                sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
                filterError.setText(exception.getMessage());
            }
        };
        DocumentListener filterListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { filter.run(); }
            @Override
            public void removeUpdate(DocumentEvent event) { filter.run(); }
            @Override
            public void changedUpdate(DocumentEvent event) { filter.run(); }
        };
        userFilter.getDocument().addDocumentListener(filterListener);
        actionFilter.getDocument().addDocumentListener(filterListener);
        fromDate.setOnChange(filter);
        throughDate.setOnChange(filter);
        JPanel filters = UiComponents.card(new BorderLayout(0, 10));
        filters.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JPanel filterFields = new JPanel(new GridLayout(2, 2, 12, 10));
        filterFields.setOpaque(false);
        filterFields.add(filterControl("User", userFilter));
        filterFields.add(filterControl("Action or detail", actionFilter));
        filterFields.add(filterControl("From (YYYY-MM-DD)", fromDate));
        filterFields.add(filterControl("To (YYYY-MM-DD)", throughDate));
        filters.add(filterFields, BorderLayout.CENTER);
        filters.add(filterError, BorderLayout.SOUTH);
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(filters, BorderLayout.NORTH);
        content.add(scrollPane, BorderLayout.CENTER);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private static JPanel filterControl(String labelText, JComponent field) {
        JPanel control = new JPanel(new BorderLayout(0, 5));
        control.setOpaque(false);
        control.add(UiComponents.fieldLabel(labelText), BorderLayout.NORTH);
        control.add(field, BorderLayout.CENTER);
        return control;
    }

    private static JTextField filterField(String tooltip) {
        JTextField field = new JTextField();
        field.setFont(UiTheme.BODY);
        field.setToolTipText(tooltip);
        field.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        return field;
    }

    private static void addTextFilter(List<RowFilter<Object, Object>> filters,
            String query, int... columns) {
        if (!query.isBlank()) {
            filters.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(query), columns));
        }
    }

    private static LocalDate eventDate(String eventTime) {
        if (eventTime.startsWith("Today,")) {
            return LocalDate.now();
        }
        if (eventTime.startsWith("Yesterday,")) {
            return LocalDate.now().minusDays(1);
        }
        return LocalDateTime.parse(eventTime, EVENT_TIME).toLocalDate();
    }
}
