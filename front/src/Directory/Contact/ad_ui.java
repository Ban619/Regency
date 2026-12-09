import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Component;
import java.util.List;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.*;
import java.awt.*;

public final class ad_ui {
    private ad_ui() {}

    public static JPanel create(List<String> barangays) {
        JPanel page = UiComponents.pageContainer();
        JTextField search = new JTextField();
        search.setFont(UiTheme.BODY);
        search.setToolTipText("Search by barangay name");
        search.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        JLabel count = new JLabel();

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        toolbar.add(UiComponents.fieldLabel("Search barangays"), BorderLayout.WEST);
        toolbar.add(search, BorderLayout.CENTER);
        toolbar.add(count, BorderLayout.EAST);

        JPanel cards = new JPanel();
        JPanel panel = new JPanel();
        ImageIcon icon = new ImageIcon("C:\\Users\\Complab2-113\\Documents\\Ayuban\\Regency\\front\\img");
            JLabel image = new JLabel(icon);
        panel.add(image);
        cards.setOpaque(true);
        cards.setBackground(UiTheme.CANVAS);
        cards.setLayout(new BoxLayout(cards, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(cards);
        scroll.setBorder(javax.swing.BorderFactory.createEmptyBorder());

        Runnable refresh = () -> {
            String query = search.getText().trim().toLowerCase(Locale.ROOT);
            List<String> matching = barangays.stream()
                    .filter(name -> name.toLowerCase(Locale.ROOT).contains(query))
                    .toList();
            cards.removeAll();
            if (matching.isEmpty()) {
                JLabel empty = new JLabel("No barangays match your search.");
                empty.setFont(UiTheme.BODY);
                empty.setForeground(UiTheme.MUTED);
                empty.setAlignmentX(Component.LEFT_ALIGNMENT);
                cards.add(empty);
            } else {
                for (String name : matching) {
                    JPanel card = barangayCard(name);
                    card.setAlignmentX(Component.LEFT_ALIGNMENT);
                    cards.add(card);
                    cards.add(Box.createVerticalStrut(10));
                }
            }
            count.setText("Showing " + matching.size() + " of " + barangays.size());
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

    private static JPanel barangayCard(String name) {
        JPanel card = UiComponents.card(new BorderLayout(12, 0));
        card.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(UiTheme.LINE),
                javax.swing.BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        card.setPreferredSize(new Dimension(560, 82));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        JLabel marker = new JLabel("CDO", JLabel.CENTER);
        marker.setOpaque(true);
        marker.setBackground(new Color(231, 242, 241));
        marker.setForeground(UiTheme.TEAL);
        marker.setFont(UiTheme.BODY_BOLD);
        marker.setPreferredSize(new Dimension(52, 48));

        JPanel details = new JPanel(new java.awt.GridLayout(0, 1, 0, 4));
        details.setOpaque(false);
        JLabel barangayName = new JLabel(name);
        barangayName.setFont(UiTheme.BODY_BOLD);
        barangayName.setForeground(UiTheme.INK);
        JLabel location = new JLabel("Cagayan de Oro City, Misamis Oriental");
        location.setFont(UiTheme.SMALL);
        location.setForeground(UiTheme.MUTED);
        details.add(barangayName);
        details.add(location);
        card.add(marker, BorderLayout.WEST);
        card.add(details, BorderLayout.CENTER);
        return card;
    }
}
