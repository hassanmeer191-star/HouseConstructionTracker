import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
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
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Supervisor progress updates: pick a project, set its new
 * progress percent and status with a short note, and see the
 * project history log underneath. Saving goes through
 * ProgressUpdateDAO, which also writes the history entry.
 */
public class ProgressUpdatesPanel extends JPanel {

    private final Color BACKGROUND = new Color(245, 247, 251);
    private final Color TEXT = new Color(45, 55, 72);
    private final Color MUTED = new Color(110, 120, 135);
    private final Color BLUE = new Color(47, 101, 200);
    private final Color SIDEBAR = new Color(23, 43, 77);
    private final Color GREEN = new Color(37, 145, 93);

    private final int supervisorId;
    private final ProgressUpdateDAO progressDAO =
            new ProgressUpdateDAO();

    private final List<Map<String, Object>> projects =
            new ArrayList<>();

    private JComboBox<String> projectBox;
    private JLabel currentLabel;
    private JSpinner progressSpinner;
    private JProgressBar progressBar;
    private JComboBox<String> statusBox;
    private JTextArea noteArea;
    private JButton saveButton;
    private JLabel statusLabel;
    private DefaultTableModel tableModel;
    private JTable table;

    public ProgressUpdatesPanel(int supervisorId) {
        this.supervisorId = supervisorId;

        setLayout(new BorderLayout(15, 14));
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        add(createHeading(), BorderLayout.NORTH);
        add(createFormCard(), BorderLayout.CENTER);
        add(createHistoryCard(), BorderLayout.SOUTH);

        loadData(null);
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel();
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.setBackground(BACKGROUND);

        JLabel title = new JLabel("Progress Updates");
        title.setFont(new Font("Arial", Font.BOLD, 26));
        title.setForeground(TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        statusLabel = new JLabel("Loading projects...");
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        statusLabel.setForeground(MUTED);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(statusLabel);
        return heading;
    }

    private JPanel createFormCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(230, 234, 240)),
                new EmptyBorder(14, 18, 14, 18)));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;

        projectBox = new JComboBox<>();
        projectBox.setFont(new Font("Arial", Font.PLAIN, 14));
        projectBox.addActionListener(e -> onProjectSelected());

        currentLabel = new JLabel("");
        currentLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        currentLabel.setForeground(MUTED);

        progressSpinner = new JSpinner(
                new SpinnerNumberModel(0, 0, 100, 1));
        progressSpinner.setFont(new Font("Arial", Font.BOLD, 14));
        progressSpinner.setPreferredSize(new Dimension(70, 30));

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setForeground(BLUE);
        progressBar.setBackground(new Color(235, 238, 243));
        progressBar.setPreferredSize(new Dimension(220, 22));

        progressSpinner.addChangeListener(e -> {
            int value = (Integer) progressSpinner.getValue();
            progressBar.setValue(value);
            progressBar.setString(value + "%");
        });

        statusBox = new JComboBox<>(new String[]{
                "Planned", "In Progress", "On Hold", "Completed"});
        statusBox.setFont(new Font("Arial", Font.PLAIN, 14));

        noteArea = new JTextArea(2, 40);
        noteArea.setFont(new Font("Arial", Font.PLAIN, 14));
        noteArea.setLineWrap(true);
        noteArea.setWrapStyleWord(true);
        JScrollPane noteScroll = new JScrollPane(noteArea);
        noteScroll.setBorder(BorderFactory.createLineBorder(
                new Color(220, 227, 237)));

        saveButton = new JButton("Save Progress Update");
        saveButton.setBackground(BLUE);
        saveButton.setForeground(Color.WHITE);
        saveButton.setFont(new Font("Arial", Font.BOLD, 14));
        saveButton.setFocusPainted(false);
        saveButton.setBorder(new EmptyBorder(10, 18, 10, 18));
        saveButton.setCursor(
                new Cursor(Cursor.HAND_CURSOR));
        saveButton.addActionListener(e -> saveUpdate());

        c.gridx = 0; c.gridy = 0;
        card.add(label("Project"), c);
        c.gridx = 1; c.gridwidth = 2; c.fill =
                GridBagConstraints.HORIZONTAL; c.weightx = 1;
        card.add(projectBox, c);
        c.gridx = 3; c.gridwidth = 1; c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        card.add(currentLabel, c);

        c.gridx = 0; c.gridy = 1;
        card.add(label("Progress"), c);
        c.gridx = 1;
        card.add(progressSpinner, c);
        c.gridx = 2; c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        card.add(progressBar, c);
        c.gridwidth = 1; c.fill = GridBagConstraints.NONE;

        c.gridx = 0; c.gridy = 2;
        card.add(label("Status"), c);
        c.gridx = 1;
        card.add(statusBox, c);

        c.gridx = 0; c.gridy = 3;
        card.add(label("Note"), c);
        c.gridx = 1; c.gridwidth = 3;
        c.fill = GridBagConstraints.HORIZONTAL;
        card.add(noteScroll, c);
        c.gridwidth = 1; c.fill = GridBagConstraints.NONE;

        c.gridx = 1; c.gridy = 4;
        card.add(saveButton, c);

        return card;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 13));
        label.setForeground(TEXT);
        return label;
    }

    private JPanel createHistoryCard() {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(230, 234, 240)),
                new EmptyBorder(12, 14, 12, 14)));
        card.setPreferredSize(new Dimension(0, 300));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Color.WHITE);

        JLabel title = new JLabel("Project History");
        title.setFont(new Font("Arial", Font.BOLD, 16));
        title.setForeground(TEXT);

        JButton refresh = new JButton("Refresh");
        refresh.setFont(new Font("Arial", Font.BOLD, 12));
        refresh.setForeground(BLUE);
        refresh.setBackground(Color.WHITE);
        refresh.setFocusPainted(false);
        refresh.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(220, 227, 237)),
                new EmptyBorder(6, 12, 6, 12)));
        refresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        refresh.addActionListener(e -> loadData(null));

        top.add(title, BorderLayout.WEST);
        top.add(refresh, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
                new String[]{"Date", "Project", "Action",
                        "Details", "By"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setFont(new Font("Arial", Font.PLAIN, 13));
        table.setRowHeight(34);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(new Color(225, 236, 252));
        table.setSelectionForeground(TEXT);
        table.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 13));
        table.getTableHeader().setBackground(SIDEBAR);
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setPreferredSize(
                new Dimension(0, 34));

        int[] widths = {165, 155, 95, 470, 135};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i)
                    .setPreferredWidth(widths[i]);
        }

        table.setDefaultRenderer(Object.class,
                new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object value, boolean selected,
                    boolean focus, int row, int col) {
                Component comp =
                        super.getTableCellRendererComponent(
                                t, value, selected, focus,
                                row, col);
                if (!selected) {
                    comp.setBackground(row % 2 == 0
                            ? Color.WHITE
                            : new Color(247, 249, 252));
                }
                setBorder(new EmptyBorder(4, 8, 4, 8));
                if (col == 2) {
                    setForeground("Created".equals(value)
                            ? GREEN : BLUE);
                    setFont(new Font("Arial", Font.BOLD, 13));
                } else {
                    setForeground(TEXT);
                    setFont(new Font("Arial", Font.PLAIN, 13));
                }
                return comp;
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(
                new Color(230, 234, 240)));
        scroll.getViewport().setBackground(Color.WHITE);
        card.add(scroll, BorderLayout.CENTER);

        return card;
    }

    private Map<String, Object> selectedProject() {
        int index = projectBox.getSelectedIndex();
        if (index < 0 || index >= projects.size()) {
            return null;
        }
        return projects.get(index);
    }

    private void onProjectSelected() {
        Map<String, Object> project = selectedProject();
        if (project == null) {
            return;
        }
        int progress = (Integer) project.get("progress_percent");
        progressSpinner.setValue(progress);
        statusBox.setSelectedItem(project.get("status"));
        currentLabel.setText("Currently " + progress + "% - "
                + project.get("status"));
    }

    private void loadData(String message) {
        statusLabel.setText("Loading...");
        saveButton.setEnabled(false);

        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() throws Exception {
                return new Object[]{
                    progressDAO.getProjectsForSupervisor(
                            supervisorId),
                    progressDAO.getHistoryForSupervisor(
                            supervisorId)
                };
            }

            @Override
            @SuppressWarnings("unchecked")
            protected void done() {
                try {
                    Object[] result = get();
                    List<Map<String, Object>> loadedProjects =
                            (List<Map<String, Object>>) result[0];
                    List<Map<String, Object>> history =
                            (List<Map<String, Object>>) result[1];

                    int keepIndex =
                            projectBox.getSelectedIndex();

                    projects.clear();
                    projects.addAll(loadedProjects);
                    projectBox.removeAllItems();
                    for (Map<String, Object> project : projects) {
                        projectBox.addItem(
                                (String) project.get(
                                        "project_name"));
                    }
                    if (!projects.isEmpty()) {
                        projectBox.setSelectedIndex(
                                keepIndex >= 0
                                && keepIndex < projects.size()
                                        ? keepIndex : 0);
                        onProjectSelected();
                    }

                    SimpleDateFormat format = new SimpleDateFormat(
                            "dd MMM yyyy, h:mm a");
                    tableModel.setRowCount(0);
                    for (Map<String, Object> entry : history) {
                        Timestamp when = (Timestamp) entry.get(
                                "created_at");
                        tableModel.addRow(new Object[]{
                            when == null ? ""
                                    : format.format(when),
                            entry.get("project_name"),
                            entry.get("action"),
                            entry.get("details"),
                            entry.get("actor_name")
                        });
                    }

                    statusLabel.setText(message != null
                            ? message
                            : projects.size() + " project"
                            + (projects.size() == 1 ? "" : "s")
                            + " - pick one, set the new progress, "
                            + "and save.");
                    saveButton.setEnabled(!projects.isEmpty());

                } catch (Exception ex) {
                    statusLabel.setText(
                            "Could not load progress data.");
                    JOptionPane.showMessageDialog(
                            ProgressUpdatesPanel.this,
                            rootMessage(ex),
                            "Progress Updates",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void saveUpdate() {
        Map<String, Object> project = selectedProject();
        if (project == null) {
            return;
        }

        int projectId = (Integer) project.get("project_id");
        int newProgress = (Integer) progressSpinner.getValue();
        String status = (String) statusBox.getSelectedItem();
        String note = noteArea.getText();

        int oldProgress = (Integer) project.get(
                "progress_percent");
        if (newProgress == oldProgress
                && status.equals(project.get("status"))
                && note.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Nothing changed. Move the progress, change "
                    + "the status, or add a note first.",
                    "Progress Updates",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        saveButton.setEnabled(false);
        statusLabel.setText("Saving...");

        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                return progressDAO.updateProgress(
                        projectId, supervisorId,
                        newProgress, status, note);
            }

            @Override
            protected void done() {
                try {
                    int previous = get();
                    noteArea.setText("");
                    loadData("Saved - "
                            + project.get("project_name")
                            + " is now " + newProgress
                            + "% (was " + previous + "%).");
                } catch (Exception ex) {
                    saveButton.setEnabled(true);
                    statusLabel.setText("Save failed.");
                    JOptionPane.showMessageDialog(
                            ProgressUpdatesPanel.this,
                            rootMessage(ex),
                            "Progress Updates",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private String rootMessage(Exception ex) {
        Throwable cause = ex.getCause() != null
                ? ex.getCause() : ex;
        if (cause instanceof SQLException
                && cause.getMessage() != null) {
            return cause.getMessage();
        }
        return String.valueOf(cause.getMessage());
    }
}
