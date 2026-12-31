import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Supervisor view of homeowner questions from site_photo_questions.
 * Selecting a question shows its details; the reply typed here is
 * saved back to the database through SitePhotoQuestionDAO.
 */
public class HomeownerQuestionsPanel extends JPanel {

    private final Color BACKGROUND = new Color(245, 247, 251);
    private final Color TEXT = new Color(45, 55, 72);
    private final Color BLUE = new Color(47, 101, 200);
    private final Color GREEN = new Color(37, 145, 93);
    private final Color ORANGE = new Color(220, 145, 42);

    private final int supervisorId;
    private final SitePhotoQuestionDAO questionDAO =
            new SitePhotoQuestionDAO();

    private final List<Map<String, Object>> questions = new ArrayList<>();
    private DefaultTableModel tableModel;
    private JTable table;
    private JComboBox<String> filterBox;
    private JLabel statusLabel;
    private JLabel detailLabel;
    private JTextArea answerArea;
    private JButton sendButton;

    public HomeownerQuestionsPanel(int supervisorId) {
        this.supervisorId = supervisorId;

        setLayout(new BorderLayout(20, 20));
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(18, 25, 18, 25));

        add(createHeading(), BorderLayout.NORTH);
        add(createTableCard(), BorderLayout.CENTER);
        add(createAnswerCard(), BorderLayout.SOUTH);

        loadQuestions();
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.setBackground(BACKGROUND);

        JLabel title = new JLabel("Homeowner Questions");
        title.setFont(new Font("Arial", Font.BOLD, 28));
        title.setForeground(TEXT);

        statusLabel = new JLabel("Loading...");
        statusLabel.setFont(new Font("Arial", Font.BOLD, 13));
        statusLabel.setForeground(ORANGE);

        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(statusLabel);

