import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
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
        DatePicker fromDate = new DatePicker();
        DatePicker throughDate = new DatePicker();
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
            try {
                LocalDate start = fromDate.getDate();
                LocalDate end = throughDate.getDate();
                if (start != null && end != null && start.isAfter(end)) {
                    throw new IllegalArgumentException("From date must be on or before through date.");
                }
                List<RowFilter<Object, Object>> filters = new ArrayList<>();
                addTextFilter(filters, userFilter.getText(), 1);
                addTextFilter(filters, actionFilter.getText(), 2, 3);
                if (start != null || end != null) {
                    filters.add(new RowFilter<>() {
                        @Override
                        public boolean include(Entry<? extends Object, ? extends Object> entry) {
                            LocalDate eventDate = LocalDateTime.parse(
                                    entry.getStringValue(0), EVENT_TIME).toLocalDate();
                            return (start == null || !eventDate.isBefore(start))
                                    && (end == null || !eventDate.isAfter(end));
                        }
                    });
                }
                sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
                filterError.setText(" ");
            } catch (IllegalArgumentException exception) {
                sorter.setRowFilter(null);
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

    private static final class DatePicker extends JPanel {
        private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
        private static final DateTimeFormatter MONTH_LABEL =
                DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
        private static final String[] WEEKDAYS = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};

        private final JTextField display = new JTextField();
        private LocalDate date;
        private Runnable onChange = () -> {};

        private DatePicker() {
            super(new BorderLayout());
            setOpaque(false);
            display.setFont(UiTheme.BODY);
            display.setEditable(false);
            display.setFocusable(false);
            display.setToolTipText("Choose a date from the calendar");
            display.setBackground(new Color(238, 240, 242));
            display.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiTheme.LINE),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));

            JButton calendarButton = new JButton(new CalendarIcon());
            calendarButton.setFont(UiTheme.BODY);
            calendarButton.setForeground(UiTheme.INK);
            calendarButton.setBackground(UiTheme.WHITE);
            calendarButton.setFocusPainted(false);
            calendarButton.setToolTipText("Open calendar");
            calendarButton.getAccessibleContext().setAccessibleName("Open calendar");
            calendarButton.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiTheme.LINE),
                    BorderFactory.createEmptyBorder(8, 9, 8, 9)));
            calendarButton.addActionListener(event -> showCalendar(calendarButton));
            add(display, BorderLayout.CENTER);
            add(calendarButton, BorderLayout.EAST);
        }

        private LocalDate getDate() {
            return date;
        }

        private void setOnChange(Runnable onChange) {
            this.onChange = onChange;
        }

        private void showCalendar(JButton calendarButton) {
            LocalDate visibleMonth = date == null ? LocalDate.now() : date;
            showCalendar(calendarButton, visibleMonth.withDayOfMonth(1));
        }

        private void showCalendar(JButton calendarButton, LocalDate month) {
            JPopupMenu popup = new JPopupMenu();
            JPanel calendar = new JPanel(new BorderLayout(0, 8));
            calendar.setBackground(UiTheme.WHITE);
            calendar.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

            JButton previous = new JButton("<");
            JButton next = new JButton(">");
            JLabel monthLabel = new JLabel(month.format(MONTH_LABEL), JLabel.CENTER);
            monthLabel.setFont(UiTheme.BODY_BOLD);
            JPanel monthNavigation = new JPanel(new BorderLayout(8, 0));
            monthNavigation.setOpaque(false);
            monthNavigation.add(previous, BorderLayout.WEST);
            monthNavigation.add(monthLabel, BorderLayout.CENTER);
            monthNavigation.add(next, BorderLayout.EAST);
            previous.addActionListener(event -> {
                popup.setVisible(false);
                showCalendar(calendarButton, month.minusMonths(1));
            });
            next.addActionListener(event -> {
                popup.setVisible(false);
                showCalendar(calendarButton, month.plusMonths(1));
            });

            JPanel days = new JPanel(new GridLayout(0, 7, 2, 2));
            days.setOpaque(false);
            for (String weekday : WEEKDAYS) {
                JLabel heading = new JLabel(weekday, JLabel.CENTER);
                heading.setFont(UiTheme.SMALL);
                heading.setForeground(UiTheme.MUTED);
                days.add(heading);
            }
            int leadingDays = month.getDayOfWeek().getValue() % DayOfWeek.SUNDAY.getValue();
            for (int blank = 0; blank < leadingDays; blank++) {
                days.add(new JLabel());
            }
            int daysInMonth = month.lengthOfMonth();
            for (int day = 1; day <= daysInMonth; day++) {
                LocalDate selectedDate = month.withDayOfMonth(day);
                JButton dayButton = new JButton(Integer.toString(day));
                dayButton.setFont(UiTheme.BODY);
                dayButton.setPreferredSize(new Dimension(42, 32));
                dayButton.setMargin(new java.awt.Insets(0, 0, 0, 0));
                dayButton.setFocusPainted(false);
                dayButton.setOpaque(true);
                dayButton.setBackground(selectedDate.equals(date) ? UiTheme.TEAL : UiTheme.WHITE);
                dayButton.setForeground(selectedDate.equals(date) ? UiTheme.WHITE : UiTheme.INK);
                dayButton.addActionListener(event -> {
                    date = selectedDate;
                    display.setText(date.format(DISPLAY_DATE));
                    popup.setVisible(false);
                    onChange.run();
                });
                days.add(dayButton);
            }

            JButton clear = UiComponents.textButton("Clear date");
            clear.addActionListener(event -> {
                date = null;
                display.setText("");
                popup.setVisible(false);
                onChange.run();
            });
            JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            footer.setOpaque(false);
            footer.add(clear);

            calendar.add(monthNavigation, BorderLayout.NORTH);
            calendar.add(days, BorderLayout.CENTER);
            calendar.add(footer, BorderLayout.SOUTH);
            popup.add(calendar);
            popup.show(calendarButton, 0, calendarButton.getHeight());
        }
    }

    private static final class CalendarIcon implements Icon {
        private static final int SIZE = 14;

        @Override
        public int getIconWidth() {
            return SIZE;
        }

        @Override
        public int getIconHeight() {
            return SIZE;
        }

        @Override
        public void paintIcon(java.awt.Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.setColor(UiTheme.INK);
                g.setStroke(new BasicStroke(1.2f));
                g.drawRoundRect(1, 2, 11, 10, 2, 2);
                g.drawLine(1, 5, 12, 5);
                g.drawLine(4, 0, 4, 4);
                g.drawLine(9, 0, 9, 4);
                g.fillRect(4, 7, 2, 2);
                g.fillRect(8, 7, 2, 2);
            } finally {
                g.dispose();
            }
        }
    }

    private static void addTextFilter(List<RowFilter<Object, Object>> filters,
            String query, int... columns) {
        if (!query.isBlank()) {
            filters.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(query), columns));
        }
    }
}
