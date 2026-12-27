import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public class HomeownerDashboard {

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final JFrame frame;
    private final User user;
    private final HomeownerDAO homeownerDAO = new HomeownerDAO();

    private final DefaultTableModel projectModel;
    private final DefaultTableModel photoModel;
    private final DefaultTableModel historyModel;
    private final DefaultTableModel questionModel;

    private final JTable photoTable;
    private final JComboBox<PhotoComboItem> photoCombo;
    private final JTextArea questionArea;
    private final JButton refreshButton;
    private final JButton submitQuestionButton;
    private final JLabel statusLabel;

    private JTextField serverHostField;
    private JTextField serverPortField;
    private JComboBox<String> faqPresetCombo;
    private JTextField customFaqField;
    private JButton askServerButton;
    private JButton liveStatusButton;
    private JTextArea supportResponseArea;

    public HomeownerDashboard(User user) {
        this.user = user;

        frame = new JFrame("BuildTrack - Homeowner Dashboard");
        frame.setSize(1150, 680);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);

        // Top bar with welcome message, refresh, and logout
        JLabel welcomeLabel = new JLabel("Welcome, " + user.getFullName());
        statusLabel = new JLabel("Ready");
        statusLabel.setForeground(Color.GRAY);

        refreshButton = new JButton("Refresh");
        JButton logoutButton = new JButton("Logout");

        JPanel leftTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        leftTop.add(welcomeLabel);
        leftTop.add(statusLabel);

        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        rightTop.add(refreshButton);
        rightTop.add(logoutButton);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        topPanel.add(leftTop, BorderLayout.WEST);
        topPanel.add(rightTop, BorderLayout.EAST);

        // My Projects table (9 columns matching 9 values in loadAllData)
        String[] projectColumns = {
            "Project ID", "Project Name", "Location", "Supervisor",
            "Progress", "Status", "Total Budget", "Amount Spent", "Remaining"
        };
        projectModel = createReadOnlyTableModel(projectColumns);
        JTable projectTable = createConfiguredTable(projectModel);

        // Site Photos table
        String[] photoColumns = {
            "Photo ID", "Project", "Title",
            "Stage", "Description", "Image Path", "Posted At"
        };
        photoModel = createReadOnlyTableModel(photoColumns);
        photoTable = createConfiguredTable(photoModel);

        JButton openPhotoButton = new JButton("Open Selected Photo");
        openPhotoButton.addActionListener(e -> openPhoto());

        JPanel photoButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        photoButtonPanel.add(openPhotoButton);

        JPanel photoPanel = new JPanel(new BorderLayout());
        photoPanel.add(photoButtonPanel, BorderLayout.NORTH);
        photoPanel.add(new JScrollPane(photoTable), BorderLayout.CENTER);

        // Progress History table
        String[] historyColumns = {
            "Project", "Action", "Updated By", "Details", "Date"
        };
        historyModel = createReadOnlyTableModel(historyColumns);
        JTable historyTable = createConfiguredTable(historyModel);

        // Ask Supervisor Q&A tab
        String[] questionColumns = {
            "Question ID", "Photo", "Project", "Question",
            "Status", "Answer", "Answered By", "Asked At", "Answered At"
        };
        questionModel = createReadOnlyTableModel(questionColumns);
        JTable questionTable = createConfiguredTable(questionModel);

        photoCombo = new JComboBox<>();
        resetPhotoCombo();

        questionArea = new JTextArea(3, 30);
        questionArea.setLineWrap(true);
        questionArea.setWrapStyleWord(true);

        submitQuestionButton = new JButton("Submit Question");
        submitQuestionButton.addActionListener(e -> submitQuestion());

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Select Construction Photo:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        formPanel.add(photoCombo, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Write Your Question:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        formPanel.add(new JScrollPane(questionArea), gbc);

        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(submitQuestionButton, gbc);

        JPanel questionPanel = new JPanel(new BorderLayout(0, 8));
        questionPanel.add(formPanel, BorderLayout.NORTH);
        questionPanel.add(new JScrollPane(questionTable), BorderLayout.CENTER);

        // Tabs
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("My Projects", new JScrollPane(projectTable));
        tabs.addTab("Site Photos", photoPanel);
        tabs.addTab("Progress History", new JScrollPane(historyTable));
        tabs.addTab("Ask Supervisor", questionPanel);
        tabs.addTab("Live Support", createLiveSupportPanel());

        // Actions
        refreshButton.addActionListener(e -> loadAllData());
        logoutButton.addActionListener(e -> logout());

        frame.add(topPanel, BorderLayout.NORTH);
        frame.add(tabs, BorderLayout.CENTER);

        loadAllData();
    }

    public void showDashboard() {
        frame.setVisible(true);
    }

    private DefaultTableModel createReadOnlyTableModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable createConfiguredTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        return table;
    }

    private void resetPhotoCombo() {
        photoCombo.removeAllItems();
        photoCombo.addItem(new PhotoComboItem(null, "Select a construction photo"));
    }

    private void setLoadingState(boolean loading, String message) {
        refreshButton.setEnabled(!loading);
        submitQuestionButton.setEnabled(!loading);
        statusLabel.setText(message);
    }

    public void loadAllData() {
        setLoadingState(true, "Loading data...");

        new SwingWorker<HomeownerDAO.DashboardData, Void>() {
            @Override
            protected HomeownerDAO.DashboardData doInBackground() throws Exception {
                return homeownerDAO.loadDashboardData(user.getUserId());
            }

            @Override
            protected void done() {
                try {
                    HomeownerDAO.DashboardData data = get();
                    populateProjects(data.getProjects());
                    populatePhotos(data.getPhotos());
                    populateHistory(data.getHistory());
                    populateQuestions(data.getQuestions());

                    setLoadingState(
                            false,
                            "Last refreshed: " + LocalDateTime.now().format(DATE_TIME_FORMAT)
                    );
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    setLoadingState(false, "Failed to load data");
                    JOptionPane.showMessageDialog(
                            frame,
                            "Could not load dashboard data:\n" + cause.getMessage(),
                            "Database Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        }.execute();
    }

    private void populateProjects(List<HomeownerDAO.ProjectSummary> projects) {
        projectModel.setRowCount(0);

        for (HomeownerDAO.ProjectSummary p : projects) {
            projectModel.addRow(new Object[] {
                p.getProjectId(),
                p.getProjectName(),
                p.getLocation(),
                p.getSupervisorName() != null ? p.getSupervisorName() : "Unassigned",
                p.getProgressPercent() + "%",
                p.getStatus(),
                formatMoney(p.getTotalBudget()),
                formatMoney(p.getAmountSpent()),
                formatMoney(p.getRemainingBudget())
            });
        }
    }

    private void populatePhotos(List<HomeownerDAO.PhotoSummary> photos) {
        photoModel.setRowCount(0);

        Object selected = photoCombo.getSelectedItem();
        Integer previousPhotoId = (selected instanceof PhotoComboItem item && item.photo != null)
                ? item.photo.getPhotoId()
                : null;

        resetPhotoCombo();

        for (HomeownerDAO.PhotoSummary photo : photos) {
            photoModel.addRow(new Object[] {
                photo.getPhotoId(),
                photo.getProjectName(),
                photo.getPhotoTitle(),
                photo.getConstructionStage(),
                photo.getDescription() != null ? photo.getDescription() : "",
                photo.getImageUrl() != null ? photo.getImageUrl() : "",
                formatDateTime(photo.getPostedAt())
            });

            PhotoComboItem comboItem = new PhotoComboItem(photo, photo.toString());
            photoCombo.addItem(comboItem);

            if (previousPhotoId != null && previousPhotoId.equals(photo.getPhotoId())) {
                photoCombo.setSelectedItem(comboItem);
            }
        }
    }

    private void populateHistory(List<HomeownerDAO.HistoryEntry> historyEntries) {
        historyModel.setRowCount(0);

        for (HomeownerDAO.HistoryEntry entry : historyEntries) {
            historyModel.addRow(new Object[] {
                entry.getProjectName(),
                entry.getAction(),
                entry.getActorName() != null ? entry.getActorName() : "System",
                entry.getDetails(),
                formatDateTime(entry.getCreatedAt())
            });
        }
    }

    private void populateQuestions(List<PhotoQuestion> questions) {
        questionModel.setRowCount(0);

        for (PhotoQuestion q : questions) {
            questionModel.addRow(new Object[] {
                q.getQuestionId(),
                "Photo " + q.getPhotoId() + " - " + q.getPhotoTitle(),
                q.getProjectName(),
                q.getQuestionText(),
                q.getStatus(),
                q.isAnswered() ? q.getAnswer() : "Waiting for reply",
                q.getAnsweredByName() != null ? q.getAnsweredByName() : "-",
                formatDateTime(q.getAskedAt()),
                q.getAnsweredAt() != null ? formatDateTime(q.getAnsweredAt()) : "-"
            });
        }
    }

    private void submitQuestion() {
        Object selected = photoCombo.getSelectedItem();
        if (!(selected instanceof PhotoComboItem item) || item.photo == null) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Please select a construction photo first.",
                    "Validation",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String questionText = questionArea.getText();
        String validationError = HomeownerDAO.validateQuestionText(questionText);
        if (validationError != null) {
            JOptionPane.showMessageDialog(
                    frame,
                    validationError,
                    "Validation",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        int photoId = item.photo.getPhotoId();
        String trimmedQuestion = questionText.trim();

        setLoadingState(true, "Submitting question...");

        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                return homeownerDAO.submitQuestion(photoId, user.getUserId(), trimmedQuestion);
            }

            @Override
            protected void done() {
                try {
                    get();
                    questionArea.setText("");
                    JOptionPane.showMessageDialog(
                            frame,
                            "Your question has been sent to the supervisor.",
                            "Question Submitted",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    loadAllData();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    setLoadingState(false, "Failed to submit question");
                    JOptionPane.showMessageDialog(
                            frame,
                            "Could not submit question:\n" + cause.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        }.execute();
    }

    private void openPhoto() {
        int viewRow = photoTable.getSelectedRow();
        if (viewRow == -1) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Please select a photo first.",
                    "Open Photo",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        int modelRow = photoTable.convertRowIndexToModel(viewRow);
        Object rawPath = photoModel.getValueAt(modelRow, 5);
        String path = rawPath != null ? rawPath.toString().trim() : "";

        if (path.isEmpty()) {
            JOptionPane.showMessageDialog(
                    frame,
                    "No image path is recorded for this photo.",
                    "Open Photo",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        File file = new File(path);
        if (!file.isAbsolute()) {
            file = new File(System.getProperty("user.dir"), path);
        }

        if (!file.exists()) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Photo file was not found on this computer:\n"
                            + file.getAbsolutePath()
                            + "\n\nNote: If the supervisor uploaded this photo from another "
                            + "computer, it must be synced or stored remotely to open here.",
                    "Photo Not Found",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Opening files automatically is not supported on this system.\nPath: "
                            + file.getAbsolutePath(),
                    "Open Photo",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {
            Desktop.getDesktop().open(file);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Could not open photo:\n" + ex.getMessage(),
                    "Open Photo Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void logout() {
        frame.dispose();
        new LoginForm();
    }

    private JPanel createLiveSupportPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        serverHostField = new JTextField("localhost", 18);
        serverPortField = new JTextField(String.valueOf(HomeownerSupportServer.DEFAULT_PORT), 6);

        JPanel connectionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        connectionRow.add(new JLabel("Host / IP:"));
        connectionRow.add(serverHostField);
        connectionRow.add(new JLabel("Port:"));
        connectionRow.add(serverPortField);

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        form.add(new JLabel("Support Server:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(connectionRow, gbc);

        faqPresetCombo = new JComboBox<>(HomeownerSupportServer.getPresetQuestions());
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        form.add(new JLabel("Preset FAQ:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(faqPresetCombo, gbc);

        customFaqField = new JTextField();
        customFaqField.setToolTipText("Optional: type your own question (overrides preset dropdown)");
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.weightx = 0;
        form.add(new JLabel("Or Type Question:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(customFaqField, gbc);

        askServerButton = new JButton("Ask FAQ Server");
        liveStatusButton = new JButton("Check Live Project Status");

        askServerButton.addActionListener(e -> sendSupportFaq());
        liveStatusButton.addActionListener(e -> sendLiveStatusRequest());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.add(askServerButton);
        buttons.add(liveStatusButton);

        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.weightx = 0;
        form.add(buttons, gbc);

        supportResponseArea = new JTextArea(10, 40);
        supportResponseArea.setEditable(false);
        supportResponseArea.setLineWrap(true);
        supportResponseArea.setWrapStyleWord(true);
        supportResponseArea.setText(
                "Start HomeownerSupportServer, then click 'Ask FAQ Server' or 'Check Live Project Status'."
        );

        JScrollPane responseScroll = new JScrollPane(supportResponseArea);
        responseScroll.setBorder(BorderFactory.createTitledBorder("Server Response (TCP Socket)"));

        panel.add(form, BorderLayout.NORTH);
        panel.add(responseScroll, BorderLayout.CENTER);
        return panel;
    }

    private HomeownerSupportClient buildSupportClient() {
        String host = serverHostField.getText().trim();
        String portText = serverPortField.getText().trim();

        if (host.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Please enter a server host or IP address.",
                    "Live Support", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        try {
            int port = Integer.parseInt(portText);
            return new HomeownerSupportClient(host, port);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(frame, "Please enter a valid numeric port (1-65535).",
                    "Live Support", JOptionPane.WARNING_MESSAGE);
            return null;
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(frame, ex.getMessage(),
                    "Live Support", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private void setSupportBusy(boolean busy, String message) {
        askServerButton.setEnabled(!busy);
        liveStatusButton.setEnabled(!busy);
        if (message != null) {
            supportResponseArea.setText(message);
        }
    }

    private void sendSupportFaq() {
        HomeownerSupportClient client = buildSupportClient();
        if (client == null) {
            return;
        }

        String customText = customFaqField.getText().trim();
        String question = customText.isEmpty()
                ? String.valueOf(faqPresetCombo.getSelectedItem())
                : customText;

        setSupportBusy(true, "Connecting to " + client.getHost() + ":" + client.getPort() + "...");

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return client.askFaq(question);
            }

            @Override
            protected void done() {
                try {
                    String answer = get();
                    setSupportBusy(false, "Question: " + question + "\n\nAnswer:\n" + answer);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    setSupportBusy(false, "Connection Error:\n" + cause.getMessage());
                }
            }
        }.execute();
    }

    private void sendLiveStatusRequest() {
        HomeownerSupportClient client = buildSupportClient();
        if (client == null) {
            return;
        }

        setSupportBusy(true, "Requesting live project status from "
                + client.getHost() + ":" + client.getPort() + "...");

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return client.requestStatus(user.getUserId());
            }

            @Override
            protected void done() {
                try {
                    String summary = get();
                    setSupportBusy(false, summary);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    setSupportBusy(false, "Connection Error:\n" + cause.getMessage());
                }
            }
        }.execute();
    }

    private static String formatMoney(BigDecimal amount) {
        return String.format("PKR %,.2f", amount != null ? amount : BigDecimal.ZERO);
    }

    private static String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DATE_TIME_FORMAT) : "-";
    }

    private static class PhotoComboItem {
        private final HomeownerDAO.PhotoSummary photo;
        private final String label;

        PhotoComboItem(HomeownerDAO.PhotoSummary photo, String label) {
            this.photo = photo;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