        return heading;
    }

    private JPanel createTableCard() {
        JPanel card = new JPanel(new BorderLayout(12, 12));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 225, 230)),
                new EmptyBorder(18, 18, 18, 18)));

        JPanel controls = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 12, 0));
        controls.setBackground(Color.WHITE);

        controls.add(new JLabel("Show:"));

        filterBox = new JComboBox<>(
                new String[]{"All", "Pending", "Answered"});
        filterBox.setPreferredSize(new Dimension(140, 32));
        filterBox.addActionListener(e -> refreshTable());
        controls.add(filterBox);

        JButton refreshButton = new JButton("Refresh");
        refreshButton.setFocusPainted(false);
        refreshButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        refreshButton.addActionListener(e -> loadQuestions());
        controls.add(refreshButton);

        card.add(controls, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
                new String[]{"ID", "Project", "Photo", "Asked By",
                    "Question", "Asked At", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setFont(new Font("Arial", Font.PLAIN, 13));
        table.setRowHeight(34);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setSelectionForeground(TEXT);
        table.getTableHeader().setBackground(new Color(30, 58, 95));
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setPreferredSize(
                new Dimension(0, 36));
        table.setDefaultRenderer(Object.class,
                new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected,
                    boolean focus, int row, int column) {
                Component c = super.getTableCellRendererComponent(
                        t, value, selected, focus, row, column);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (!selected) {
                    setBackground(row % 2 == 0
                            ? Color.WHITE
                            : new Color(248, 250, 252));
                }
                if (column == 6) {
                    setFont(new Font("Arial", Font.BOLD, 12));
                    setForeground("Pending".equals(value)
                            ? ORANGE : GREEN);
                } else {
                    setFont(new Font("Arial", Font.PLAIN, 13));
                    setForeground(TEXT);
                }
                return c;
            }
        });
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 13));
        table.getColumnModel().getColumn(0).setPreferredWidth(35);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(4).setPreferredWidth(240);
        table.getColumnModel().getColumn(5).setPreferredWidth(135);
        table.getColumnModel().getColumn(6).setPreferredWidth(85);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showSelectedQuestion();
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(900, 170));
        card.add(scroll, BorderLayout.CENTER);

        return card;
    }

    private JPanel createAnswerCard() {
        JPanel card = new JPanel(new BorderLayout(12, 12));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 225, 230)),
                new EmptyBorder(18, 18, 18, 18)));

        detailLabel = new JLabel(
                "Select a question to reply.");
        detailLabel.setFont(new Font("Arial", Font.PLAIN, 14));
        detailLabel.setForeground(TEXT);
        card.add(detailLabel, BorderLayout.NORTH);

        answerArea = new JTextArea(3, 60);
        answerArea.setFont(new Font("Arial", Font.PLAIN, 15));
        answerArea.setLineWrap(true);
        answerArea.setWrapStyleWord(true);
        answerArea.setBorder(new EmptyBorder(10, 10, 10, 10));
        answerArea.setEnabled(false);

        JScrollPane answerScroll = new JScrollPane(answerArea);
        answerScroll.setBorder(BorderFactory.createLineBorder(
                new Color(220, 225, 230)));
        card.add(answerScroll, BorderLayout.CENTER);

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 12, 0));
        buttons.setBackground(Color.WHITE);

        sendButton = new JButton("Send Reply");
        sendButton.setFont(new Font("Arial", Font.BOLD, 15));
        sendButton.setForeground(Color.WHITE);
        sendButton.setBackground(GREEN);
        sendButton.setFocusPainted(false);
        sendButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        sendButton.setPreferredSize(new Dimension(160, 42));
        sendButton.setEnabled(false);
        sendButton.addActionListener(e -> sendReply());

        buttons.add(sendButton);
        card.add(buttons, BorderLayout.SOUTH);

        return card;
    }

    private void loadQuestions() {
        statusLabel.setText("Loading...");
        statusLabel.setForeground(ORANGE);

        new SwingWorker<List<Map<String, Object>>, Void>() {
            @Override
            protected List<Map<String, Object>> doInBackground()
                    throws Exception {
                return questionDAO
                        .getQuestionsForSupervisor(supervisorId);
            }

            @Override
            protected void done() {
                try {
                    questions.clear();
                    questions.addAll(get());
                    refreshTable();
                } catch (Exception ex) {
                    statusLabel.setText(
                            "Could not load questions.");
                    statusLabel.setForeground(Color.RED);
                    JOptionPane.showMessageDialog(
                            HomeownerQuestionsPanel.this,
                            "Database error: " + rootMessage(ex),
                            "Homeowner Questions",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void refreshTable() {
        String filter = (String) filterBox.getSelectedItem();
        tableModel.setRowCount(0);

        SimpleDateFormat format =
                new SimpleDateFormat("dd MMM yyyy, hh:mm a");
        int pending = 0;

        for (Map<String, Object> q : questions) {
            boolean answered = q.get("answer") != null
                    && !((String) q.get("answer")).isBlank();
            if (!answered) {
                pending++;
            }
            if ("Pending".equals(filter) && answered) {
                continue;
            }
            if ("Answered".equals(filter) && !answered) {
                continue;
            }

            Timestamp askedAt = (Timestamp) q.get("asked_at");

            tableModel.addRow(new Object[]{
                q.get("question_id"),
                q.get("project_name"),
                q.get("photo_title"),
                q.get("asked_by_name"),
                q.get("question_text"),
                askedAt == null ? "" : format.format(askedAt),
                answered ? "Answered" : "Pending"
            });
        }

        statusLabel.setText(pending == 0
                ? "All caught up"
                : pending + " pending");
        statusLabel.setForeground(pending == 0 ? GREEN : ORANGE);

        detailLabel.setText("Select a question to reply.");
        answerArea.setText("");
        answerArea.setEnabled(false);
        sendButton.setEnabled(false);
    }

    private Map<String, Object> selectedQuestion() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int questionId = (Integer) tableModel.getValueAt(row, 0);
        for (Map<String, Object> q : questions) {
            if ((Integer) q.get("question_id") == questionId) {
                return q;
            }
        }
        return null;
    }

    private void showSelectedQuestion() {
        Map<String, Object> q = selectedQuestion();
        if (q == null) {
            return;
        }

        SimpleDateFormat format =
                new SimpleDateFormat("dd MMM yyyy, hh:mm a");
        Timestamp askedAt = (Timestamp) q.get("asked_at");
        Timestamp answeredAt = (Timestamp) q.get("answered_at");
        String answer = (String) q.get("answer");

        StringBuilder detail = new StringBuilder("<html><b>")
                .append(escapeHtml((String) q.get("asked_by_name")))
                .append("</b> asked on <b>")
                .append(escapeHtml((String) q.get("project_name")))
                .append("</b> (photo: ")
                .append(escapeHtml((String) q.get("photo_title")))
                .append(") on ")
                .append(askedAt == null ? ""
                        : format.format(askedAt))
                .append("<br><br>\"")
                .append(escapeHtml((String) q.get("question_text")))
                .append("\"");

        if (answer != null && !answer.isBlank()) {
            detail.append("<br><br><font color='#25915D'>"
                    + "Your reply");
            if (answeredAt != null) {
                detail.append(" (")
                        .append(format.format(answeredAt))
                        .append(")");
            }
            detail.append(":</font> ")
                    .append(escapeHtml(answer));
            sendButton.setText("Update Reply");
        } else {
            sendButton.setText("Send Reply");
        }
        detail.append("</html>");

        detailLabel.setText(detail.toString());
        answerArea.setText(answer == null ? "" : answer);
        answerArea.setEnabled(true);
        sendButton.setEnabled(true);
        answerArea.requestFocusInWindow();
    }

    private void sendReply() {
        Map<String, Object> q = selectedQuestion();
        if (q == null) {
            return;
        }

        String answer = answerArea.getText().trim();
        if (answer.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please type a reply first.",
                    "Homeowner Questions",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int questionId = (Integer) q.get("question_id");
        sendButton.setEnabled(false);
        sendButton.setText("Sending...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                questionDAO.answerQuestion(
                        questionId, supervisorId, answer);
                return null;
            }

            @Override
            protected void done() {
                sendButton.setEnabled(true);
                sendButton.setText("Send Reply");
                try {
                    get();
                    loadQuestions();
                    statusLabel.setText("Reply sent");
                    statusLabel.setForeground(GREEN);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            HomeownerQuestionsPanel.this,
                            "Could not save reply: "
                                    + rootMessage(ex),
                            "Homeowner Questions",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private String rootMessage(Exception ex) {
        Throwable cause = ex;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage();
    }

    private String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
