import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLayeredPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

final class PortalFrame extends JFrame {
    private final RbacService accessControl;
    private final PortalData data;
    private final GuestRequestService guestRequests;
    private final MembershipApplicationService membershipApplications;
    private final PublicReportService publicReports;
    private final LocalDocumentService documents;
    private final AdminSettingsService adminSettings;
    private final JLayeredPane contentLayers = new JLayeredPane();
    private final JPanel appContent = new JPanel(new BorderLayout());
    private final JPanel pageHost = new JPanel(new BorderLayout());
    private final JPanel screenHost = new JPanel(new BorderLayout());
    private final JPanel assistantDrawer = new JPanel(new BorderLayout());
    private final JButton assistantToggle = new JButton("\u276E");
    private final JPanel pageHeading = new JPanel();
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageSubtitle = new JLabel();
    private final JTextField globalSearch = new JTextField();
    private final AuthenticatedUser user;
    private final AccountService accounts;
    private final Runnable onSignOut;
    private String currentPage = "Overview";
    private String reportSearch = "";
    private PortalSidebar navigation;
    private boolean assistantOpen;

    public PortalFrame(RbacService accessControl, AuthenticatedUser user,
            AccountService accounts,
            GuestRequestService guestRequests, MembershipApplicationService membershipApplications,
            PublicReportService publicReports, LocalDocumentService documents,
            AdminSettingsService adminSettings, AuditLogService auditLog,
            Runnable onSignOut) {
        super("NICA | Government Agency");
        this.accessControl = accessControl;
        this.user = user;
        this.accounts = accounts;
        this.onSignOut = onSignOut;
        this.guestRequests = guestRequests;
        this.membershipApplications = membershipApplications;
        this.publicReports = publicReports;
        this.documents = documents;
        this.adminSettings = adminSettings;
        this.data = new PortalData(accessControl, adminSettings, auditLog, user.username());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setSize(1080, 660);
        setResizable(true);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UiTheme.CANVAS);
        contentLayers.setLayout(null);
        setContentPane(contentLayers);
        contentLayers.add(appContent, JLayeredPane.DEFAULT_LAYER);

