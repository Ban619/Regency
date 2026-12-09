import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public final class cr_ui {
    private cr_ui() {}

    public static JPanel create(PortalData data, boolean canCreateRecords, Runnable onChanged) {
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setBackground(UiTheme.CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setOpaque(false);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new javax.swing.BoxLayout(heading, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Civil Registry");
        title.setFont(new Font("Segoe UI", Font.BOLD, 30));
        title.setForeground(Color.BLACK);
        JLabel subtitle = new JLabel("Records registered");
        subtitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        subtitle.setForeground(Color.BLACK);
        heading.add(title);
        heading.add(subtitle);
        header.add(heading, BorderLayout.WEST);
        if (canCreateRecords) {
            JButton add = UiComponents.creationButton("+  Add record");
            add.addActionListener(event -> addRecord(data, onChanged));
            header.add(add, BorderLayout.EAST);
        }
        page.add(header, BorderLayout.NORTH);

        JTextField search = new JTextField();
        search.setFont(UiTheme.BODY);
        search.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        search.setToolTipText("Search citizen records");
        String[] columns = {"RECORD ID", "FULL NAME", "RECORD TYPE", "DATE RECORDED", "STATUS"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        for (CitizenRecord record : data.citizenRecords()) {
            model.addRow(toRow(record));
        }
        JTable table = new JTable(model);
        UiComponents.styleTable(table);
        table.setRowHeight(29);
        table.getTableHeader().setPreferredSize(new java.awt.Dimension(0, 30));
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        search.getDocument().addDocumentListener(new DocumentListener() {
            private void filter() {
                String query = search.getText().trim();
                sorter.setRowFilter(query.isEmpty() ? null : RowFilter.regexFilter(
                        "(?i)" + java.util.regex.Pattern.quote(query)));
            }
            @Override
            public void insertUpdate(DocumentEvent event) { filter(); }
            @Override
            public void removeUpdate(DocumentEvent event) { filter(); }
            @Override
            public void changedUpdate(DocumentEvent event) { filter(); }
        });

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.add(search, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        JLabel notice = new JLabel("Records are fictional samples, kept only in memory for this session.");
        notice.setFont(UiTheme.SMALL);
        notice.setForeground(UiTheme.MUTED);
        content.add(notice, BorderLayout.SOUTH);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private static Object[] toRow(CitizenRecord record) {
        String recordId = record.recordId();
        if (recordId.startsWith("SAMPLE-")) {
            recordId = recordId.substring("SAMPLE-".length());
        }
        String status = record.status();
        if (status.endsWith(" (SAMPLE)")) {
            status = status.substring(0, status.length() - " (SAMPLE)".length());
        }
        return new Object[]{recordId, record.fullName(), record.recordType(),
                record.dateRecorded(), status};
    }

    private static void addRecord(PortalData data, Runnable onChanged) {
        JTextField name = new JTextField(22);
        JComboBox<String> type = new JComboBox<>(new String[]{
                "Birth record", "Marriage record", "Death record", "Other registry record"});
        JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 10, 12));
        form.add(UiComponents.fieldLabel("Sample name"));
        form.add(name);
        form.add(UiComponents.fieldLabel("Record type"));
        form.add(type);
        int result = JOptionPane.showConfirmDialog(null, form, "Add synthetic registry record",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        if (name.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(null, "Enter a sample name to create the record.",
                    "Name required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        data.addCitizenRecord(name.getText().trim(), (String) type.getSelectedItem());
        onChanged.run();
    }
}
