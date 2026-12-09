import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.GridLayout;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public final class AgencyDirectoryScreen {
    private AgencyDirectoryScreen() {}

    public static JPanel create(List<Agency> agencies) {
        JPanel page = UiComponents.pageContainer();
        JTextField search = new JTextField();
        search.setFont(UiTheme.BODY);
        search.setToolTipText("Search by agency, group, or contact");
        search.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        JLabel count = new JLabel();

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        toolbar.add(UiComponents.fieldLabel("Search agencies"), BorderLayout.WEST);
        toolbar.add(search, BorderLayout.CENTER);
        toolbar.add(count, BorderLayout.EAST);

        JPanel cards = new JPanel();
        cards.setOpaque(true);
        cards.setBackground(UiTheme.CANVAS);
        cards.setLayout(new BoxLayout(cards, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(cards);
        scroll.setBorder(javax.swing.BorderFactory.createEmptyBorder());

        Runnable refresh = () -> {
            String query = search.getText().trim().toLowerCase(Locale.ROOT);
            List<Agency> matching = agencies.stream()
                    .filter(agency -> (agency.name() + " " + agency.group() + " "
                            + agency.contact() + " " + agency.status())
                            .toLowerCase(Locale.ROOT).contains(query))
                    .toList();
            cards.removeAll();
            if (matching.isEmpty()) {
                JLabel empty = new JLabel("No agencies match your search.");
                empty.setFont(UiTheme.BODY);
                empty.setForeground(UiTheme.MUTED);
                empty.setAlignmentX(Component.LEFT_ALIGNMENT);
                cards.add(empty);
            } else {
                for (Agency agency : matching) {
                    JPanel card = agencyCard(agency);
                    card.setAlignmentX(Component.LEFT_ALIGNMENT);
                    cards.add(card);
                    cards.add(Box.createVerticalStrut(10));
                }
            }
            count.setText("Showing " + matching.size() + " of " + agencies.size());
            cards.revalidate();
            cards.repaint();
        };
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) { refresh.run(); }
            @Override
            public void removeUpdate(DocumentEvent event) { refresh.run(); }
            @Override
            public void changedUpdate(DocumentEvent event) { refresh.run(); }
        });
        refresh.run();

        page.add(toolbar, BorderLayout.NORTH);
        page.add(scroll, BorderLayout.CENTER);
        return page;
    }

    private static JPanel agencyCard(Agency agency) {
        JPanel card = UiComponents.card(new BorderLayout(12, 0));
        card.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        card.setPreferredSize(new Dimension(560, 112));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 112));
        JLabel initials = new JLabel(escapeHtml(agency.initials()), JLabel.CENTER);
        initials.setOpaque(true);
        initials.setBackground(new Color(231, 242, 241));
        initials.setForeground(UiTheme.TEAL);
        initials.setFont(UiTheme.BODY_BOLD);
        initials.setPreferredSize(new java.awt.Dimension(52, 48));

        JPanel details = new JPanel(new GridLayout(0, 1, 0, 5));
        details.setOpaque(false);
        JLabel name = new JLabel("<html><div style='width:270px'>"
                + escapeHtml(agency.name()) + "</div></html>");
        name.setFont(UiTheme.BODY_BOLD);
        name.setForeground(UiTheme.INK);
        JLabel group = new JLabel(escapeHtml(agency.group()));
        group.setFont(UiTheme.SMALL);
        group.setForeground(UiTheme.MUTED);
        JLabel contact = new JLabel(escapeHtml(agency.contact()));
        contact.setFont(UiTheme.SMALL);
        contact.setForeground(new Color(72, 117, 153));
        JLabel status = new JLabel(escapeHtml(agency.status()));
        status.setFont(UiTheme.SMALL);
        status.setForeground("CONNECTED".equals(agency.status())
                ? new Color(35, 119, 105) : new Color(174, 114, 37));
        details.add(name);
        details.add(group);
        details.add(contact);
        details.add(status);
        card.add(initials, BorderLayout.WEST);
        card.add(details, BorderLayout.CENTER);
        return card;
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
