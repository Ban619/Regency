import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public final class dc_ui {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm").withZone(ZoneId.systemDefault());
    private static final ManagedDocument.Status[] REVIEW_STATUSES =
            ManagedDocument.Status.values();

    private dc_ui() {}

    public static JPanel create(LocalDocumentService documents, RbacService accessControl,
            String username, Runnable onChanged) {
        JPanel page = UiComponents.pageContainer();
        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setOpaque(false);
        header.add(UiComponents.sectionHeading("Documents",
                "Internal document intake and review workflow"), BorderLayout.WEST);
        if (accessControl.hasPermission(Permission.MANAGE_DOCUMENTS)) {
            JButton upload = UiComponents.primaryButton("+ Upload document");
            upload.addActionListener(event -> uploadDocument(page, documents, username, onChanged));
            header.add(upload, BorderLayout.EAST);
        }
        page.add(header, BorderLayout.NORTH);

        JLabel warning = new JLabel(
                "Local development storage is not encrypted. Internal workflow only; no authenticity check or official issuance.");
        warning.setFont(UiTheme.SMALL);
        warning.setForeground(new java.awt.Color(145, 75, 35));

        DefaultTableModel model = new DefaultTableModel(new String[]{
                "CASE REFERENCE", "APPLICANT", "DOCUMENT TYPE", "FILE", "RECEIVED", "STATUS"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (ManagedDocument document : documents.documents()) {
            model.addRow(toRow(document));
        }
        JTable table = new JTable(model);
        UiComponents.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JTextArea notes = new JTextArea(3, 32);
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        notes.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        JComboBox<ManagedDocument.Status> status = new JComboBox<>(REVIEW_STATUSES);
        JButton open = UiComponents.secondaryButton("Open attachment");
        JButton save = UiComponents.primaryButton("Save review");
        boolean canManage = accessControl.hasPermission(Permission.MANAGE_DOCUMENTS);
        status.setEnabled(canManage);
        notes.setEditable(canManage);
        save.setEnabled(false);
        save.setVisible(canManage);
        open.setEnabled(false);

        Runnable selectCurrent = () -> {
            int selected = table.getSelectedRow();
            if (selected < 0) {
                notes.setText("");
                save.setEnabled(false);
                open.setEnabled(false);
                return;
            }
            int modelRow = table.convertRowIndexToModel(selected);
            ManagedDocument document = documents.documents().get(modelRow);
            notes.setText(document.reviewNote());
            status.setSelectedItem(document.status());
            save.setEnabled(canManage);
            open.setEnabled(true);
        };
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                selectCurrent.run();
            }
        });

        open.addActionListener(event -> {
            ManagedDocument document = selectedDocument(table, documents);
            if (document == null) {
                return;
            }
            Path attachment = documents.attachmentPath(document);
            if (!Files.isRegularFile(attachment)) {
                JOptionPane.showMessageDialog(page, "The stored attachment file is missing.",
                        "Attachment unavailable", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (!Desktop.isDesktopSupported()
                    || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                JOptionPane.showMessageDialog(page, "This system cannot open attachments directly.",
                        "Open unavailable", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            try {
                Desktop.getDesktop().open(attachment.toFile());
            } catch (IOException exception) {
                JOptionPane.showMessageDialog(page,
                        "The attachment could not be opened: " + exception.getMessage(),
                        "Open failed", JOptionPane.ERROR_MESSAGE);
            }
        });

        save.addActionListener(event -> {
            ManagedDocument document = selectedDocument(table, documents);
            if (document == null) {
                return;
            }
            try {
                documents.updateReview(document.id(),
                        (ManagedDocument.Status) status.getSelectedItem(), notes.getText());
                onChanged.run();
            } catch (IOException | IllegalArgumentException | SecurityException exception) {
                JOptionPane.showMessageDialog(page, exception.getMessage(),
                        "Review not saved", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel review = new JPanel(new BorderLayout(8, 8));
        review.setBackground(UiTheme.WHITE);
        review.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JPanel controls = new JPanel(new GridLayout(0, 2, 8, 6));
        controls.setOpaque(false);
        controls.add(UiComponents.fieldLabel("Review status"));
        controls.add(status);
        controls.add(UiComponents.fieldLabel("Internal review note"));
        controls.add(new JScrollPane(notes));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(open);
        if (canManage) {
            actions.add(save);
        }
        review.add(controls, BorderLayout.CENTER);
        review.add(actions, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(warning, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(review, BorderLayout.SOUTH);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private static Object[] toRow(ManagedDocument document) {
        return new Object[]{
                document.caseReference().isBlank() ? "—" : document.caseReference(),
                document.applicantName(),
                document.documentType(),
                document.originalFileName(),
                DATE_FORMAT.format(document.submittedAt()),
                document.status().label()
        };
    }

    private static ManagedDocument selectedDocument(JTable table, LocalDocumentService documents) {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            return null;
        }
        return documents.documents().get(table.convertRowIndexToModel(selected));
    }

    private static void uploadDocument(JPanel parent, LocalDocumentService documents,
            String username, Runnable onChanged) {
        JTextField applicant = new JTextField(22);
        JTextField reference = new JTextField(22);
        JComboBox<String> type = new JComboBox<>(new String[]{
                "Birth record copy", "Marriage record copy", "Death record copy",
                "Registry certification", "Other supporting document"
        });
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.add(UiComponents.fieldLabel("Applicant name"));
        form.add(applicant);
        form.add(UiComponents.fieldLabel("Case reference (optional)"));
        form.add(reference);
        form.add(UiComponents.fieldLabel("Document type"));
        form.add(type);
        int result = JOptionPane.showConfirmDialog(parent, form, "Upload document details",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select document attachment (PDF, PNG, JPG, JPEG; max 25 MB)");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Documents (PDF, PNG, JPG, JPEG)", "pdf", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            documents.addDocument(applicant.getText(), reference.getText(),
                    (String) type.getSelectedItem(), chooser.getSelectedFile().toPath(), username);
            onChanged.run();
        } catch (IOException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(parent, exception.getMessage(),
                    "Document not uploaded", JOptionPane.ERROR_MESSAGE);
        }
    }
}
