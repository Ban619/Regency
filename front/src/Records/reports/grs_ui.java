import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.DefaultComboBoxModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public final class grs_ui {
    private grs_ui() {}

    public static JPanel create(PublicReportService reports, String guestName, Runnable onSubmitted) {
        JPanel page = UiComponents.pageContainer();
        page.add(UiComponents.sectionHeading("Submit a report",
                "Tell the agency about an issue, service problem, safety concern, suggestion, or other matter."),
                BorderLayout.NORTH);
        JPanel card = UiComponents.card(new BorderLayout(0, 14));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(18, 22, 18, 22)));
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 12));
        fields.setOpaque(false);
        JTextField title = new JTextField();
        JComboBox<String> category = new JComboBox<>(PublicReportService.categories().toArray(String[]::new));
        JComboBox<String> location = searchableBarangayCombo();
        JTextField contact = new JTextField();
        JTextArea details = new JTextArea(7, 30);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        fields.add(label("Report title"));
        fields.add(title);
        fields.add(label("What is this report about?"));
        fields.add(category);
        fields.add(label("Barangay or location"));
        fields.add(location);
        fields.add(label("Contact information (optional)"));
        fields.add(contact);
        fields.add(label("Describe the issue or report"));
        fields.add(new JScrollPane(details));

        javax.swing.JButton submit = UiComponents.creationButton("+  Submit report");
        submit.addActionListener(event -> {
            try {
                PublicReport report = reports.submit(title.getText(),
                        (String) category.getSelectedItem(), locationEditorText(location),
                        details.getText(), contact.getText(), guestName);
                showSubmittedDialog(page, report);
                title.setText("");
                location.setSelectedIndex(-1);
                ((JTextField) location.getEditor().getEditorComponent()).setText("");
                contact.setText("");
                details.setText("");
                onSubmitted.run();
            } catch (IllegalArgumentException | SecurityException exception) {
                showError(page, exception.getMessage());
            } catch (IOException exception) {
                showError(page, "The report could not be saved: " + exception.getMessage());
            }
        });

        JLabel note = new JLabel("Reports are received and processed by Members.");
        note.setFont(UiTheme.SMALL);
        note.setForeground(UiTheme.MUTED);
        note.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setOpaque(false);
        actions.add(note, BorderLayout.CENTER);
        actions.add(submit, BorderLayout.EAST);
        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private static JLabel label(String text) {
        JLabel label = UiComponents.fieldLabel(text);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private static void showSubmittedDialog(JPanel parent, PublicReport report) {
        JTextField reference = new JTextField(report.reference(), 20);
        reference.setEditable(false);
        reference.selectAll();
        JLabel copyStatus = new JLabel("Save this reference to check your report.");
        JPanel message = new JPanel(new BorderLayout(0, 8));
        message.add(new JLabel("Your report was sent to the Member review queue."),
                BorderLayout.NORTH);
        message.add(reference, BorderLayout.CENTER);
        message.add(copyStatus, BorderLayout.SOUTH);
        Object[] options = {"Copy reference", "Done"};
        while (true) {
            int choice = JOptionPane.showOptionDialog(parent, message, "Report submitted",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                    null, options, options[1]);
            if (choice != 0) {
                return;
            }
            try {
                copyReferenceToClipboard(Toolkit.getDefaultToolkit().getSystemClipboard(),
                        report.reference());
                copyStatus.setText("Reference copied to clipboard.");
            } catch (IllegalStateException | SecurityException exception) {
                copyStatus.setText("Copy unavailable. Select and copy the reference manually.");
            }
        }
    }

    static void copyReferenceToClipboard(java.awt.datatransfer.Clipboard clipboard,
            String reference) {
        clipboard.setContents(new StringSelection(reference), null);
    }

    private static JComboBox<String> searchableBarangayCombo() {
        List<String> barangays = CdoBarangays.all();
        JComboBox<String> combo = new JComboBox<>(barangays.toArray(String[]::new));
        combo.setEditable(true);
        JTextField editor = (JTextField) combo.getEditor().getEditorComponent();
        final boolean[] updating = {false};
        editor.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { filter(); }

            @Override
            public void removeUpdate(DocumentEvent event) { filter(); }

            @Override
            public void changedUpdate(DocumentEvent event) { filter(); }

            private void filter() {
                if (updating[0]) {
                    return;
                }
                SwingUtilities.invokeLater(this::applyFilter);
            }

            private void applyFilter() {
                if (updating[0]) {
                    return;
                }
                updating[0] = true;
                try {
                    String text = editor.getText();
                    int caretDot = editor.getCaret().getDot();
                    int caretMark = editor.getCaret().getMark();
                    String query = text.trim().toLowerCase(Locale.ROOT);
                    List<String> matches = query.isEmpty()
                            ? barangays
                            : barangays.stream()
                                    .filter(name -> name.toLowerCase(Locale.ROOT).contains(query))
                                    .toList();
                    combo.setModel(new DefaultComboBoxModel<>(matches.toArray(String[]::new)));
                    editor.setText(text);
                    editor.setCaretPosition(Math.min(caretMark, text.length()));
                    editor.moveCaretPosition(Math.min(caretDot, text.length()));
                    if (!matches.isEmpty() && combo.isShowing()) {
                        combo.showPopup();
                    }
                } finally {
                    updating[0] = false;
                }
            }
        });
        return combo;
    }

    private static String locationEditorText(JComboBox<String> location) {
        Object item = location.getEditor().getItem();
        return item == null ? "" : item.toString();
    }

    private static void showError(JPanel parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Report not submitted",
                JOptionPane.ERROR_MESSAGE);
    }
}
