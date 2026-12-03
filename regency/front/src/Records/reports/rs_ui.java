import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public final class rs_ui {
    private rs_ui() {}

    public static JPanel create(JFrame owner, PortalData data, String initialSearch,
                                Runnable onReportCreated, RbacService accessControl) {
        JPanel page = UiComponents.pageContainer();
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        JLabel count = new JLabel(data.reports().size() + " reports");
        count.setFont(UiTheme.BODY_BOLD);
        count.setForeground(UiTheme.INK);
        JPanel filters = new JPanel();
        filters.setOpaque(false);
        filters.setLayout(new javax.swing.BoxLayout(filters, javax.swing.BoxLayout.X_AXIS));
        JTextField filter = new JTextField(initialSearch, 22);
        filter.setFont(UiTheme.BODY);
        filter.setPreferredSize(new Dimension(250, 36));
        filter.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        JComboBox<String> priorityFilter = new JComboBox<>(new String[]{"All priorities", "HIGH", "MEDIUM", "LOW"});
        priorityFilter.setFont(UiTheme.BODY);
        filters.add(filter);
        filters.add(javax.swing.Box.createHorizontalStrut(10));
        filters.add(priorityFilter);
        if (accessControl.hasPermission(Permission.CREATE_REPORTS)) {
            JButton addReport = new JButton("+  New report");
            addReport.setFont(UiTheme.BODY_BOLD);
            addReport.setRolloverEnabled(true);
            filters.add(javax.swing.Box.createHorizontalStrut(10));
            filters.add(addReport);
            addReport.addActionListener(event -> showNewReportDialog(
                    owner, data, onReportCreated, accessControl));
        }
        toolbar.add(count, BorderLayout.WEST);
        toolbar.add(filters, BorderLayout.EAST);
        page.add(toolbar, BorderLayout.NORTH);

        String[] columns = {"ID", "REPORT UiTheme.TITLE", "SOURCE AGENCY", "CATEGORY", "PRIORITY", "UPDATED"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (Report report : data.reports()) {
            model.addRow(new Object[]{report.id(), report.title(), report.source(),
                    report.category(), report.priority(), report.updated()});
        }
        JTable table = new JTable(model);
        UiComponents.styleTable(table);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JLabel detailsTitle = new JLabel("Select a report to view its summary");
        detailsTitle.setFont(UiTheme.BODY_BOLD);
        detailsTitle.setForeground(UiTheme.INK);
        JTextArea details = new JTextArea("Report details will appear here.");
        details.setFont(UiTheme.BODY);
        details.setForeground(UiTheme.MUTED);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setEditable(false);
        details.setOpaque(false);
        JPanel detailCard = UiComponents.card(new BorderLayout(0, 8));
        detailCard.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        detailCard.add(detailsTitle, BorderLayout.NORTH);
        detailCard.add(details, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                int row = table.convertRowIndexToModel(table.getSelectedRow());
                Report selected = data.reports().get(row);
                detailsTitle.setText(selected.id() + "  |  " + selected.title());
                details.setText(selected.summary());
                data.recordReportViewed(selected.id());
            }
        });

        Runnable applyFilters = () -> {
            String query = filter.getText().trim();
            String selectedPriority = (String) priorityFilter.getSelectedItem();
            sorter.setRowFilter(new RowFilter<>() {
                @Override
                public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                    boolean matchesText = query.isEmpty();
                    for (int column = 0; column < entry.getValueCount() && !matchesText; column++) {
                        matchesText = String.valueOf(entry.getValue(column))
                                .toLowerCase().contains(query.toLowerCase());
                    }
                    return matchesText && ("All priorities".equals(selectedPriority)
                            || selectedPriority.equals(entry.getStringValue(4)));
                }
            });
        };
        filter.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { applyFilters.run(); }
            @Override
            public void removeUpdate(DocumentEvent event) { applyFilters.run(); }
            @Override
            public void changedUpdate(DocumentEvent event) { applyFilters.run(); } 
    
        });
        priorityFilter.addActionListener(event -> applyFilters.run());
        if (!initialSearch.isBlank()) {
            applyFilters.run();
        }

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(table), detailCard);
        split.setResizeWeight(0.72);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setOpaque(false);
        page.add(split, BorderLayout.CENTER);
        return page;
    }

    public static void showNewReportDialog(JFrame owner, PortalData data, Runnable onReportCreated,
                                           RbacService accessControl) {
        accessControl.requirePermission(Permission.CREATE_REPORTS);
        JDialog dialog = new JDialog(owner, "Create coordination report", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiTheme.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(24, 28, 16, 28));
        JTextField title = new JTextField();
        JTextField source = new JTextField();
        JComboBox<String> category = new JComboBox<>(new String[]{
                "Situation Update", "Coordination", "Resource Request", "Meeting Notes"});
        JComboBox<String> priority = new JComboBox<>(new String[]{"LOW", "MEDIUM", "HIGH"});
        JTextArea summary = new JTextArea(5, 32);
        summary.setLineWrap(true);
        summary.setWrapStyleWord(true);
        summary.setFont(UiTheme.BODY);
        summary.setForeground(UiTheme.INK);
        summary.setBorder(BorderFactory.createEmptyBorder(8, 9, 8, 9));
        JScrollPane summaryScroll = new JScrollPane(summary);
        summaryScroll.setPreferredSize(new Dimension(420, 120));
        summaryScroll.setBorder(BorderFactory.createLineBorder(UiTheme.LINE));

        styleFormField(title);
        styleFormField(source);
        styleFormField(category);
        styleFormField(priority);
        addFormRow(form, "Report title", title, 0, 0);
        addFormRow(form, "Source agency", source, 1, 0);
        addFormRow(form, "Category", category, 2, 0);
        addFormRow(form, "Priority", priority, 3, 0);
        addFormRow(form, "Summary", summaryScroll, 4, 1);

        JButton cancel = new JButton("Cancel");
        cancel.setFont(UiTheme.BODY_BOLD);
        cancel.setRolloverEnabled(true);
        JButton save = new JButton("Submit report");
        save.setFont(UiTheme.BODY_BOLD);
        save.setRolloverEnabled(true);
        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setBackground(UiTheme.WHITE);
        buttons.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.LINE),
                BorderFactory.createEmptyBorder(12, 28, 16, 28)));
        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new javax.swing.BoxLayout(right, javax.swing.BoxLayout.X_AXIS));
        right.add(cancel);
        right.add(javax.swing.Box.createHorizontalStrut(10));
        right.add(save);
        buttons.add(right, BorderLayout.EAST);
        cancel.addActionListener(event -> dialog.dispose());
        save.addActionListener(event -> {
            String reportTitle = title.getText().trim();
            String reportSource = source.getText().trim();
            String reportSummary = summary.getText().trim();
            if (reportTitle.isEmpty() || reportSource.isEmpty() || reportSummary.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Complete the title, source agency, and summary.",
                        "Required information", JOptionPane.WARNING_MESSAGE);
                return;
            }
            data.createReport(reportTitle, reportSource, (String) category.getSelectedItem(),
                    (String) priority.getSelectedItem(), reportSummary);
            dialog.dispose();
            onReportCreated.run();
        });
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(600, 540));
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private static void addFormRow(JPanel form, String labelText, JComponent field,
                                   int row, double weighty) {
        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0;
        label.gridy = row;
        label.anchor = GridBagConstraints.NORTHWEST;
        label.insets = new Insets(9, 0, 9, 16);
        form.add(UiComponents.fieldLabel(labelText), label);

        GridBagConstraints input = new GridBagConstraints();
        input.gridx = 1;
        input.gridy = row;
        input.weightx = 1;
        input.weighty = weighty;
        input.fill = weighty > 0 ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
        input.anchor = GridBagConstraints.NORTHWEST;
        input.insets = new Insets(4, 0, 9, 0);
        form.add(field, input);
    }

    private static void styleFormField(JComponent field) {
        field.setFont(UiTheme.BODY);
        field.setForeground(UiTheme.INK);
        Dimension preferred = field.getPreferredSize();
        preferred.height = 38;
        field.setPreferredSize(preferred);
    }
}
