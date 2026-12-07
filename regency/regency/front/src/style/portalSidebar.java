import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;

final class PortalSidebar extends JPanel {
    private final List<NavButton> navButtons = new ArrayList<>();
    private final NavigationPanel navigation;
    private final RbacService accessControl;
    private final Consumer<String> onNavigate;

    public PortalSidebar(RbacService accessControl, Consumer<String> onNavigate) {
        super(new BorderLayout());
        this.accessControl = accessControl;
        this.onNavigate = onNavigate;
        setBackground(UiTheme.NAVY);
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(49, 68, 87)));
        setPreferredSize(new Dimension(0, 36));

        navigation = new NavigationPanel();
        navigation.setBackground(UiTheme.NAVY);
        navigation.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));

        JScrollPane scroll = new JScrollPane(
                navigation,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(0, 36));
        scroll.getViewport().setBackground(UiTheme.NAVY);
        scroll.getViewport().setBorder(null);
        scroll.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 4));
        add(scroll, BorderLayout.CENTER);
        refreshForRole();
    }

    public void refreshForRole() {
        navigation.removeAll();
        navButtons.clear();
        for (String page : List.of("Overview", "Submit request", "Monitor requests", "Request review",
                "Request monitoring",
                "Membership applications", "My membership application",
                "Appointments", "Reports", "Task", "Agency directory", "Civil registry",
                "Service requests", "Document review", "Activity log")) {
            if (accessControl.canAccessPage(page)) {
                addNavButton(navigation, page, onNavigate);
            }
        }
        navigation.revalidate();
        navigation.repaint();
    }

    public void selectPage(String page) {
        for (NavButton button : navButtons) {
            button.setSelectedPage(button.page.equals(page));
        }
    }

    private void addNavButton(JPanel navigation, String page, Consumer<String> onNavigate) {
        NavButton button = new NavButton(page);
        button.addActionListener(event -> onNavigate.accept(page));
        navButtons.add(button);
        navigation.add(button);
    }

    private static final class NavigationPanel extends JPanel implements Scrollable {
        private NavigationPanel() {
            super(new FlowLayout(FlowLayout.CENTER, 3, 3));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 48;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(48, visibleRect.width - 48);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getParent() != null && getPreferredSize().width <= getParent().getWidth();
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return true;
        }
    }

    private static final class NavButton extends JButton {
        private final String page;
        private boolean selectedPage;

        private NavButton(String page) {
            super(displayName(page));
            this.page = page;
            setFont(new Font("Segoe UI", Font.PLAIN, 10));
            setForeground(new Color(205, 216, 226));
            setBackground(UiTheme.NAVY);
            setBorder(BorderFactory.createEmptyBorder(5, 7, 4, 7));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setToolTipText(page);
        }

        private static String displayName(String page) {
            return switch (page) {
                case "Agency directory" -> "Agency Directory";
                case "Civil registry" -> "Civil Registry";
                case "Service requests" -> "Service Requests";
                case "Document review" -> "Document Review";
                case "Activity log" -> "Activity Log";
                default -> page;
            };
        }

        private void setSelectedPage(boolean selectedPage) {
            this.selectedPage = selectedPage;
            setForeground(selectedPage ? UiTheme.WHITE : new Color(205, 216, 226));
            setBackground(selectedPage ? UiTheme.NAVY_LIGHT : UiTheme.NAVY);
            setOpaque(selectedPage);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, selectedPage ? 2 : 0, 0,
                            selectedPage ? UiTheme.TEAL : UiTheme.NAVY),
                    BorderFactory.createEmptyBorder(5, 7, 4, 7)));
        }
    }
}
