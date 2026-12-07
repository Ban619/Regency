import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public final class as_ui {
    private as_ui() {}

    public static JPanel create(PortalData data) {
        return create(data, false);
    }

    public static JPanel createSidebar(PortalData data) {
        return create(data, true);
    }

    private static JPanel create(PortalData data, boolean compact) {
        JPanel page = compact ? new JPanel(new BorderLayout()) : UiComponents.pageContainer();
        if (compact) {
            page.setBackground(UiTheme.CANVAS);
            page.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        }
        JPanel assistantCard = UiComponents.card(new BorderLayout());
        assistantCard.setBorder(BorderFactory.createLineBorder(UiTheme.LINE));

        JPanel conversation = new ConversationPanel();
        conversation.setBackground(new Color(249, 251, 252));
        conversation.setBorder(BorderFactory.createEmptyBorder(
                compact ? 12 : 20, compact ? 12 : 20, compact ? 12 : 20, compact ? 12 : 20));
        conversation.setLayout(new javax.swing.BoxLayout(conversation, javax.swing.BoxLayout.Y_AXIS));
        JScrollPane transcript = new JScrollPane(conversation);
        transcript.setBorder(BorderFactory.createEmptyBorder());
        transcript.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        transcript.getViewport().setBackground(new Color(249, 251, 252));
        assistantCard.add(transcript, BorderLayout.CENTER);

        appendMessage(conversation,
                "Hello! I can answer questions about reports, tasks, agencies, appointments, " +
                        "service requests, Civil Registry totals, and the Documents workflow. " +
                        "I do not inspect uploaded documents or reveal their case details.",
                true, compact);

        JPanel composer = new JPanel(new BorderLayout(10, 10));
        composer.setBackground(UiTheme.WHITE);
        composer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.LINE),
                BorderFactory.createEmptyBorder(
                        compact ? 8 : 12, compact ? 8 : 16, compact ? 8 : 14, compact ? 8 : 16)));
        JPanel suggestions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        suggestions.setOpaque(false);
        String[] questions = {
                "How many open actions?",
                "Show high-priority reports",
                "Which agencies are connected?",
                "How many agencies are connected?",
                "List all reports",
                "Which agency is on standby?",
                "List open coordination actions",
                "What is the weather disruption update?",
                "Summarize the health response",
                "How many appointments are booked?",
                "List open service-request tickets",
                "How many Civil Registry records are under review?",
                "What does the Documents workflow do?"
        };
        for (String question : questions) {
            JButton chip = UiComponents.secondaryButton(question);
            chip.addActionListener(event -> send(question, data, conversation, transcript, null, compact));
            suggestions.add(chip);
        }
        if (compact) {
            JScrollPane suggestionScroll = new JScrollPane(
                    suggestions,
                    ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            suggestionScroll.setBorder(BorderFactory.createEmptyBorder());
            suggestionScroll.setPreferredSize(new Dimension(0, 42));
            composer.add(suggestionScroll, BorderLayout.NORTH);
        } else {
            composer.add(suggestions, BorderLayout.NORTH);
        }

        JTextField input = new JTextField();
        input.setFont(UiTheme.BODY);
        input.setToolTipText("Ask about reports, actions, or agencies");
        input.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiTheme.LINE),
                BorderFactory.createEmptyBorder(compact ? 7 : 10, compact ? 8 : 12,
                        compact ? 7 : 10, compact ? 8 : 12)));
        JButton send = UiComponents.primaryButton("Send");
        Runnable sendCurrentMessage =
                () -> send(input.getText(), data, conversation, transcript, input, compact);
        input.addActionListener(event -> sendCurrentMessage.run());
        send.addActionListener(event -> sendCurrentMessage.run());
        JPanel messageRow = new JPanel(new BorderLayout(10, 0));
        messageRow.setOpaque(false);
        messageRow.add(input, BorderLayout.CENTER);
        messageRow.add(send, BorderLayout.EAST);
        composer.add(messageRow, BorderLayout.CENTER);
        assistantCard.add(composer, BorderLayout.SOUTH);
        page.add(assistantCard, BorderLayout.CENTER);
        return page;
    }

    private static void send(String question, PortalData data, JPanel conversation,
                             JScrollPane transcript, JTextField input, boolean compact) {
        String cleanedQuestion = question.trim();
        if (cleanedQuestion.isEmpty()) {
            return;
        }
        appendMessage(conversation, cleanedQuestion, false, compact);
        AssistantService assistant = new AssistantService(data.reports(), data.tasks(), data.agencies(),
                data.appointments(), data.citizenRecords(), data.serviceRequests());
        appendMessage(conversation, assistant.answer(cleanedQuestion), true, compact);
        if (input != null) {
            input.setText("");
            input.requestFocusInWindow();
        }
        conversation.revalidate();
        conversation.repaint();
        SwingUtilities.invokeLater(() ->
                transcript.getVerticalScrollBar().setValue(transcript.getVerticalScrollBar().getMaximum()));
    }

    private static void appendMessage(
            JPanel conversation, String message, boolean fromAssistant, boolean compact) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        JPanel bubble = new JPanel(new BorderLayout());
        bubble.setBackground(fromAssistant ? UiTheme.WHITE : new Color(230, 244, 240));
        bubble.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(fromAssistant ? UiTheme.LINE : new Color(207, 232, 226)),
                BorderFactory.createEmptyBorder(10, 13, 10, 13)));
        JTextArea text = new JTextArea(message);
        text.setFont(UiTheme.BODY);
        text.setForeground(UiTheme.INK);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setEditable(false);
        text.setFocusable(false);
        text.setOpaque(false);
        int columns = compact ? 26 : 52;
        text.setColumns(columns);
        text.setRows(Math.max(1, message.length() / (columns + 16) + 1));
        bubble.add(text, BorderLayout.CENTER);
        bubble.setMaximumSize(new Dimension(compact ? 320 : 620, Integer.MAX_VALUE));
        row.add(bubble, fromAssistant ? BorderLayout.WEST : BorderLayout.EAST);
        conversation.add(row);
    }

    private static final class ConversationPanel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(24, visibleRect.height - 24);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
