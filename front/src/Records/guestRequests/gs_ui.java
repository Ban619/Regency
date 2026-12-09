import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;

public final class gs_ui {
    private static final Font INPUT_FONT = new Font("Segoe UI", Font.PLAIN, 18);
    private static final Font LABEL_FONT = new Font("Segoe UI", Font.BOLD, 18);
    private static final Font NOTE_FONT = new Font("Segoe UI", Font.PLAIN, 15);

    private gs_ui() {}

    public static JPanel create(GuestRequestService requests,
                                MembershipApplicationService applications,
                                AccountService accounts,
                                RbacService accessControl,
                                String submittedBy, Consumer<String> onSubmitted) {
        JPanel page = UiComponents.pageContainer();
        JPanel pageHeading = UiComponents.sectionHeading("Start a request",
                "Choose a public service request or apply to become a Member.");
        styleSectionHeading(pageHeading);
        page.add(pageHeading, BorderLayout.NORTH);

        boolean guestSession = accessControl.currentRole() == Role.GUEST
                && accessControl.hasPermission(Permission.SUBMIT_MEMBERSHIP_APPLICATION);
        JPanel content = new JPanel(new CardLayout());
        content.setOpaque(false);
        JPanel serviceForm = buildServiceForm(requests, submittedBy, onSubmitted);
        content.add(serviceForm, "service");
        JPanel selector = UiComponents.card(new BorderLayout(12, 0));
        selector.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));
        if (guestSession) {
            content.add(buildMembershipForm(applications, accounts), "membership");
            JComboBox<String> requestType = new JComboBox<>(new String[]{
                    "Certificate, hearing, or record change", "Apply to become a Member"});
            requestType.addActionListener(event -> {
                CardLayout layout = (CardLayout) content.getLayout();
                layout.show(content, requestType.getSelectedIndex() == 1 ? "membership" : "service");
            });
            JLabel selectorLabel = UiComponents.fieldLabel("What would you like to submit?");
            styleLabel(selectorLabel);
            selectorLabel.setHorizontalAlignment(SwingConstants.CENTER);
            styleComboBox(requestType);
            selector.add(selectorLabel, BorderLayout.WEST);
            selector.add(requestType, BorderLayout.CENTER);
        } else {
            selector.add(UiComponents.sectionHeading("Public service request",
                    "Submit a certificate, hearing, or civil-record change request."), BorderLayout.WEST);
            selector.setVisible(false);
        }

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        if (guestSession) {
            center.add(selector, BorderLayout.NORTH);
        }
        center.add(content, BorderLayout.CENTER);
        page.add(center, BorderLayout.CENTER);
        return page;
    }

    private static JPanel buildServiceForm(GuestRequestService requests, String submittedBy,
                                           Consumer<String> onSubmitted) {
        JPanel form = formCard();
        JPanel fields = new JPanel(new GridLayout(0, 2, 12, 12));
        fields.setOpaque(false);
        JComboBox<PublicServiceRequest.Type> type = new JComboBox<>(PublicServiceRequest.Type.values());
        styleComboBox(type);
        JTextField applicant = inputField();
        JTextField contact = inputField();
        JTextPane details = inputArea(130);
        addField(fields, "Request type", type);
        addField(fields, "Applicant name", applicant);
        addField(fields, "Email or phone", contact);
        addField(fields, "Request details", new JScrollPane(details));

        JButton submit = UiComponents.creationButton("+  Submit request");
        submit.addActionListener(event -> {
            try {
                PublicServiceRequest request = requests.submit(
                        (PublicServiceRequest.Type) type.getSelectedItem(), applicant.getText(),
                        contact.getText(), details.getText(), submittedBy);
                showServiceSubmittedDialog(form, request);
                applicant.setText("");
                contact.setText("");
                details.setText("");
                onSubmitted.accept(request.reference());
            } catch (IllegalArgumentException | SecurityException exception) {
                showError(form, exception.getMessage());
            } catch (IOException exception) {
                showError(form, "The request could not be saved: " + exception.getMessage());
            }
        });
        JLabel note = new JLabel("A private tracking code will be issued after submission.");
        styleNote(note);
        note.setHorizontalAlignment(SwingConstants.CENTER);
        note.setForeground(UiTheme.MUTED);
        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setOpaque(false);
        actions.add(note, BorderLayout.CENTER);
        actions.add(submit, BorderLayout.EAST);
        form.add(fields, BorderLayout.CENTER);
        form.add(actions, BorderLayout.SOUTH);
        return form;
    }

    private static JPanel buildMembershipForm(MembershipApplicationService applications,
                                              AccountService accounts) {
        JPanel form = formCard();
        JPanel fields = new JPanel(new GridLayout(0, 2, 10, 9));
        fields.setOpaque(false);
        JTextField fullName = inputField();
        JTextField email = inputField();
        JTextField phone = inputField();
        JTextField address = inputField();
        JTextField education = inputField();
        JTextPane experience = inputArea(100);
        JTextPane skills = inputArea(100);
        JTextPane statement = inputArea(100);
        JTextField resume = inputField();
        resume.setEditable(false);
        JButton browse = UiComponents.creationButton("+  Choose resume...");
        final Path[] selectedResume = new Path[1];
        browse.addActionListener(event -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter(
                    "Resume files (PDF, DOC, DOCX)", "pdf", "doc", "docx"));
            if (chooser.showOpenDialog(form) == JFileChooser.APPROVE_OPTION) {
                selectedResume[0] = chooser.getSelectedFile().toPath();
                resume.setText(selectedResume[0].getFileName().toString());
            }
        });
        addField(fields, "Full legal name", fullName);
        addField(fields, "Email address", email);
        addField(fields, "Phone number", phone);
        addField(fields, "Home address", address);
        addField(fields, "Education / qualifications", education);
        addField(fields, "Work or volunteer experience", new JScrollPane(experience));
        addField(fields, "Relevant skills", new JScrollPane(skills));
        addField(fields, "Why do you want to join?", new JScrollPane(statement));
        JPanel resumePanel = new JPanel(new BorderLayout(8, 0));
        resumePanel.setOpaque(false);
        resumePanel.add(resume, BorderLayout.CENTER);
        resumePanel.add(browse, BorderLayout.EAST);
        addField(fields, "Resume (PDF, DOC, DOCX; max 5 MB)", resumePanel);

        JButton submit = UiComponents.creationButton("+  Submit membership application");
        submit.addActionListener(event -> {
            try {
                MembershipApplicationSubmission submission = applications.submit(fullName.getText(),
                        email.getText(), phone.getText(), address.getText(), education.getText(),
                        experience.getText(), skills.getText(), statement.getText(),
                        selectedResume[0], accounts);
                MembershipApplication application = submission.application();
                showMembershipSubmittedDialog(form, application, submission);
                fullName.setText("");
                email.setText("");
                phone.setText("");
                address.setText("");
                education.setText("");
                experience.setText("");
                skills.setText("");
                statement.setText("");
                resume.setText("");
                selectedResume[0] = null;
            } catch (IllegalArgumentException | SecurityException exception) {
                showError(form, exception.getMessage());
            } catch (IOException exception) {
                showError(form, "The application could not be saved: " + exception.getMessage());
            }
        });
        JLabel note = new JLabel("Only Admin can review membership applications and the uploaded resume.");
        styleNote(note);
        note.setHorizontalAlignment(SwingConstants.CENTER);
        note.setForeground(UiTheme.MUTED);
        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setOpaque(false);
        actions.add(note, BorderLayout.CENTER);
        actions.add(submit, BorderLayout.EAST);
        form.add(new JScrollPane(fields), BorderLayout.CENTER);
        form.add(actions, BorderLayout.SOUTH);
        return form;
    }

    private static void showServiceSubmittedDialog(JPanel parent, PublicServiceRequest request) {
        JTextField trackingCode = new JTextField(request.reference(), 20);
        trackingCode.setEditable(false);
        trackingCode.selectAll();
        JLabel copyStatus = new JLabel("Save this code to check your request progress.");
        JPanel message = new JPanel(new BorderLayout(0, 8));
        message.add(new JLabel("Your request was submitted successfully."),
                BorderLayout.NORTH);
        message.add(trackingCode, BorderLayout.CENTER);
        message.add(copyStatus, BorderLayout.SOUTH);
        Object[] options = {"Copy tracking code", "Done"};
        while (true) {
            int choice = JOptionPane.showOptionDialog(parent, message, "Request submitted",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                    null, options, options[1]);
            if (choice != 0) {
                return;
            }
            try {
                copyTrackingCodeToClipboard(
                        Toolkit.getDefaultToolkit().getSystemClipboard(), request.reference());
                copyStatus.setText("Tracking code copied to clipboard.");
            } catch (IllegalStateException | SecurityException exception) {
                copyStatus.setText("Copy unavailable. Select and copy the tracking code manually.");
            }
        }
    }

    private static void showMembershipSubmittedDialog(JPanel parent,
            MembershipApplication application, MembershipApplicationSubmission submission) {
        JTextArea information = new JTextArea(
                "Your application was submitted for Admin review.\n\n"
                        + "Standby account username: " + submission.username()
                        + "\nStandby account password: " + submission.password()
                        + "\n\nSave these credentials now. They are shown only once and let you "
                        + "monitor or cancel this application. If approved, use your application "
                        + "reference, email, and activation code to create a Member account.",
                7, 60);
        information.setEditable(false);
        information.setLineWrap(true);
        information.setWrapStyleWord(true);
        information.setOpaque(false);
        JTextField reference = new JTextField(application.reference(), 20);
        reference.setEditable(false);
        reference.selectAll();
        JLabel copyStatus = new JLabel("Save this reference to monitor your application.");
        JPanel referencePanel = new JPanel(new BorderLayout(8, 0));
        referencePanel.add(new JLabel("Application reference:"), BorderLayout.WEST);
        referencePanel.add(reference, BorderLayout.CENTER);
        JPanel message = new JPanel(new BorderLayout(0, 8));
        message.add(information, BorderLayout.NORTH);
        message.add(referencePanel, BorderLayout.CENTER);
        message.add(copyStatus, BorderLayout.SOUTH);
        Object[] options = {"Copy reference", "Done"};
        while (true) {
            int choice = JOptionPane.showOptionDialog(parent, message, "Application submitted",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE,
                    null, options, options[1]);
            if (choice != 0) {
                return;
            }
            try {
                copyApplicationReferenceToClipboard(
                        Toolkit.getDefaultToolkit().getSystemClipboard(), application.reference());
                copyStatus.setText("Application reference copied to clipboard.");
            } catch (IllegalStateException | SecurityException exception) {
                copyStatus.setText("Copy unavailable. Select and copy the reference manually.");
            }
        }
    }

    static void copyApplicationReferenceToClipboard(Clipboard clipboard, String reference) {
        copyTextToClipboard(clipboard, reference);
    }

    static void copyTrackingCodeToClipboard(Clipboard clipboard, String trackingCode) {
        copyTextToClipboard(clipboard, trackingCode);
    }

    private static void copyTextToClipboard(Clipboard clipboard, String text) {
        clipboard.setContents(new StringSelection(text), null);
    }

    private static JPanel formCard() {
        JPanel form = UiComponents.card(new BorderLayout(0, 14));
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)));
        return form;
    }

    private static void addField(JPanel fields, String label, java.awt.Component component) {
        JLabel fieldLabel = UiComponents.fieldLabel(label);
        styleLabel(fieldLabel);
        fieldLabel.setHorizontalAlignment(SwingConstants.CENTER);
        fields.add(fieldLabel);
        fields.add(component);
    }

    private static JTextField inputField() {
        JTextField field = new JTextField();
        field.setFont(INPUT_FONT);
        field.setHorizontalAlignment(JTextField.CENTER);
        field.setPreferredSize(new Dimension(300, 44));
        return field;
    }

    private static JTextPane inputArea(int height) {
        JTextPane area = new JTextPane();
        area.setFont(INPUT_FONT);
        area.setPreferredSize(new Dimension(300, height));
        SimpleAttributeSet paragraph = new SimpleAttributeSet();
        StyleConstants.setAlignment(paragraph, StyleConstants.ALIGN_CENTER);
        area.setParagraphAttributes(paragraph, false);
        SimpleAttributeSet character = new SimpleAttributeSet();
        StyleConstants.setFontFamily(character, INPUT_FONT.getFamily());
        StyleConstants.setFontSize(character, INPUT_FONT.getSize());
        area.setCharacterAttributes(character, false);
        return area;
    }

    private static void styleComboBox(JComboBox<?> combo) {
        combo.setFont(INPUT_FONT);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setFont(INPUT_FONT);
                setHorizontalAlignment(SwingConstants.CENTER);
                return this;
            }
        });
        combo.setPreferredSize(new Dimension(300, 44));
    }

    private static void styleLabel(JLabel label) {
        label.setFont(LABEL_FONT);
    }

    private static void styleNote(JLabel label) {
        label.setFont(NOTE_FONT);
    }

    private static void styleSectionHeading(JPanel panel) {
        for (Component component : panel.getComponents()) {
            if (component instanceof JLabel label) {
                label.setHorizontalAlignment(SwingConstants.CENTER);
                label.setFont(label.getText().equals("Start a request")
                        ? new Font("Segoe UI", Font.BOLD, 22) : NOTE_FONT);
            }
        }
    }

    private static void showError(JPanel parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Submission failed",
                JOptionPane.ERROR_MESSAGE);
    }
}