        navigation = new PortalSidebar(accessControl, this::showPage);
        appContent.add(buildApplicationBar(), BorderLayout.NORTH);
        pageHeading.setLayout(new BoxLayout(pageHeading, BoxLayout.Y_AXIS));
        pageHeading.setBackground(UiTheme.CANVAS);
        pageHeading.setBorder(BorderFactory.createEmptyBorder(15, 22, 8, 22));
        pageTitle.setFont(new Font("Segoe UI", Font.BOLD, 19));
        pageTitle.setForeground(UiTheme.INK);
        pageSubtitle.setFont(UiTheme.SMALL);
        pageSubtitle.setForeground(UiTheme.MUTED);
        pageHeading.add(pageTitle);
        pageHeading.add(Box.createVerticalStrut(3));
        pageHeading.add(pageSubtitle);
        pageHost.setBackground(UiTheme.CANVAS);
        screenHost.setBackground(UiTheme.CANVAS);
        pageHost.add(pageHeading, BorderLayout.NORTH);
        pageHost.add(screenHost, BorderLayout.CENTER);
        appContent.add(pageHost, BorderLayout.CENTER);
        configureAssistantDrawer();
        contentLayers.add(assistantDrawer, JLayeredPane.PALETTE_LAYER);
        configureAssistantToggle();
        assistantToggle.setVisible(accessControl.hasPermission(Permission.USE_ASSISTANT));
        contentLayers.add(assistantToggle, JLayeredPane.DRAG_LAYER);
        contentLayers.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                layoutOverlays();
            }
        });
        showPage(accessControl.currentRole() == Role.ADMIN ? "Dashboard" : "Overview");
        layoutOverlays();
    }

    private void configureAssistantDrawer() {
        assistantDrawer.setBackground(UiTheme.CANVAS);
        assistantDrawer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, UiTheme.LINE),
                BorderFactory.createEmptyBorder(0, 0, 0, 0)));
        JPanel drawerHeader = new JPanel(new BorderLayout());
        drawerHeader.setBackground(UiTheme.WHITE);
        drawerHeader.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.LINE),
                BorderFactory.createEmptyBorder(12, 14, 12, 10)));
        JLabel title = new JLabel("Assistant");
        title.setFont(UiTheme.BODY_BOLD);
        title.setForeground(UiTheme.INK);
        JButton close = new JButton("\u00D7");
        close.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        close.setForeground(UiTheme.MUTED);
        close.setContentAreaFilled(false);
        close.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 4));
        close.setFocusPainted(false);
        close.setToolTipText("Close assistant");
        close.addActionListener(event -> setAssistantOpen(false));
        drawerHeader.add(title, BorderLayout.CENTER);
        drawerHeader.add(close, BorderLayout.EAST);
        assistantDrawer.add(drawerHeader, BorderLayout.NORTH);
        assistantDrawer.add(as_ui.createSidebar(data), BorderLayout.CENTER);
        assistantDrawer.setVisible(false);
    }

    private void configureAssistantToggle() {
        assistantToggle.setFont(new Font("Segoe UI Symbol", Font.BOLD, 20));
        assistantToggle.setForeground(Color.BLACK);
        assistantToggle.setBackground(new Color(0, 0, 0, 0));
        assistantToggle.setOpaque(false);
        assistantToggle.setBorder(BorderFactory.createEmptyBorder(7, 5, 7, 5));
        assistantToggle.setFocusPainted(false);
        assistantToggle.setToolTipText("Open assistant");
        assistantToggle.addActionListener(event -> setAssistantOpen(!assistantOpen));
    }

    private void setAssistantOpen(boolean open) {
        if (open && !accessControl.hasPermission(Permission.USE_ASSISTANT)) {
            return;
        }
        assistantOpen = open;
        assistantDrawer.setVisible(open);
        assistantToggle.setText(open ? "\u276F" : "\u276E");
        assistantToggle.setToolTipText(open ? "Close assistant" : "Open assistant");
        layoutOverlays();
        contentLayers.revalidate();
        contentLayers.repaint();
    }

    private void layoutOverlays() {
        int width = contentLayers.getWidth();
        int height = contentLayers.getHeight();
        appContent.setBounds(0, 0, width, height);
        int drawerWidth = Math.min(420, Math.max(300, width / 3));
        int toggleWidth = 38;
        int toggleHeight = 54;
        int drawerX = Math.max(0, width - drawerWidth);
        if (assistantOpen) {
            assistantDrawer.setBounds(drawerX, 0, width - drawerX, height);
            assistantToggle.setBounds(Math.max(0, drawerX - toggleWidth + 12),
                    Math.max(0, (height - toggleHeight) / 2), toggleWidth, toggleHeight);
        } else {
            assistantToggle.setBounds(Math.max(0, width - toggleWidth),
                    Math.max(0, (height - toggleHeight) / 2), toggleWidth, toggleHeight);
        }
    }

    private JPanel buildApplicationBar() {
        JPanel chrome = new JPanel(new BorderLayout());
        chrome.add(buildBrandAndTools(), BorderLayout.NORTH);
        chrome.add(navigation, BorderLayout.CENTER);
        return chrome;
    }

    private JPanel buildBrandAndTools() {
        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setBackground(UiTheme.NAVY);
        bar.setBorder(BorderFactory.createEmptyBorder(7, 18, 7, 14));

        JPanel brand = new JPanel(new BorderLayout(8, 0));
        brand.setOpaque(false);
        JPanel markPanel = new JPanel(new BorderLayout());
        markPanel.setBackground(UiTheme.TEAL);
        markPanel.setPreferredSize(new Dimension(27, 27));
        JLabel mark = new JLabel("N", JLabel.CENTER);
        mark.setForeground(UiTheme.WHITE);
        mark.setFont(new Font("Segoe UI", Font.BOLD, 16));
        markPanel.add(mark);
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("NICA");
        name.setForeground(UiTheme.WHITE);
        name.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JLabel descriptor = new JLabel("DEMO ENVIRONMENT \u00B7 SYNTHETIC DATA");
        descriptor.setForeground(new Color(164, 182, 199));
        descriptor.setFont(new Font("Segoe UI", Font.BOLD, 7));
        brandText.add(name);
        brandText.add(descriptor);
        brand.add(markPanel, BorderLayout.WEST);
        brand.add(brandText, BorderLayout.CENTER);
        bar.add(brand, BorderLayout.WEST);

        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        tools.setOpaque(false);
        globalSearch.setPreferredSize(new Dimension(220, 28));
        globalSearch.setVisible(accessControl.hasPermission(Permission.VIEW_REPORTS));
        globalSearch.setFont(UiTheme.SMALL);
        globalSearch.setForeground(UiTheme.INK);
        globalSearch.setToolTipText("Search reports");
        globalSearch.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(67, 82, 101)),
                BorderFactory.createEmptyBorder(5, 9, 5, 9)));
        globalSearch.addActionListener(event -> {
            reportSearch = globalSearch.getText().trim();
            showPage("Reports");
        });
        JPanel profile = new JPanel(new BorderLayout(6, 0));
        profile.setOpaque(false);
        JLabel initials = new JLabel(user.initials(), JLabel.CENTER);
        initials.setOpaque(true);
        initials.setBackground(UiTheme.NAVY_LIGHT);
        initials.setForeground(UiTheme.WHITE);
        initials.setFont(new Font("Segoe UI", Font.BOLD, 9));
        initials.setPreferredSize(new Dimension(25, 25));
        JPanel identity = new JPanel();
        identity.setOpaque(false);
        identity.setLayout(new BoxLayout(identity, BoxLayout.Y_AXIS));
        JLabel analyst = new JLabel(user.username());
        analyst.setForeground(UiTheme.WHITE);
        analyst.setFont(new Font("Segoe UI", Font.BOLD, 9));
        JLabel roleLabel = new JLabel(accessControl.currentRole().displayName());
        roleLabel.setForeground(new Color(164, 182, 199));
        roleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 7));
        identity.add(analyst);
        identity.add(roleLabel);
        profile.add(initials, BorderLayout.WEST);
        profile.add(identity, BorderLayout.CENTER);
        JButton signOut = new JButton("Sign out");
        signOut.setFont(new Font("Segoe UI", Font.PLAIN, 8));
        signOut.setForeground(new Color(205, 216, 226));
        signOut.setContentAreaFilled(false);
        signOut.setBorder(BorderFactory.createEmptyBorder(3, 5, 3, 3));
        signOut.setFocusPainted(false);
        signOut.setToolTipText("Sign out of this account");
        signOut.addActionListener(event -> {
            dispose();
            onSignOut.run();
        });
        profile.add(signOut, BorderLayout.EAST);
        profile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(67, 82, 101)),
                BorderFactory.createEmptyBorder(2, 5, 2, 8)));

        tools.add(globalSearch);
        tools.add(profile);
        bar.add(tools, BorderLayout.EAST);
        return bar;
    }

    private void showPage(String page) {
        showPage(page, null);
    }

    private void showPage(String page, String monitorReference) {
        if (!accessControl.canAccessPage(page)) {
            page = switch (accessControl.currentRole()) {
                case APPLICANT -> "Applications";
                case GUEST -> "Submit request";
                case ADMIN -> "Dashboard";
                default -> "Overview";
            };
        }
        currentPage = page;
        navigation.selectPage(page);
        pageTitle.setText(page);
        pageSubtitle.setText(switch (page) {
            case "Overview" -> "A shared view of partner activity and current priorities";
            case "Submit request" -> "Request a public service or apply to become a Member";
            case "Monitor requests" -> "Check progress with the private tracking code from submission";
            case "Request review" -> "Review public service submissions and update their workflow status";
            case "Dashboard" -> "Membership, account, document, and activity overview";
            case "Account management" -> "Manage registered account access and recovery";
            case "Admin settings" -> "Configure workflow rules, retention, and in-app notices";
            case "Agency directory" -> "Browse participating partner agencies and coordination contacts";
            case "Applications" -> accessControl.hasPermission(Permission.REVIEW_MEMBERSHIP_APPLICATIONS)
                    ? "Review citizen applications and decide Member access"
                    : "Track your membership application or cancel it";
            case "Appointments" -> "Schedule and manage citizen-service visit slots";
            case "Reports" -> accessControl.currentRole() == Role.GUEST
                    ? "Submit an issue, safety concern, service problem, suggestion, or other report"
                    : "Review reports submitted by Citizens and record follow-up";
            case "Task" -> "Track shared tasks and cross-agency follow-up";
            case "Barangays" -> "Browse all 80 barangays in Cagayan de Oro City";
            case "Civil registry" -> "Search fictional sample civil-registry records";
            case "Service requests" -> "Manage the service-request and ticket queue";
            case "Documents" -> "Manage internal document submissions and review outcomes";
            case "Activity log" -> "Search and filter retained portal activity records";
            default -> "";
        });
        pageHeading.setVisible(!page.equals("Overview") && !page.equals("Appointments")
                && !page.equals("Civil registry") && !page.equals("Task")
                && !page.equals("Documents"));
        screenHost.removeAll();
        switch (page) {
            case "Submit request" -> screenHost.add(gs_ui.create(guestRequests,
                    membershipApplications, accounts, accessControl, user.username(),
                    reference -> showPage("Monitor requests", reference)),
                    BorderLayout.CENTER);
            case "Monitor requests" -> screenHost.add(gm_ui.create(guestRequests, monitorReference),
                    BorderLayout.CENTER);
            case "Request review" -> screenHost.add(gr_ui.create(guestRequests,
                    accessControl.hasPermission(Permission.PROCESS_GUEST_REQUESTS),
                    () -> showPage("Request review"),
                    accessControl.hasPermission(Permission.BOOK_APPOINTMENTS)
                        ? request -> ap_ui.scheduleForRequest(data,
                            () -> showPage("Appointments"), accessControl, request)
                        : null,
                    accessControl.hasPermission(Permission.MANAGE_DOCUMENTS)
                        ? request -> dc_ui.uploadDocumentForRequest(screenHost, documents,
                            user.username(), request.applicantName(), request.reference(),
                            () -> showPage("Documents"))
                        : null), BorderLayout.CENTER);
            case "Applications" -> {
                if (accessControl.hasPermission(Permission.REVIEW_MEMBERSHIP_APPLICATIONS)) {
                    screenHost.add(ma_ui.create(membershipApplications, adminSettings, user.username(),
                            data,
                            () -> showPage("Applications")), BorderLayout.CENTER);
                } else {
                    screenHost.add(aa_ui.create(membershipApplications, accounts,
                            user.username(), onSignOut), BorderLayout.CENTER);
                }
            }
            case "Dashboard" -> screenHost.add(AdminDashboardScreen.create(
                    membershipApplications, accounts, documents, data, accessControl),
                    BorderLayout.CENTER);
            case "Account management" -> screenHost.add(AccountManagementScreen.create(
                    accounts, accessControl, user.username(), data,
                    () -> showPage("Account management")),
                    BorderLayout.CENTER);
            case "Admin settings" -> screenHost.add(AdminSettingsScreen.create(
                    adminSettings, data, user.username(),
                    () -> showPage("Admin settings")), BorderLayout.CENTER);
            case "Agency directory" -> screenHost.add(AgencyDirectoryScreen.create(data.agencies()),
                    BorderLayout.CENTER);
            case "Appointments" -> screenHost.add(ap_ui.create(data, accessControl,
                    () -> showPage("Appointments")),
                    BorderLayout.CENTER);
            case "Reports" -> {
                if (accessControl.currentRole() == Role.GUEST) {
                    screenHost.add(grs_ui.create(publicReports, user.username(),
                            () -> showPage("Reports")), BorderLayout.CENTER);
                } else {
                    screenHost.add(pr_ui.create(publicReports,
                            () -> showPage("Reports")), BorderLayout.CENTER);
                }
            }
            case "Task" -> screenHost.add(tk_ui.create(data, accessControl,
                    () -> showPage("Task")), BorderLayout.CENTER);
            case "Barangays" -> screenHost.add(ad_ui.create(data.barangays()),
                    BorderLayout.CENTER);
            case "Civil registry" -> screenHost.add(cr_ui.create(data,
                    accessControl.hasPermission(Permission.CREATE_CITIZENS),
                    () -> showPage("Civil registry")),
                    BorderLayout.CENTER);
            case "Service requests" -> screenHost.add(sq_ui.create(data, accessControl,
                    () -> showPage("Service requests")),
                    BorderLayout.CENTER);
            case "Documents" -> screenHost.add(dc_ui.create(documents, accessControl, user.username(),
                    () -> showPage("Documents")),
                    BorderLayout.CENTER);
            case "Activity log" -> screenHost.add(al_ui.create(data.auditEvents()),
                    BorderLayout.CENTER);
            default -> screenHost.add(DashboardScreen.create(data, accessControl, this::showPage),
                    BorderLayout.CENTER);
        }
        screenHost.revalidate();
        screenHost.repaint();
    }
}
