import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

public final class dc_ui {
    private dc_ui() {}

    public static JPanel create(PortalData data, RbacService accessControl) {
        JPanel page = UiComponents.pageContainer();
        JPanel form = UiComponents.card(new BorderLayout(0, 14));
        form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)));
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        JComboBox<String> citizen = new JComboBox<>(data.citizenRecords().stream()
                .map(record -> record.recordId() + " — " + record.fullName()).toArray(String[]::new));
        JComboBox<String> documentType = new JComboBox<>(new String[]{
                "Birth record copy", "Marriage record copy", "Registry certification", "Other"});
        javax.swing.JTextField reference = new javax.swing.JTextField();
        styleField(citizen);
        styleField(documentType);
        styleField(reference);

        JCheckBox originalSeen = new JCheckBox("Original document presented (manual checklist)");
        JCheckBox readable = new JCheckBox("Document is legible (manual review only)");
        JCheckBox detailsMatch = new JCheckBox("Details match the selected sample record");
        JCheckBox requirementsComplete = new JCheckBox("Required supporting items checked (manual)");
        for (JCheckBox box : List.of(originalSeen, readable, detailsMatch, requirementsComplete)) {
            box.setOpaque(false);
            box.setFont(UiTheme.BODY);
            box.setForeground(UiTheme.INK);
        }
        JPanel checks = new JPanel();
        checks.setOpaque(false);
        checks.setLayout(new javax.swing.BoxLayout(checks, javax.swing.BoxLayout.Y_AXIS));
        checks.add(originalSeen);
        checks.add(readable);
        checks.add(detailsMatch);
        checks.add(requirementsComplete);
        addFormRow(fields, "Fictional sample record", citizen, 0, 0);
        addFormRow(fields, "Document type", documentType, 1, 0);
        addFormRow(fields, "Sample reference number", reference, 2, 0);
        addFormRow(fields, "Review checklist", checks, 3, 0);

        JTextArea preview = new JTextArea(9, 48);
        preview.setEditable(false);
        preview.setLineWrap(true);
        preview.setWrapStyleWord(true);
        preview.setFont(new java.awt.Font("Consolas", java.awt.Font.PLAIN, 12));
        preview.setText("A clearance draft will appear here after the checklist is reviewed.\n\n" +
                "This prototype cannot authenticate documents or issue an official certificate.");
        JScrollPane previewScroll = new JScrollPane(preview);
        previewScroll.setBorder(BorderFactory.createLineBorder(UiTheme.LINE));
        previewScroll.setPreferredSize(new java.awt.Dimension(700, 220));
        JButton generate = new JButton("Generate draft preview");
        generate.setFont(UiTheme.BODY_BOLD);
        generate.setRolloverEnabled(true);
        generate.setVisible(accessControl.hasPermission(Permission.GENERATE_DOCUMENT_DRAFTS));
        generate.addActionListener(event -> {
            accessControl.requirePermission(Permission.GENERATE_DOCUMENT_DRAFTS);
            String selectedCitizen = (String) citizen.getSelectedItem();
            if (reference.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(page, "Enter a sample reference number.",
                        "Reference required", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String citizenId = selectedCitizen.substring(0, selectedCitizen.indexOf(" — "));
            CitizenRecord record = data.citizenRecords().stream()
                    .filter(item -> item.recordId().equals(citizenId)).findFirst().orElseThrow();
            List<String> missing = new ArrayList<>();
            if (!originalSeen.isSelected()) missing.add("original presented");
            if (!readable.isSelected()) missing.add("legibility checked");
            if (!detailsMatch.isSelected()) missing.add("details matched");
            if (!requirementsComplete.isSelected()) missing.add("supporting items checked");
            String outcome = missing.isEmpty() ? "CHECKLIST COMPLETE — MANUAL REVIEW STILL REQUIRED"
                    : "INCOMPLETE — " + String.join(", ", missing);
            preview.setText("SAMPLE CLEARANCE REVIEW — NOT AN OFFICIAL DOCUMENT\n"
                    + "Reference: " + reference.getText().trim() + "\n"
                    + "Record: " + record.recordId() + " / " + record.fullName() + "\n"
                    + "Document type: " + documentType.getSelectedItem() + "\n"
                    + "Review date: " + LocalDate.now() + "\n"
                    + "Checklist: " + outcome + "\n\n"
                    + "This is an unverified draft generated by a prototype. It is not a clearance, "
                    + "certificate, proof of identity, or confirmation of document authenticity. "
                    + "An authorized officer must independently verify all originals and approve any official document.");
            data.recordDocumentDraftGenerated(reference.getText().trim());
        });

        form.add(fields, BorderLayout.NORTH);
        form.add(previewScroll, BorderLayout.CENTER);
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(generate, BorderLayout.EAST);
        form.add(actions, BorderLayout.SOUTH);
        page.add(form, BorderLayout.CENTER);
        return page;
    }

    private static void addFormRow(JPanel form, String labelText, JComponent field,
                                   int row, double weighty) {
        GridBagConstraints label = new GridBagConstraints();
        label.gridx = 0;
        label.gridy = row;
        label.anchor = GridBagConstraints.NORTHWEST;
        label.insets = new Insets(8, 0, 8, 18);
        form.add(UiComponents.fieldLabel(labelText), label);

        GridBagConstraints input = new GridBagConstraints();
        input.gridx = 1;
        input.gridy = row;
        input.weightx = 1;
        input.weighty = weighty;
        input.fill = weighty > 0 ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
        input.anchor = GridBagConstraints.NORTHWEST;
        input.insets = new Insets(3, 0, 8, 0);
        form.add(field, input);
    }

    private static void styleField(JComponent field) {
        field.setFont(UiTheme.BODY);
        field.setForeground(UiTheme.INK);
        java.awt.Dimension size = field.getPreferredSize();
        size.height = 38;
        field.setPreferredSize(size);
    }
}
