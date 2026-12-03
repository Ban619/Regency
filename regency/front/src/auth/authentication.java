import java.io.IOException;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

final class AuthenticationFrame extends JFrame {
    private static final Color MUTED = new Color(104, 119, 135);

    private final AccountService accounts;
    private final MembershipApplicationService membershipApplications;
    private final Consumer<AuthenticatedUser> onAuthenticated;
    private final Runnable onGuest;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final JLabel loginStatus = new JLabel(" ");
    private final JLabel signupStatus = new JLabel(" ");
    private final JTextField loginUsername = new JTextField();
    private final JPasswordField loginPassword = new JPasswordField();
    private final JTextField signupUsername = new JTextField();
    private final JTextField applicationReference = new JTextField();
    private final JTextField applicationEmail = new JTextField();
    private final JTextField activationCode = new JTextField();
    private final JPasswordField signupPassword = new JPasswordField();
    private final JPasswordField signupConfirmation = new JPasswordField();
    private boolean authenticating;

    public AuthenticationFrame(AccountService accounts, Consumer<AuthenticatedUser> onAuthenticated,
            Runnable onGuest, MembershipApplicationService membershipApplications) {
        super("NICA | Sign in");
        this.accounts = accounts;
        this.membershipApplications = membershipApplications;
        this.onAuthenticated = onAuthenticated;
        this.onGuest = onGuest;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(460, 520));
        setSize(500, 570);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UiTheme.CANVAS);
        root.setBorder(BorderFactory.createEmptyBorder(24, 34, 24, 34));
        root.add(buildHeader(), BorderLayout.NORTH);
        cards.add(buildLoginCard(), "login");
        JScrollPane signupScroll = new JScrollPane(buildSignupCard(),
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        signupScroll.setBorder(BorderFactory.createEmptyBorder());
        signupScroll.getViewport().setBackground(UiTheme.CANVAS);
        cards.add(signupScroll, "signup");
        root.add(cards, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel agency = new JLabel("NICA  |  GOVERNMENT AGENCY");
        agency.setAlignmentX(Component.CENTER_ALIGNMENT);
        agency.setFont(new Font("Segoe UI", Font.BOLD, 11));
        agency.setForeground(UiTheme.TEAL);
        JLabel title = new JLabel("Government Agency");
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(UiTheme.INK);
        JLabel subtitle = new JLabel("Sign in to access the coordination workspace.");
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setFont(UiTheme.SMALL);
        subtitle.setForeground(MUTED);
        header.add(agency);
        header.add(Box.createVerticalStrut(8));
        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);
        return header;
    }

    private JPanel buildLoginCard() {
        JPanel card = authCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(fieldLabel("Username"));
        card.add(Box.createVerticalStrut(5));
        card.add(loginUsername);
        styleField(loginUsername);
        card.add(Box.createVerticalStrut(14));
        card.add(fieldLabel("Password"));
        card.add(Box.createVerticalStrut(5));
        card.add(loginPassword);
        styleField(loginPassword);
        card.add(Box.createVerticalStrut(12));
        styleStatus(loginStatus);
        card.add(loginStatus);
        card.add(Box.createVerticalStrut(10));

        JButton signIn = primaryButton("Sign in");
        signIn.addActionListener(event -> signIn());
        signIn.setAlignmentX(LEFT_ALIGNMENT);
        card.add(signIn);
        card.add(Box.createVerticalStrut(10));

        JPanel links = new JPanel(new GridLayout(1, 2, 8, 0));
        links.setOpaque(false);
        JButton create = new JButton(accounts.isBootstrapAvailable()
                ? "Set up administrator" : "Activate approved application");
        create.addActionListener(event -> showSignup());
        JButton guest = new JButton("Continue as guest");
        guest.addActionListener(event -> {
            dispose();
            onGuest.run();
        });
        links.add(create);
        links.add(guest);
        links.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(links);
        JLabel roleNote = new JLabel(accounts.isBootstrapAvailable()
                ? "The first registered account becomes the initial Admin."
                : "New registrations are assigned the Member role.");
        roleNote.setFont(UiTheme.SMALL);
        roleNote.setForeground(MUTED);
        roleNote.setAlignmentX(Component.CENTER_ALIGNMENT);
        roleNote.setHorizontalAlignment(SwingConstants.CENTER);
        card.add(Box.createVerticalStrut(12));
        card.add(roleNote);
        return card;
    }

    private JPanel buildSignupCard() {
        JPanel card = authCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        if (!accounts.isBootstrapAvailable()) {
            card.add(fieldLabel("Approved application reference"));
            card.add(Box.createVerticalStrut(5));
            card.add(applicationReference);
            styleField(applicationReference);
            card.add(Box.createVerticalStrut(10));
            card.add(fieldLabel("Application email"));
            card.add(Box.createVerticalStrut(5));
            card.add(applicationEmail);
            styleField(applicationEmail);
            card.add(Box.createVerticalStrut(10));
            card.add(fieldLabel("One-time activation code"));
            card.add(Box.createVerticalStrut(5));
            card.add(activationCode);
            styleField(activationCode);
            card.add(Box.createVerticalStrut(10));
        }
        card.add(fieldLabel("Username"));
        card.add(Box.createVerticalStrut(5));
        card.add(signupUsername);
        styleField(signupUsername);
        card.add(Box.createVerticalStrut(12));
        card.add(fieldLabel("Password (10–128 characters)"));
        card.add(Box.createVerticalStrut(5));
        card.add(signupPassword);
        styleField(signupPassword);
        card.add(Box.createVerticalStrut(12));
        card.add(fieldLabel("Confirm password"));
        card.add(Box.createVerticalStrut(5));
        card.add(signupConfirmation);
        styleField(signupConfirmation);
        card.add(Box.createVerticalStrut(10));
        styleStatus(signupStatus);
        card.add(signupStatus);
        card.add(Box.createVerticalStrut(8));

        JButton createAccount = primaryButton("Create account");
        createAccount.addActionListener(event -> signUp());
        createAccount.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(createAccount);
        card.add(Box.createVerticalStrut(10));
        JButton back = new JButton("Back to sign in");
        back.addActionListener(event -> cardLayout.show(cards, "login"));
        back.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(back);
        JLabel roleNote = new JLabel(accounts.isBootstrapAvailable()
                ? "This first account will receive Admin access."
                : "Member account setup requires Admin approval and an activation code.");
        roleNote.setFont(UiTheme.SMALL);
        roleNote.setForeground(MUTED);
        roleNote.setAlignmentX(Component.CENTER_ALIGNMENT);
        roleNote.setHorizontalAlignment(SwingConstants.CENTER);
        card.add(Box.createVerticalStrut(12));
        card.add(roleNote);
        return card;
    }

    private JPanel authCard() {
        JPanel card = new JPanel();
        card.setBackground(UiTheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(20, 22, 20, 22)));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);
        return card;
    }

    private static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.BODY_BOLD);
        label.setForeground(UiTheme.INK);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    private static void styleField(JTextField field) {
        field.setFont(UiTheme.BODY);
        field.setHorizontalAlignment(SwingConstants.CENTER);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.setPreferredSize(new Dimension(360, 38));
        field.setAlignmentX(Component.CENTER_ALIGNMENT);
    }

    private static void styleStatus(JLabel status) {
        status.setFont(UiTheme.SMALL);
        status.setForeground(new Color(175, 58, 58));
        status.setAlignmentX(Component.CENTER_ALIGNMENT);
        status.setHorizontalAlignment(SwingConstants.CENTER);
    }

    private static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(UiTheme.BODY_BOLD);
        button.setBackground(UiTheme.TEAL);
        button.setForeground(UiTheme.WHITE);
        button.setFocusPainted(false);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        return button;
    }

    private void showSignup() {
        signupStatus.setText(" ");
        cardLayout.show(cards, "signup");
    }

    private void signIn() {
        String username = loginUsername.getText();
        char[] password = loginPassword.getPassword();
        loginPassword.setText("");
        loginStatus.setText(" ");
        runAuthentication(() -> accounts.signIn(username, password), loginStatus);
    }

    private void signUp() {
        String username = signupUsername.getText();
        char[] password = signupPassword.getPassword();
        char[] confirmation = signupConfirmation.getPassword();
        String reference = applicationReference.getText();
        String email = applicationEmail.getText();
        String code = activationCode.getText();
        signupPassword.setText("");
        signupConfirmation.setText("");
        if (!Arrays.equals(password, confirmation)) {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            signupStatus.setText("Passwords do not match.");
            return;
        }
        Arrays.fill(confirmation, '\0');
        signupStatus.setText(" ");
        runAuthentication(() -> accounts.isBootstrapAvailable()
                ? accounts.signUp(username, password)
                : membershipApplications.claimApprovedApplication(
                        reference, email, code, username, password, accounts), signupStatus);
    }

    private void runAuthentication(AuthenticationAction action, JLabel status) {
        if (authenticating) {
            return;
        }
        authenticating = true;
        setFormsEnabled(false);
        status.setText("Please wait…");
        status.setForeground(MUTED);
        new SwingWorker<AuthenticatedUser, Void>() {
            @Override
            protected AuthenticatedUser doInBackground() throws Exception {
                return action.run();
            }

            @Override
            protected void done() {
                authenticating = false;
                setFormsEnabled(true);
                try {
                    AuthenticatedUser user = get();
                    if (user == null) {
                        status.setForeground(new Color(175, 58, 58));
                        status.setText("Username or password is incorrect.");
                        return;
                    }
                    dispose();
                    onAuthenticated.accept(user);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    status.setForeground(new Color(175, 58, 58));
                    status.setText("Authentication was interrupted. Please try again.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    status.setForeground(new Color(175, 58, 58));
                    status.setText(cause instanceof IllegalArgumentException
                            || cause instanceof SecurityException
                            ? cause.getMessage()
                            : cause instanceof IOException
                            ? "Unable to save the account. Check storage permissions and try again."
                            : "Authentication failed. Please try again.");
                    if (!(cause instanceof IllegalArgumentException
                            || cause instanceof SecurityException || cause instanceof IOException)) {
                        cause.printStackTrace(System.err);
                    }
                }
            }
        }.execute();
    }

    private void setFormsEnabled(boolean enabled) {
        setComponentsEnabled(cards, enabled);
    }

    private static void setComponentsEnabled(Component component, boolean enabled) {
        if (component instanceof JButton button) {
            button.setEnabled(enabled);
        } else if (component instanceof JTextField field) {
            field.setEnabled(enabled);
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                setComponentsEnabled(child, enabled);
            }
        }
    }

    @FunctionalInterface
    private interface AuthenticationAction {
        AuthenticatedUser run() throws Exception;
    }
}
