import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

public final class DatePickerField extends JPanel {
    private static final DateTimeFormatter MONTH_LABEL =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final String[] WEEKDAYS = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};

    private final DateTimeFormatter displayDateFormatter;
    private final JLabel display = new JLabel(" ", JLabel.LEADING);
    private LocalDate date;
    private Runnable onChange = () -> {};

    public DatePickerField(DateTimeFormatter displayDateFormatter) {
        super(new BorderLayout());
        this.displayDateFormatter = displayDateFormatter;
        setOpaque(false);
        display.setFont(UiTheme.BODY);
        display.setOpaque(true);
        display.setToolTipText("Choose a date from the calendar");
        display.setBackground(new Color(238, 240, 242));
        display.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        display.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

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
        display.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                showCalendar(calendarButton);
            }
        });
        add(display, BorderLayout.CENTER);
        add(calendarButton, BorderLayout.WEST);
    }

    public LocalDate getDate() {
        String value = display.getText().trim();
        return value.isEmpty() ? null : LocalDate.parse(value, displayDateFormatter);
    }

    public String getText() {
        return display.getText();
    }

    public void setDate(LocalDate date) {
        this.date = date;
        display.setText(date == null ? "" : date.format(displayDateFormatter));
        onChange.run();
    }

    public void setOnChange(Runnable onChange) {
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
                setDate(selectedDate);
                popup.setVisible(false);
            });
            days.add(dayButton);
        }

        JButton clear = UiComponents.textButton("Clear date");
        clear.addActionListener(event -> {
            setDate(null);
            popup.setVisible(false);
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
}