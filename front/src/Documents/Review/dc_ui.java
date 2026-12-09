import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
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
        List<ManagedDocument> documentList = documents.documents();
        boolean canManage = accessControl.hasPermission(Permission.MANAGE_DOCUMENTS);
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setBackground(UiTheme.CANVAS);
        page.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 4));
        heading.setOpaque(false);
        JLabel title = new JLabel("Documents");
        title.setFont(UiTheme.TITLE);
        title.setForeground(UiTheme.INK);
        JLabel subtitle = new JLabel("Review internal document submissions and attachments");
        subtitle.setFont(UiTheme.SMALL);
        subtitle.setForeground(UiTheme.MUTED);
        heading.add(title);
        heading.add(subtitle);
        header.add(heading, BorderLayout.WEST);
        if (canManage) {
            JButton upload = UiComponents.creationButton("+  Upload document");
            upload.setToolTipText("Choose a PDF or image to add to document review");
            upload.addActionListener(event -> uploadDocument(page, documents, username, onChanged));
            header.add(upload, BorderLayout.EAST);
        }
        page.add(header, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(new String[]{
                "CASE REFERENCE", "APPLICANT", "DOCUMENT TYPE", "FILE", "RECEIVED", "STATUS"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (ManagedDocument document : documentList) {
            model.addRow(toRow(document));
        }
        JTable table = new JTable(model) {
            @Override
            protected void processMouseEvent(MouseEvent event) {
                if (event.getID() == MouseEvent.MOUSE_PRESSED
                        && SwingUtilities.isLeftMouseButton(event)) {
                    int clickedRow = rowAtPoint(event.getPoint());
                    if (clickedRow >= 0 && isRowSelected(clickedRow)) {
                        clearSelection();
                        return;
                    }
                }
                super.processMouseEvent(event);
            }
        };
        UiComponents.styleTable(table);
        table.setRowHeight(36);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setPreferredWidth(130);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(165);
        table.getColumnModel().getColumn(3).setPreferredWidth(230);
        table.getColumnModel().getColumn(4).setPreferredWidth(155);
        table.getColumnModel().getColumn(5).setPreferredWidth(120);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JTextField search = new JTextField(22);
        search.setFont(UiTheme.BODY);
        search.setPreferredSize(new Dimension(250, 36));
        search.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        search.setToolTipText("Search case reference, applicant, type, filename, or status");
        String[] statuses = new String[REVIEW_STATUSES.length + 1];
        statuses[0] = "All Status";
        for (int index = 0; index < REVIEW_STATUSES.length; index++) {
            statuses[index + 1] = displayStatus(REVIEW_STATUSES[index]);
        }
        JComboBox<String> statusFilter = new JComboBox<>(statuses);
        statusFilter.setFont(UiTheme.BODY);
        JLabel resultCount = new JLabel();
        resultCount.setFont(UiTheme.SMALL);
        resultCount.setForeground(UiTheme.MUTED);
        Runnable applyFilters = () -> {
            List<RowFilter<Object, Object>> filters = new ArrayList<>();
            String query = search.getText().trim();
            if (!query.isEmpty()) {
                filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(query)));
            }
            String selectedStatus = (String) statusFilter.getSelectedItem();
            if (selectedStatus != null && !selectedStatus.equals("All Status")) {
                filters.add(RowFilter.regexFilter(
                        "^" + Pattern.quote(selectedStatus) + "$", 5));
            }
            sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
            resultCount.setText("Showing " + table.getRowCount() + " of " + documentList.size());
        };
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { applyFilters.run(); }
            @Override
            public void removeUpdate(DocumentEvent event) { applyFilters.run(); }
            @Override
            public void changedUpdate(DocumentEvent event) { applyFilters.run(); }
        });
        statusFilter.addActionListener(event -> applyFilters.run());
        applyFilters.run();

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(UiComponents.fieldLabel("Search"));
        toolbar.add(search);
        toolbar.add(UiComponents.fieldLabel("Status"));
        toolbar.add(statusFilter);
        toolbar.add(resultCount);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UiTheme.LINE));
        tableScroll.getViewport().setBackground(UiTheme.WHITE);
        JPanel tablePanel = new JPanel(new BorderLayout(0, 8));
        tablePanel.setOpaque(false);
        tablePanel.add(toolbar, BorderLayout.NORTH);
        tablePanel.add(tableScroll, BorderLayout.CENTER);

        JTextArea notes = new JTextArea(3, 32);
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        notes.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        JComboBox<ManagedDocument.Status> status = new JComboBox<>(REVIEW_STATUSES);
        status.setFont(UiTheme.BODY);
        status.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                setText(value instanceof ManagedDocument.Status selectedStatus
                        ? displayStatus(selectedStatus) : "");
                return this;
            }
        });
        JButton open = UiComponents.secondaryButton("Open attachment");
        JButton save = UiComponents.primaryButton("Save review");
        status.setEnabled(false);
        notes.setEditable(false);
        save.setEnabled(false);
        save.setVisible(canManage);
        open.setEnabled(false);
        JLabel selectedTitle = new JLabel("Select a document to review");
        selectedTitle.setFont(UiTheme.BODY_BOLD);
        selectedTitle.setForeground(UiTheme.INK);
        JLabel selectedDetails = new JLabel(" ");
        selectedDetails.setFont(UiTheme.SMALL);
        selectedDetails.setForeground(UiTheme.MUTED);
        JPanel review = new JPanel(new BorderLayout(10, 8));
        review.setVisible(false);

        Runnable selectCurrent = () -> {
            int selected = table.getSelectedRow();
            if (selected < 0) {
                selectedTitle.setText("Select a document to review");
                selectedDetails.setText(" ");
                notes.setText("");
                status.setEnabled(false);
                notes.setEditable(false);
                save.setEnabled(false);
                open.setEnabled(false);
                review.setVisible(false);
                if (review.getParent() != null) {
                    review.getParent().revalidate();
                    review.getParent().repaint();
                }
                return;
            }
            int modelRow = table.convertRowIndexToModel(selected);
            ManagedDocument document = documentList.get(modelRow);
            selectedTitle.setText(document.documentType() + " | " + document.applicantName());
            selectedDetails.setText((document.caseReference().isBlank()
                    ? "No case reference" : document.caseReference())
                    + " | " + document.originalFileName());
            selectedDetails.setToolTipText(document.originalFileName());
            notes.setText(document.reviewNote());
            status.setSelectedItem(document.status());
            status.setEnabled(canManage);
            notes.setEditable(canManage);
            save.setEnabled(canManage);
            open.setEnabled(true);
            review.setVisible(true);
            if (review.getParent() != null) {
                review.getParent().revalidate();
                review.getParent().repaint();
            }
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

            JPanel reviewHeading = new JPanel(new GridLayout(0, 1, 0, 3));
            reviewHeading.setOpaque(false);
            reviewHeading.add(selectedTitle);
            reviewHeading.add(selectedDetails);
            JPanel reviewFields = new JPanel(new GridLayout(1, 2, 12, 0));
            reviewFields.setOpaque(false);
            JPanel statusField = new JPanel(new GridLayout(0, 1, 0, 5));
            statusField.setOpaque(false);
            statusField.add(UiComponents.fieldLabel("Review status"));
            statusField.add(status);
            JPanel noteField = new JPanel(new BorderLayout(0, 5));
            noteField.setOpaque(false);
            noteField.add(UiComponents.fieldLabel("Internal review note"), BorderLayout.NORTH);
            noteField.add(new JScrollPane(notes), BorderLayout.CENTER);
            reviewFields.add(statusField);
            reviewFields.add(noteField);

        review.setBackground(UiTheme.WHITE);
        review.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(open);
        if (canManage) {
            actions.add(save);
        }
            review.add(reviewHeading, BorderLayout.NORTH);
            review.add(reviewFields, BorderLayout.CENTER);
        review.add(actions, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
            JPanel workArea = new JPanel(new BorderLayout(0, 10));
            workArea.setOpaque(false);
            workArea.add(tablePanel, BorderLayout.CENTER);
            workArea.add(review, BorderLayout.SOUTH);
            content.add(workArea, BorderLayout.CENTER);
        page.add(content, BorderLayout.CENTER);

            long received = documentList.stream()
                .filter(document -> document.status() == ManagedDocument.Status.RECEIVED).count();
            long underReview = documentList.stream()
                .filter(document -> document.status() == ManagedDocument.Status.UNDER_REVIEW).count();
            long needsInformation = documentList.stream()
                .filter(document -> document.status() == ManagedDocument.Status.NEEDS_INFORMATION).count();
            long completed = documentList.stream()
                .filter(document -> document.status() == ManagedDocument.Status.COMPLETED).count();
            JPanel summary = new JPanel(new GridLayout(1, 4, 10, 0));
            summary.setOpaque(false);
            summary.add(metric(Long.toString(received), "Received", UiTheme.TEAL));
            summary.add(metric(Long.toString(underReview), "Under Review", new Color(184, 126, 48)));
            summary.add(metric(Long.toString(needsInformation), "Lackings",
                new Color(177, 91, 73)));
            summary.add(metric(Long.toString(completed), "Completed", UiTheme.INK));
            page.add(summary, BorderLayout.SOUTH);
        return page;
    }

            private static JPanel metric(String value, String label, Color valueColor) {
            JPanel panel = new JPanel(new BorderLayout(0, 4));
            panel.setBackground(UiTheme.WHITE);
            panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            JLabel number = new JLabel(value);
            number.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 19));
            number.setForeground(valueColor);
            JLabel description = new JLabel(label);
            description.setFont(UiTheme.SMALL);
            description.setForeground(UiTheme.MUTED);
            panel.add(number, BorderLayout.CENTER);
            panel.add(description, BorderLayout.SOUTH);
            return panel;
            }

    private static Object[] toRow(ManagedDocument document) {
        return new Object[]{
                document.caseReference().isBlank() ? "—" : document.caseReference(),
                document.applicantName(),
                document.documentType(),
                document.originalFileName(),
                DATE_FORMAT.format(document.submittedAt()),
                displayStatus(document.status())
        };
    }

    private static String displayStatus(ManagedDocument.Status status) {
        return switch (status) {
            case RECEIVED -> "Received";
            case UNDER_REVIEW -> "Under Review";
            case NEEDS_INFORMATION -> "Lackings";
            case COMPLETED -> "Completed";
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
        uploadDocument(parent, documents, username, "", "", false, onChanged);
        }

        public static void uploadDocumentForRequest(JPanel parent, LocalDocumentService documents,
            String username, String applicantName, String requestReference, Runnable onChanged) {
        uploadDocument(parent, documents, username, applicantName, requestReference, true, onChanged);
        }

        private static void uploadDocument(JPanel parent, LocalDocumentService documents,
            String username, String applicantName, String requestReference, boolean linkedToRequest,
            Runnable onChanged) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select document attachment (PDF, PNG, JPG, JPEG; max 25 MB)");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Documents (PDF, PNG, JPG, JPEG)", "pdf", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        JTextField applicant = new JTextField(22);
        JTextField reference = new JTextField(22);
        applicant.setText(applicantName);
        reference.setText(requestReference);
        applicant.setEditable(!linkedToRequest);
        reference.setEditable(!linkedToRequest);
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
        try {
            documents.addDocument(applicant.getText(), reference.getText(),
                    (String) type.getSelectedItem(), chooser.getSelectedFile().toPath(), username);
            JOptionPane.showMessageDialog(parent, "Document uploaded and added to the review list.",
                    "Upload complete", JOptionPane.INFORMATION_MESSAGE);
            onChanged.run();
        } catch (IOException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(parent, exception.getMessage(),
                    "Document not uploaded", JOptionPane.ERROR_MESSAGE);
        }
    }
}
