import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

public final class ad_ui {
    private static final Dimension COVER_SIZE = new Dimension(96, 112);
    private static final String[] COVER_EXTENSIONS = {".png", ".jpg", ".jpeg", ".gif"};

    private ad_ui() {}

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
        AgencyCover cover = new AgencyCover(agency.initials(), loadCover(agency));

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
        card.add(cover, BorderLayout.WEST);
        card.add(details, BorderLayout.CENTER);
        card.setPreferredSize(new Dimension(440, 160));
        return card;
    }

    private static BufferedImage loadCover(Agency agency) {
        String fileStem = agency.name().toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        Path imageDirectory = Path.of(System.getProperty("nica.portal.projectRoot", "."))
                .toAbsolutePath().normalize().resolve("front").resolve("img");
        for (String extension : COVER_EXTENSIONS) {
            Path imagePath = imageDirectory.resolve(fileStem + extension);
            if (!Files.isRegularFile(imagePath)) {
                continue;
            }
            try {
                BufferedImage image = ImageIO.read(imagePath.toFile());
                if (image != null) {
                    return image;
                }
                System.err.println("Unsupported agency cover image format: " + imagePath);
            } catch (IOException exception) {
                System.err.println("Could not read agency cover image " + imagePath + ": "
                        + exception.getMessage());
            }
            return null;
        }
        return null;
    }

    private static final class AgencyCover extends JPanel {
        private final String fallbackInitials;
        private final BufferedImage image;

        private AgencyCover(String fallbackInitials, BufferedImage image) {
            this.fallbackInitials = fallbackInitials;
            this.image = image;
            setOpaque(true);
            setBackground(new Color(231, 242, 241));
            setPreferredSize(COVER_SIZE);
            setMinimumSize(COVER_SIZE);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (image == null) {
                graphics.setColor(new Color(35, 119, 105));
                graphics.setFont(UiTheme.BODY_BOLD.deriveFont(Font.BOLD, 18f));
                int textWidth = graphics.getFontMetrics().stringWidth(fallbackInitials);
                graphics.drawString(fallbackInitials, (getWidth() - textWidth) / 2,
                        (getHeight() + graphics.getFontMetrics().getAscent()
                                - graphics.getFontMetrics().getDescent()) / 2);
                return;
            }
            Graphics2D canvas = (Graphics2D) graphics.create();
            try {
                canvas.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                canvas.setRenderingHint(RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY);
                double scale = Math.max((double) getWidth() / image.getWidth(),
                        (double) getHeight() / image.getHeight());
                int width = (int) Math.ceil(image.getWidth() * scale);
                int height = (int) Math.ceil(image.getHeight() * scale);
                canvas.drawImage(image, (getWidth() - width) / 2, (getHeight() - height) / 2,
                        width, height, null);
            } finally {
                canvas.dispose();
            }
        }
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
