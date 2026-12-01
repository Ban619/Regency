import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public final class ActivityLogScreen {
    private ActivityLogScreen() {}

    public static JPanel create(List<AuditEvent> events) {
        JPanel page = UiComponents.pageContainer();
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiComponents.sectionHeading("Activity Logs",
                "Review when actions happened, who performed them, and their related details"),
                BorderLayout.WEST);
        page.add(header, BorderLayout.NORTH);
        JTextField search = new JTextField();
        search.setFont(UiTheme.BODY);
        search.setToolTipText("Filter activity by time, user, action, or detail");
        search.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(8, 10, 8, 10)));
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
        table.setRowHeight(48);
        table.setPreferredScrollableViewportSize(new Dimension(800,
                table.getRowHeight() * Math.max(1, events.size())));
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(javax.swing.BorderFactory.createLineBorder(UiTheme.LINE));
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        search.getDocument().addDocumentListener(new DocumentListener() {
            private void filter() {
                String value = search.getText().trim();
                sorter.setRowFilter(value.isEmpty() ? null
                        : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(value)));
            }
            @Override
            public void insertUpdate(DocumentEvent event) { filter(); }
            @Override
            public void removeUpdate(DocumentEvent event) { filter(); }
            @Override
            public void changedUpdate(DocumentEvent event) { filter(); }
        });
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(search, BorderLayout.NORTH);
        content.add(scrollPane, BorderLayout.CENTER);
        page.add(content, BorderLayout.CENTER);
        return page;
    }
}
