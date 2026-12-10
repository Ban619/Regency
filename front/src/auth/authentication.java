import java.io.IOException;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.AlphaComposite;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

final class AuthenticationFrame extends JFrame {
    private static final Color MUTED = new Color(104, 119, 135);
    private static final Color SAGE = new Color(155, 177, 159);
    private static final Color LOGIN_BUTTON = new Color(35, 40, 46);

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
    private final JPasswordField requiredPassword = new JPasswordField();
    private final JPasswordField requiredPasswordConfirmation = new JPasswordField();
    private final JLabel requiredPasswordStatus = new JLabel(" ");
    private BufferedImage sealImage;
    private boolean authenticating;
    private AuthenticatedUser passwordChangeUser;

    public AuthenticationFrame(AccountService accounts, Consumer<AuthenticatedUser> onAuthenticated,
            Runnable onGuest, MembershipApplicationService membershipApplications) {
        super("NICA | Sign in");
        this.accounts = accounts;
        this.membershipApplications = membershipApplications;
        this.onAuthenticated = onAuthenticated;
        this.onGuest = onGuest;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setSize(1080, 660);
        setResizable(true);
        setLocationRelativeTo(null);

        sealImage = loadSealImage();
        JPanel root = new SealBackground();
        root.setLayout(new GridBagLayout());
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(buildHeader());
        content.add(Box.createVerticalStrut(24));
        cards.setOpaque(false);
        cards.setPreferredSize(new Dimension(420, 220));
        cards.add(buildWelcomeCard(), "welcome");
        cards.add(buildLoginCard(), "login");
        cards.add(buildRequiredPasswordCard(), "required-password");
        JScrollPane signupScroll = new JScrollPane(buildSignupCard(),
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        signupScroll.setBorder(BorderFactory.createEmptyBorder());
        signupScroll.getViewport().setOpaque(false);
        signupScroll.setOpaque(false);
        cards.add(signupScroll, "signup");
        content.add(cards);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1;
        constraints.weighty = 1;
        constraints.anchor = GridBagConstraints.NORTH;
        constraints.insets = new Insets(8, 0, 0, 0);
        root.add(content, constraints);
        setContentPane(root);
        cardLayout.show(cards, "welcome");
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel();
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        if (sealImage != null) {
            logo.setIcon(new ImageIcon(sealImage.getScaledInstance(48, 48,
                    java.awt.Image.SCALE_SMOOTH)));
        }
        JLabel title = new JLabel("Regency");
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 30));
        title.setForeground(UiTheme.INK);
        JLabel subtitle = new JLabel("Government Agency");
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        subtitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        subtitle.setForeground(Color.BLACK);
        header.add(logo);
        header.add(title);
        header.add(subtitle);
        return header;
    }

    private JPanel buildWelcomeCard() {
        JPanel frame = new JPanel(new GridBagLayout());
        frame.setOpaque(false);
        frame.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        RoundPanel backing = new RoundPanel(Color.WHITE, 18);
        backing.setLayout(new GridBagLayout());
        backing.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        RoundPanel inner = new RoundPanel(SAGE, 12);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        JButton guest = pillButton("Citizen", Color.WHITE, Color.BLACK);
        guest.addActionListener(event -> {
            dispose();
            onGuest.run();
        });
        JButton login = pillButton("Login", Color.WHITE, Color.BLACK);
        login.addActionListener(event -> cardLayout.show(cards, "login"));
        inner.add(guest);
        inner.add(Box.createVerticalStrut(10));
        inner.add(login);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.BOTH;
        constraints.weightx = 1;
        constraints.weighty = 1;
        backing.add(inner, constraints);
        frame.add(backing, constraints);
        return frame;
    }

    private JPanel buildLoginCard() {
        RoundPanel frame = new RoundPanel(SAGE, 20);
        frame.setLayout(new GridBagLayout());
        frame.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JPanel card = new RoundPanel(Color.WHITE, 16);
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createEmptyBorder(18, 22, 10, 22));
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(5, 0, 5, 10);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.gridx = 0;
        constraints.gridy = 0;
        card.add(fieldLabel("Username"), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        styleField(loginUsername);
        card.add(loginUsername, constraints);
        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        card.add(fieldLabel("Password"), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        styleField(loginPassword);
        card.add(loginPassword, constraints);

        JButton signIn = pillButton("Log in", LOGIN_BUTTON, Color.WHITE);
        signIn.addActionListener(event -> signIn());
        constraints.gridx = 0;
        constraints.gridy = 2;
        constraints.gridwidth = 2;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.NONE;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.insets = new Insets(8, 0, 2, 0);
        card.add(signIn, constraints);

        styleStatus(loginStatus);
        constraints.gridy = 3;
        constraints.insets = new Insets(0, 0, 0, 0);
        card.add(loginStatus, constraints);
        JPanel links = new JPanel(new GridLayout(1, 2, 8, 0));
        links.setOpaque(false);
        JButton create = new JButton(accounts.isBootstrapAvailable()
                ? "Set up administrator" : "Activate approved application");
        create.addActionListener(event -> showSignup());
        create.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        create.setBorderPainted(false);
        create.setContentAreaFilled(false);
        JButton back = new JButton("\u2190 GO BACK");
        back.setFont(new Font("Segoe UI", Font.BOLD, 9));
        back.setBorderPainted(false);
        back.setContentAreaFilled(false);
        back.addActionListener(event -> {
            loginStatus.setText(" ");
            cardLayout.show(cards, "welcome");
        });
        links.add(create);
        links.add(back);
        constraints.gridy = 4;
        constraints.insets = new Insets(0, 0, 0, 0);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        card.add(links, constraints);
        GridBagConstraints frameConstraints = new GridBagConstraints();
        frameConstraints.fill = GridBagConstraints.BOTH;
        frameConstraints.weightx = 1;
        frameConstraints.weighty = 1;
        frame.add(card, frameConstraints);
        return frame;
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
        card.add(fieldLabel("Password (3–128 characters)"));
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

        JButton createAccount = UiComponents.creationButton("+  Create account");
        createAccount.addActionListener(event -> signUp());
        createAccount.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(createAccount);
        card.add(Box.createVerticalStrut(10));
        JButton back = new JButton("Back to sign in");
        back.addActionListener(event -> showLogin());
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

    private JPanel buildRequiredPasswordCard() {
        JPanel card = authCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel explanation = new JLabel("Set a new password to continue.");
        explanation.setFont(UiTheme.BODY_BOLD);
        explanation.setForeground(UiTheme.INK);
        explanation.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(explanation);
        card.add(Box.createVerticalStrut(12));
        card.add(fieldLabel("New password"));
        card.add(Box.createVerticalStrut(5));
        styleField(requiredPassword);
        card.add(requiredPassword);
        card.add(Box.createVerticalStrut(10));
        card.add(fieldLabel("Confirm new password"));
        card.add(Box.createVerticalStrut(5));
        styleField(requiredPasswordConfirmation);
        card.add(requiredPasswordConfirmation);
        card.add(Box.createVerticalStrut(10));
        styleStatus(requiredPasswordStatus);
        card.add(requiredPasswordStatus);
        JButton save = primaryButton("Change password");
        save.addActionListener(event -> completeRequiredPasswordChange());
        card.add(Box.createVerticalStrut(8));
        save.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(save);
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
        field.setHorizontalAlignment(SwingConstants.LEFT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        field.setPreferredSize(new Dimension(260, 32));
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

    private static JButton pillButton(String text, Color background, Color foreground) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setPreferredSize(new Dimension(150, 36));
        button.setMaximumSize(new Dimension(150, 36));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        return button;
    }

    private BufferedImage loadSealImage() {
        Path projectRoot = Path.of(System.getProperty("nica.portal.projectRoot", "."))
                .toAbsolutePath().normalize();
        Path imagePath = projectRoot.resolve("front").resolve("img").resolve("logo")
                .resolve("logo(120).png");
        try {
            BufferedImage image = ImageIO.read(imagePath.toFile());
            if (image == null) {
                throw new IOException("Unsupported logo image format.");
            }
            return image;
        } catch (IOException exception) {
            System.err.println("Could not load login logo " + imagePath + ": "
                    + exception.getMessage());
            return null;
        }
    }

    private final class SealBackground extends JPanel {
        private SealBackground() {
            setBackground(new Color(244, 247, 250));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (sealImage == null) {
                return;
            }
            Graphics2D canvas = (Graphics2D) graphics.create();
            canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            canvas.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.18f));
            int diameter = Math.min((int) (getWidth() * 0.60), (int) (getHeight() * 0.98));
            int x = (getWidth() - diameter) / 2;
            int y = (getHeight() - diameter) / 2;
            canvas.drawImage(sealImage, x, y, diameter, diameter, this);
            canvas.dispose();
        }
    }

    private static final class RoundPanel extends JPanel {
        private final Color fill;
        private final int radius;

        private RoundPanel(Color fill, int radius) {
            this.fill = fill;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D canvas = (Graphics2D) graphics.create();
            canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            canvas.setColor(fill);
            canvas.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            canvas.dispose();
            super.paintComponent(graphics);
        }
    }

    private void showSignup() {
        cards.setPreferredSize(new Dimension(640, 520));
        resizeWindow(1080, 760);
        signupStatus.setText(" ");
        cardLayout.show(cards, "signup");
    }

    private void showLogin() {
        cards.setPreferredSize(new Dimension(420, 220));
        resizeWindow(1080, 660);
        cardLayout.show(cards, "login");
    }

    private void resizeWindow(int width, int height) {
        Rectangle available = java.awt.GraphicsEnvironment
                .getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(width, available.width), Math.min(height, available.height));
        setLocationRelativeTo(null);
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
                    if (accounts.requiresPasswordChange(user.username())) {
                        passwordChangeUser = user;
                        requiredPasswordStatus.setText("A new password is required before access.");
                        requiredPasswordStatus.setForeground(MUTED);
                        cardLayout.show(cards, "required-password");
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

    private void completeRequiredPasswordChange() {
        if (authenticating || passwordChangeUser == null) {
            return;
        }
        char[] password = requiredPassword.getPassword();
        char[] confirmation = requiredPasswordConfirmation.getPassword();
        requiredPassword.setText("");
        requiredPasswordConfirmation.setText("");
        if (!Arrays.equals(password, confirmation)) {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            requiredPasswordStatus.setForeground(new Color(175, 58, 58));
            requiredPasswordStatus.setText("Passwords do not match.");
            return;
        }
        Arrays.fill(confirmation, '\0');
        authenticating = true;
        setFormsEnabled(false);
        requiredPasswordStatus.setForeground(MUTED);
        requiredPasswordStatus.setText("Saving new password…");
        AuthenticatedUser user = passwordChangeUser;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                accounts.completeRequiredPasswordChange(user.username(), password);
                return null;
            }

            @Override
            protected void done() {
                authenticating = false;
                setFormsEnabled(true);
                try {
                    get();
                    dispose();
                    onAuthenticated.accept(user);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    requiredPasswordStatus.setForeground(new Color(175, 58, 58));
                    requiredPasswordStatus.setText("Password change was interrupted. Try again.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    requiredPasswordStatus.setForeground(new Color(175, 58, 58));
                    requiredPasswordStatus.setText(cause instanceof IllegalArgumentException
                            || cause instanceof SecurityException ? cause.getMessage()
                            : "Unable to save the password. Check storage permissions and try again.");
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
