import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

public final class AgencyDirectoryScreen {
    private AgencyDirectoryScreen() {}

    public static JPanel create(List<Agency> agencies) {
        JPanel page = UiComponents.pageContainer();
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UiComponents.sectionHeading("Participating agencies",
                "Coordination contacts shown are sample information"), BorderLayout.WEST);
        header.add(new JLabel(agencies.size() + " organizations"), BorderLayout.EAST);
        page.add(header, BorderLayout.NORTH);

        JPanel grid = new JPanel(new java.awt.GridLayout(0, 2, 14, 14));
        grid.setBackground(UiTheme.CANVAS);
        grid.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 1, 0, 1));
        for (Agency agency : agencies) {
            grid.add(agencyCard(agency));
        }
        page.add(new JScrollPane(grid), BorderLayout.CENTER);
        return page;
    }

    private static JPanel agencyCard(Agency agency) {
        JPanel card = UiComponents.card(new BorderLayout(12, 0));
        card.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(18, 18, 18, 18)));
        JPanel initials = new JPanel(new BorderLayout());
        initials.setBackground(new java.awt.Color(231, 242, 241));
        initials.setPreferredSize(new Dimension(48, 48));
        JLabel badge = new JLabel(agency.initials(), javax.swing.SwingConstants.CENTER);
        badge.setForeground(new java.awt.Color(35, 119, 105));
        badge.setFont(UiTheme.BODY_BOLD);
        initials.add(badge);

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new javax.swing.BoxLayout(details, javax.swing.BoxLayout.Y_AXIS));
        JLabel name = new JLabel("<html><div style='width:260px'>" + escapeHtml(agency.name()) + "</div></html>");
        name.setFont(UiTheme.BODY_BOLD);
        name.setForeground(UiTheme.INK);
        JLabel group = new JLabel(agency.group());
        group.setFont(UiTheme.SMALL);
        group.setForeground(UiTheme.MUTED);
        JLabel contact = new JLabel(agency.contact());
        contact.setFont(UiTheme.SMALL);
        contact.setForeground(new java.awt.Color(72, 117, 153));
        JLabel status = new JLabel(agency.status());
        status.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 9));
        status.setForeground(agency.status().equals("CONNECTED")
                ? new java.awt.Color(35, 119, 105) : new java.awt.Color(174, 114, 37));
        details.add(name);
        details.add(javax.swing.Box.createVerticalStrut(5));
        details.add(group);
        details.add(javax.swing.Box.createVerticalStrut(8));
        details.add(contact);
        details.add(javax.swing.Box.createVerticalStrut(8));
        details.add(status);
        card.add(initials, BorderLayout.WEST);
        card.add(details, BorderLayout.CENTER);
        card.setPreferredSize(new Dimension(400, 140));
        return card;
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

