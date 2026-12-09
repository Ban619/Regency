import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.LayoutManager;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

public final class UiComponents {
    private UiComponents() {}

    public static JPanel card(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(UiTheme.WHITE);
        return panel;
    }

    public static JPanel sectionHeading(String title, String subtitle) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new javax.swing.BoxLayout(panel, javax.swing.BoxLayout.Y_AXIS));
        JLabel heading = new JLabel(title);
        heading.setFont(UiTheme.BODY_BOLD);
        heading.setForeground(UiTheme.INK);
        JLabel description = new JLabel(subtitle);
        description.setFont(UiTheme.SMALL);
        description.setForeground(UiTheme.MUTED);
        panel.add(heading);
        panel.add(javax.swing.Box.createVerticalStrut(4));
        panel.add(description);
        return panel;
    }

    public static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(UiTheme.BODY_BOLD);
        button.setForeground(UiTheme.WHITE);
        button.setBackground(UiTheme.TEAL);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        button.setOpaque(true);
        return button;
    }

    public static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(UiTheme.SMALL);
        button.setForeground(UiTheme.INK);
        button.setBackground(UiTheme.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        button.setOpaque(true);
        return button;
    }

    public static JButton creationButton(String text) {
        JButton button = new JButton(text);
        button.setFont(UiTheme.BODY_BOLD);
        button.setForeground(UiTheme.INK);
        button.setBackground(UiTheme.WHITE);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(9, 14, 9, 14)));
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(true);
        return button;
    }

    public static JButton textButton(String text) {
        JButton button = new JButton(text);
        button.setFont(UiTheme.SMALL);
        button.setForeground(new Color(48, 119, 139));
        button.setContentAreaFilled(false);
        button.setBorder(BorderFactory.createEmptyBorder(6, 2, 2, 2));
        button.setFocusPainted(false);
        return button;
    }

    public static JTable table(String[] columns, Object[][] rows) {
        DefaultTableModel model = new DefaultTableModel(rows, columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        styleTable(table);
        return table;
    }

    public static void styleTable(JTable table) {
        table.setFont(UiTheme.BODY);
        table.setForeground(UiTheme.INK);
        table.setBackground(UiTheme.WHITE);
        table.setGridColor(UiTheme.LINE);
        table.setShowVerticalLines(false);
        table.setRowHeight(42);
        table.setSelectionBackground(new Color(230, 244, 240));
        table.setSelectionForeground(UiTheme.INK);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 10));
        table.getTableHeader().setForeground(UiTheme.MUTED);
        table.getTableHeader().setBackground(new Color(248, 250, 252));
        table.getTableHeader().setPreferredSize(new Dimension(0, 38));
        table.setIntercellSpacing(new Dimension(10, 0));
    }

    public static JPanel pageContainer() {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setBackground(UiTheme.CANVAS);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 30, 28, 30));
        return panel;
    }

    public static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.BODY_BOLD);
        label.setForeground(UiTheme.INK);
        return label;
    }
}
