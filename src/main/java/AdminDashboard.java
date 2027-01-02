import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;

// Admin dashboard with simple pages:
// Overview, Create Project, Assign Projects,
// Create User and Manage Users.
public class AdminDashboard extends JFrame {

    private final int adminId;
    private final String adminName;
    private final AdminDAO dao = new AdminDAO();

    private JPanel contentPanel;
    private JLabel pageLabel;
    private final ArrayList<JButton> menuButtons = new ArrayList<>();

    private final Color SIDEBAR = new Color(16, 42, 78);
    private final Color BLUE = new Color(37, 99, 235);
    private final Color BACKGROUND = new Color(245, 247, 250);
    private final Color RED = new Color(220, 38, 38);
    private final Color GREEN = new Color(22, 163, 74);

    public AdminDashboard(int adminId, String adminName) {
        this.adminId = adminId;
        this.adminName = adminName;

        // Start Users REST API in background. Create User and
        // Manage Users pages call this API for account work.
        UserRestServer.startInBackground();

        setTitle("BuildTrack - Admin Dashboard");
        setSize(1280, 800);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        add(createSidebar(), BorderLayout.WEST);

        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(BACKGROUND);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(Color.WHITE);
        topPanel.setBorder(new EmptyBorder(18, 28, 18, 28));
        pageLabel = new JLabel("Workspace / Overview");
        pageLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        pageLabel.setForeground(Color.GRAY);
        topPanel.add(pageLabel, BorderLayout.WEST);
        mainPanel.add(topPanel, BorderLayout.NORTH);

        contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(BACKGROUND);
        mainPanel.add(contentPanel, BorderLayout.CENTER);

        add(mainPanel, BorderLayout.CENTER);

        showSection("Overview");
        setVisible(true);
    }

    // ---------------- Sidebar ----------------

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(SIDEBAR);
        sidebar.setPreferredSize(new Dimension(240, 800));

        JPanel top = new JPanel();
        top.setBackground(SIDEBAR);
        top.setLayout(new GridLayout(0, 1, 0, 8));
        top.setBorder(new EmptyBorder(28, 24, 20, 24));

        JLabel title = new JLabel("BuildTrack");
        title.setFont(new Font("Arial", Font.BOLD, 26));
        title.setForeground(Color.WHITE);
        top.add(title);

        JLabel subTitle = new JLabel("ADMIN WORKSPACE");
        subTitle.setFont(new Font("Arial", Font.BOLD, 11));
        subTitle.setForeground(new Color(170, 190, 220));
        top.add(subTitle);

        String[] menuItems = {
            "Overview", "Create Project", "Assign Projects",
            "Create User", "Manage Users"
        };

        for (int i = 0; i < menuItems.length; i++) {
            final String item = menuItems[i];
            JButton button = new JButton(item);
            button.setFont(new Font("Arial", Font.PLAIN, 14));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(12, 14, 12, 14));
            button.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    showSection(item);
                }
            });
            menuButtons.add(button);
            top.add(button);
        }
        sidebar.add(top, BorderLayout.NORTH);

        JPanel bottom = new JPanel();
        bottom.setBackground(SIDEBAR);
        bottom.setLayout(new GridLayout(0, 1, 0, 4));
        bottom.setBorder(new EmptyBorder(20, 24, 24, 24));

        JLabel nameLabel = new JLabel(adminName);
        nameLabel.setFont(new Font("Arial", Font.BOLD, 14));
        nameLabel.setForeground(Color.WHITE);
        bottom.add(nameLabel);

        JLabel roleLabel = new JLabel("Admin");
        roleLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        roleLabel.setForeground(new Color(170, 190, 220));
        bottom.add(roleLabel);

        JButton logoutButton = new JButton("Logout");
        logoutButton.setFont(new Font("Arial", Font.PLAIN, 14));
        logoutButton.setHorizontalAlignment(SwingConstants.LEFT);
        logoutButton.setBackground(SIDEBAR);
        logoutButton.setForeground(new Color(220, 228, 240));
        logoutButton.setFocusPainted(false);
        logoutButton.setBorder(new EmptyBorder(12, 0, 12, 14));
        logoutButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
                new LoginForm();
            }
        });
        bottom.add(logoutButton);
        sidebar.add(bottom, BorderLayout.SOUTH);

        return sidebar;
    }

    private void showSection(String section) {
        pageLabel.setText("Workspace / " + section);

        for (int i = 0; i < menuButtons.size(); i++) {
            JButton button = menuButtons.get(i);
            if (button.getText().equals(section)) {
                button.setBackground(BLUE);
                button.setForeground(Color.WHITE);
            } else {
                button.setBackground(SIDEBAR);
                button.setForeground(new Color(220, 228, 240));
            }
        }

        JPanel page;
        if (section.equals("Create Project")) {
            page = createProjectPanel();
        } else if (section.equals("Assign Projects")) {
            page = assignProjectsPanel();
        } else if (section.equals("Create User")) {
            page = createUserPanel();
        } else if (section.equals("Manage Users")) {
            page = manageUsersPanel();
        } else {
            page = overviewPanel();
        }

        contentPanel.removeAll();
        contentPanel.add(new JScrollPane(page), BorderLayout.CENTER);
        contentPanel.revalidate();
        contentPanel.repaint();
    }

    // ---------------- Small helper methods ----------------

    private JPanel pagePanel(String heading, String subHeading) {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setBackground(BACKGROUND);
        panel.setBorder(new EmptyBorder(28, 32, 28, 32));

        JPanel top = new JPanel(new GridLayout(0, 1, 0, 6));
        top.setBackground(BACKGROUND);

        JLabel headingLabel = new JLabel(heading);
        headingLabel.setFont(new Font("Arial", Font.BOLD, 28));
        top.add(headingLabel);

        JLabel subLabel = new JLabel(subHeading);
        subLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        subLabel.setForeground(Color.GRAY);
        top.add(subLabel);

        panel.add(top, BorderLayout.NORTH);
        return panel;
    }

    private JPanel whiteCard() {
        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(230, 233, 238)),
                new EmptyBorder(22, 24, 22, 24)));
        return card;
    }

    private JLabel formLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.PLAIN, 13));
        return label;
    }

    private JTextField textField() {
        JTextField field = new JTextField();
        field.setFont(new Font("Arial", Font.PLAIN, 14));
        field.setPreferredSize(new Dimension(420, 38));
        return field;
    }

    private JLabel errorLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.PLAIN, 11));
        label.setForeground(Color.GRAY);
        return label;
    }

    private JButton blueButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.BOLD, 13));
        button.setBackground(BLUE);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(11, 22, 11, 22));
        return button;
    }

    private void addRow(JPanel form, GridBagConstraints gbc, int row,
            String labelText, java.awt.Component field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        form.add(formLabel(labelText), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(field, gbc);
    }

    private void addErrorRow(JPanel form, GridBagConstraints gbc,
            int row, JLabel label) {
        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 1;
        form.add(label, gbc);
    }

    private GridBagConstraints formConstraints() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        return gbc;
    }

    private JTable makeTable(String[] columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.setFont(new Font("Arial", Font.PLAIN, 13));
        table.setRowHeight(34);
        table.getTableHeader().setFont(new Font("Arial", Font.BOLD, 13));
        table.getTableHeader().setBackground(SIDEBAR);
        table.getTableHeader().setForeground(Color.WHITE);
        table.setSelectionMode(
                javax.swing.ListSelectionModel.SINGLE_SELECTION);
        return table;
    }

    // Fill a dropdown with "id - name" items.
    private void fillCombo(JComboBox<String> combo, String role) {
        combo.removeAllItems();
        try {
            ArrayList<String[]> users = dao.getUsersByRole(role);
            for (int i = 0; i < users.size(); i++) {
                String[] user = users.get(i);
                combo.addItem(user[0] + " - " + user[1]);
            }
        } catch (Exception ex) {
            combo.addItem("Could not load " + role + "s");
        }
    }

    // Get the id part from a "id - name" dropdown item.
    private int comboId(JComboBox<String> combo) {
        Object selected = combo.getSelectedItem();
        if (selected == null) {
            return -1;
        }
        String text = selected.toString();
        int dash = text.indexOf(" - ");
        if (dash < 0) {
            return -1;
        }
        return Integer.parseInt(text.substring(0, dash));
    }

    private String comboName(JComboBox<String> combo) {
        Object selected = combo.getSelectedItem();
        if (selected == null) {
            return "";
        }
        String text = selected.toString();
        int dash = text.indexOf(" - ");
        if (dash < 0) {
            return text;
        }
        return text.substring(dash + 3);
    }

    // ---------------- Validation ----------------
    // Red box = wrong, green box = correct.
    // Checked live while typing, like LoginForm.

    private void markField(JTextField field, JLabel label,
            boolean valid, String message) {
        if (valid) {
            field.setBorder(new LineBorder(GREEN, 2));
            label.setForeground(GREEN);
        } else {
            field.setBorder(new LineBorder(RED, 2));
            label.setForeground(RED);
        }
        label.setText(message);
    }

    // Names: alphabetic characters only.
    private boolean checkName(JTextField field, JLabel label) {
        String name = field.getText().trim();
        if (name.matches("[A-Za-z]+( [A-Za-z]+)*")) {
            markField(field, label, true, "Name is valid.");
            return true;
        }
        markField(field, label, false,
                "Name must contain alphabetic characters only.");
        return false;
    }

    // Project name: alphabetic and numeric characters.
    private boolean checkProjectName(JTextField field, JLabel label) {
        String name = field.getText().trim();
        if (name.matches("[A-Za-z0-9]+( [A-Za-z0-9]+)*")) {
            markField(field, label, true, "Project name is valid.");
            return true;
        }
        markField(field, label, false,
                "Project name must contain letters and numbers only.");
        return false;
    }

    private boolean checkLocation(JTextField field, JLabel label) {
        String location = field.getText().trim();
        if (location.matches("[A-Za-z0-9 ,-]+")) {
            markField(field, label, true, "Location is valid.");
            return true;
        }
        markField(field, label, false, "Enter a valid location.");
        return false;
    }

    // Email: standard email format.
    private boolean checkEmail(JTextField field, JLabel label) {
        String email = field.getText().trim();
        if (email.matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            markField(field, label, true, "Email format is valid.");
            return true;
        }
        markField(field, label, false, "Enter a valid email address.");
        return false;
    }

    // Password: 8+ characters with uppercase, lowercase,
    // numeric and special characters.
    private boolean checkPassword(JPasswordField field, JLabel label) {
        String password = new String(field.getPassword());

        String missing = "";
        if (password.length() < 8) {
            missing += "at least 8 characters (" + password.length()
                    + "/8), ";
        }
        if (!password.matches(".*[A-Z].*")) {
            missing += "an uppercase letter, ";
        }
        if (!password.matches(".*[a-z].*")) {
            missing += "a lowercase letter, ";
        }
        if (!password.matches(".*[0-9].*")) {
            missing += "a number, ";
        }
        if (!password.matches(".*[^A-Za-z0-9].*")) {
            missing += "a special character, ";
        }

        if (missing.equals("")) {
            markField(field, label, true, "Password is strong.");
            return true;
        }
        missing = missing.substring(0, missing.length() - 2);
        markField(field, label, false, "Password needs: " + missing + ".");
        return false;
    }

    // Budget: number greater than 0.
    private boolean checkBudget(JTextField field, JLabel label) {
        try {
            double budget = Double.parseDouble(
                    field.getText().trim().replace(",", ""));
            if (budget > 0) {
                markField(field, label, true, "Budget is valid.");
                return true;
            }
        } catch (NumberFormatException ex) {
            // Wrong input, handled below.
        }
        markField(field, label, false,
                "Enter a valid budget greater than 0.");
        return false;
    }

    private double readBudget(JTextField field) {
        return Double.parseDouble(
                field.getText().trim().replace(",", ""));
    }

    // ---------------- Overview ----------------

    private JPanel overviewPanel() {
        JPanel panel = pagePanel("Welcome, " + adminName + "!",
                "All projects, supervisors and budgets at a glance.");

        JPanel cards = new JPanel(new GridLayout(1, 4, 16, 0));
        cards.setBackground(BACKGROUND);

        String projects = "-";
        String supervisors = "-";
        String homeowners = "-";
        String budget = "-";
        try {
            projects = String.valueOf(dao.countProjects());
            supervisors = String.valueOf(dao.countUsers("Supervisor"));
            homeowners = String.valueOf(dao.countUsers("Homeowner"));
            double total = dao.totalBudget();
            if (total >= 1000000000) {
                budget = String.format("Rs %.2fB", total / 1000000000);
            } else if (total >= 1000000) {
                budget = String.format("Rs %.1fM", total / 1000000);
            } else {
                budget = String.format("Rs %,.0f", total);
            }
        } catch (Exception ex) {
            // Cards stay as "-" if database is not reachable.
        }

        cards.add(statCard("Total Projects", projects, BLUE));
        cards.add(statCard("Supervisors", supervisors, GREEN));
        cards.add(statCard("Homeowners", homeowners,
                new Color(220, 145, 42)));
        cards.add(statCard("Total Budget", budget, SIDEBAR));

        JPanel center = new JPanel(new BorderLayout(0, 18));
        center.setBackground(BACKGROUND);
        center.add(cards, BorderLayout.NORTH);

        JPanel card = whiteCard();
        JLabel tableTitle = new JLabel("All Projects");
        tableTitle.setFont(new Font("Arial", Font.BOLD, 16));
        card.add(tableTitle, BorderLayout.NORTH);

        String[] columns = {"Project", "Homeowner", "Supervisor",
            "Budget", "Spent", "Progress", "Status"};
        JTable table = makeTable(columns);
        DefaultTableModel model = (DefaultTableModel) table.getModel();

        try {
            ArrayList<String[]> rows = dao.getAllProjects();
            for (int i = 0; i < rows.size(); i++) {
                model.addRow(rows.get(i));
            }
        } catch (Exception ex) {
            model.addRow(new String[]{"Could not load projects",
                "", "", "", "", "", ""});
        }

        card.add(new JScrollPane(table), BorderLayout.CENTER);
        center.add(card, BorderLayout.CENTER);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private JPanel statCard(String title, String value, Color color) {
        JPanel card = new JPanel(new GridLayout(0, 1, 0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(230, 233, 238)),
                new EmptyBorder(18, 20, 18, 20)));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 12));
        titleLabel.setForeground(Color.GRAY);
        card.add(titleLabel);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(new Font("Arial", Font.BOLD, 26));
        valueLabel.setForeground(color);
        card.add(valueLabel);

        return card;
    }

    // ---------------- Create Project ----------------
    // Only the project is created here.
    // Supervisor is assigned later from Assign Projects.

    private JPanel createProjectPanel() {
        JPanel panel = pagePanel("Create Project",
                "Create the project first. "
                + "Assign a supervisor later from Assign Projects.");

        JPanel card = whiteCard();
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints gbc = formConstraints();

        final JTextField nameField = textField();
        final JTextField locationField = textField();
        final JComboBox<String> homeownerCombo = new JComboBox<>();
        final JTextField budgetField = textField();
        final JLabel nameError = errorLabel("Letters and numbers only.");
        final JLabel locationError = errorLabel("Example: Rawalpindi");
        final JLabel budgetError = errorLabel("Example: 5000000");
        final JLabel statusLabel = errorLabel(" ");

        fillCombo(homeownerCombo, "Homeowner");

        nameField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                checkProjectName(nameField, nameError);
            }
        });
        locationField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                checkLocation(locationField, locationError);
            }
        });
        budgetField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                checkBudget(budgetField, budgetError);
            }
        });

        addRow(form, gbc, 0, "Project Name", nameField);
        addErrorRow(form, gbc, 1, nameError);
        addRow(form, gbc, 2, "Location", locationField);
        addErrorRow(form, gbc, 3, locationError);
        addRow(form, gbc, 4, "Homeowner", homeownerCombo);
        addRow(form, gbc, 5, "Total Budget (Rs)", budgetField);
        addErrorRow(form, gbc, 6, budgetError);

        JButton createButton = blueButton("Create Project");
        createButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                boolean valid = checkProjectName(nameField, nameError);
                valid = checkLocation(locationField, locationError)
                        && valid;
                valid = checkBudget(budgetField, budgetError) && valid;

                if (!valid) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText(
                            "Please correct the highlighted fields.");
                    return;
                }

                int homeownerId = comboId(homeownerCombo);
                if (homeownerId < 0) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText(
                            "Create a homeowner account first.");
                    return;
                }

                try {
                    dao.createProject(nameField.getText().trim(),
                            locationField.getText().trim(),
                            homeownerId, readBudget(budgetField),
                            adminId);
                    statusLabel.setForeground(GREEN);
                    statusLabel.setText("Project created: "
                            + nameField.getText().trim()
                            + ". Now assign it from Assign Projects.");
                    nameField.setText("");
                    locationField.setText("");
                    budgetField.setText("");
                } catch (Exception ex) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText("Could not create project: "
                            + ex.getMessage());
                }
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.setBackground(Color.WHITE);
        buttons.add(createButton);

        card.add(form, BorderLayout.NORTH);
        card.add(buttons, BorderLayout.CENTER);
        card.add(statusLabel, BorderLayout.SOUTH);
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    // ---------------- Assign Projects ----------------
    // Only unassigned projects are shown in this table.
    // Once assigned, a project disappears from here, so it
    // cannot be assigned to a second supervisor.

    private JPanel assignProjectsPanel() {
        JPanel panel = pagePanel("Assign Projects",
                "Only unassigned projects are shown here. "
                + "Select one and give it to a supervisor.");

        JPanel center = new JPanel(new BorderLayout(0, 18));
        center.setBackground(BACKGROUND);

        JPanel tableCard = whiteCard();
        JLabel tableTitle = new JLabel("Unassigned Projects");
        tableTitle.setFont(new Font("Arial", Font.BOLD, 16));
        tableCard.add(tableTitle, BorderLayout.NORTH);

        String[] columns = {"ID", "Project", "Homeowner",
            "Budget", "Status"};
        final JTable table = makeTable(columns);
        DefaultTableModel model = (DefaultTableModel) table.getModel();

        final ArrayList<String[]> projects = new ArrayList<>();
        try {
            projects.addAll(dao.getUnassignedProjects());
            for (int i = 0; i < projects.size(); i++) {
                String[] p = projects.get(i);
                model.addRow(new String[]{p[0], p[1], p[2], p[3], p[4]});
            }
        } catch (Exception ex) {
            // Table stays empty if database is not reachable.
        }

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(700, 220));
        tableCard.add(scrollPane, BorderLayout.CENTER);
        center.add(tableCard, BorderLayout.NORTH);

        JPanel card = whiteCard();
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints gbc = formConstraints();

        final JLabel selectedLabel =
                new JLabel("No project selected.");
        final JComboBox<String> supervisorCombo = new JComboBox<>();
        final JTextField budgetField = textField();
        final JLabel budgetError = errorLabel("Example: 5000000");
        final JLabel statusLabel = errorLabel(" ");

        if (projects.isEmpty()) {
            statusLabel.setText(
                    "No unassigned projects. Create a project first.");
        }

        fillCombo(supervisorCombo, "Supervisor");

        budgetField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                checkBudget(budgetField, budgetError);
            }
        });

        // When a project row is selected, fill its budget.
        table.getSelectionModel().addListSelectionListener(
                new javax.swing.event.ListSelectionListener() {
            @Override
            public void valueChanged(
                    javax.swing.event.ListSelectionEvent e) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    String[] p = projects.get(row);
                    selectedLabel.setText("Selected: " + p[1]);
                    budgetField.setText(p[5]);
                    checkBudget(budgetField, budgetError);
                }
            }
        });

        addRow(form, gbc, 0, "Project", selectedLabel);
        addRow(form, gbc, 1, "Supervisor", supervisorCombo);
        addRow(form, gbc, 2, "Total Budget (Rs)", budgetField);
        addErrorRow(form, gbc, 3, budgetError);

        JButton assignButton = blueButton("Assign Project");
        assignButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = table.getSelectedRow();
                if (row < 0) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText("Select a project first.");
                    return;
                }
                if (!checkBudget(budgetField, budgetError)) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText(
                            "Please correct the highlighted field.");
                    return;
                }

                int supervisorId = comboId(supervisorCombo);
                if (supervisorId < 0) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText(
                            "Create a supervisor account first.");
                    return;
                }

                String[] p = projects.get(row);
                int projectId = Integer.parseInt(p[0]);

                try {
                    boolean assigned = dao.assignProject(projectId,
                            supervisorId, comboName(supervisorCombo),
                            readBudget(budgetField), adminId);

                    if (assigned) {
                        // Reload page so the project disappears
                        // from the unassigned list.
                        showSection("Assign Projects");
                    } else {
                        statusLabel.setForeground(RED);
                        statusLabel.setText("This project already has "
                                + "a supervisor. It cannot be "
                                + "assigned again.");
                    }
                } catch (Exception ex) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText("Could not assign project: "
                            + ex.getMessage());
                }
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.setBackground(Color.WHITE);
        buttons.add(assignButton);

        card.add(form, BorderLayout.NORTH);
        card.add(buttons, BorderLayout.CENTER);
        card.add(statusLabel, BorderLayout.SOUTH);
        center.add(card, BorderLayout.CENTER);

        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    // ---------------- Create User ----------------

    private JPanel createUserPanel() {
        JPanel panel = pagePanel("Create User",
                "Create a supervisor or homeowner account. "
                + "The password is hashed automatically.");

        JPanel card = whiteCard();
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        GridBagConstraints gbc = formConstraints();

        final JTextField nameField = textField();
        final JTextField emailField = textField();
        final JPasswordField passwordField = new JPasswordField();
        passwordField.setFont(new Font("Arial", Font.PLAIN, 14));
        passwordField.setPreferredSize(new Dimension(420, 38));
        final JComboBox<String> roleCombo = new JComboBox<>(
                new String[]{"Supervisor", "Homeowner"});

        final JLabel nameError =
                errorLabel("Alphabetic characters only.");
        final JLabel emailError =
                errorLabel("Example: name@example.com");
        final JLabel passwordError = errorLabel(
                "At least 8 characters with uppercase, lowercase, "
                + "number and special character.");
        final JLabel statusLabel = errorLabel(" ");

        nameField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                checkName(nameField, nameError);
            }
        });
        emailField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                checkEmail(emailField, emailError);
            }
        });
        passwordField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                checkPassword(passwordField, passwordError);
            }
        });

        addRow(form, gbc, 0, "Full Name", nameField);
        addErrorRow(form, gbc, 1, nameError);
        addRow(form, gbc, 2, "Email", emailField);
        addErrorRow(form, gbc, 3, emailError);
        addRow(form, gbc, 4, "Password", passwordField);
        addErrorRow(form, gbc, 5, passwordError);
        addRow(form, gbc, 6, "Role", roleCombo);

        JButton createButton = blueButton("Create User");
        createButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                boolean valid = checkName(nameField, nameError);
                valid = checkEmail(emailField, emailError) && valid;
                valid = checkPassword(passwordField, passwordError)
                        && valid;

                if (!valid) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText(
                            "Please correct the highlighted fields.");
                    return;
                }

                String name = nameField.getText().trim();
                String email = emailField.getText().trim();
                String password = new String(passwordField.getPassword());
                String role = roleCombo.getSelectedItem().toString();

                try {
                    // POST /users through REST API.
                    // Body format: name|email|password|role
                    String body = name + "|" + email + "|"
                            + password + "|" + role;
                    sendApiRequest("POST", "/users", body);
                    statusLabel.setForeground(GREEN);
                    statusLabel.setText(role + " account created for "
                            + name + ".");
                    nameField.setText("");
                    emailField.setText("");
                    passwordField.setText("");
                } catch (Exception ex) {
                    statusLabel.setForeground(RED);
                    if (ex.getMessage() != null
                            && ex.getMessage().contains("duplicate")) {
                        statusLabel.setText(
                                "An account with this email "
                                + "already exists.");
                    } else {
                        statusLabel.setText("Could not create user: "
                                + ex.getMessage());
                    }
                }
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.setBackground(Color.WHITE);
        buttons.add(createButton);

        card.add(form, BorderLayout.NORTH);
        card.add(buttons, BorderLayout.CENTER);
        card.add(statusLabel, BorderLayout.SOUTH);
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    // ---------------- Manage Users ----------------
    // Admin can delete accounts from here.
    // If an account is linked with projects or history, the
    // database does not allow deleting it, so admin can
    // deactivate it instead. Inactive users cannot log in.

    private JPanel manageUsersPanel() {
        JPanel panel = pagePanel("Manage Users",
                "Select an account to delete or deactivate it.");

        JPanel center = new JPanel(new BorderLayout(0, 18));
        center.setBackground(BACKGROUND);

        JPanel card = whiteCard();
        JLabel tableTitle = new JLabel("All Accounts");
        tableTitle.setFont(new Font("Arial", Font.BOLD, 16));
        card.add(tableTitle, BorderLayout.NORTH);

        String[] columns = {"ID", "Name", "Email", "Role", "Status"};
        final JTable table = makeTable(columns);
        DefaultTableModel model = (DefaultTableModel) table.getModel();

        final ArrayList<String[]> users = new ArrayList<>();
        try {
            // GET /users through REST API when this menu opens.
            String answer = sendApiRequest("GET", "/users", null);
            users.addAll(parseUsers(answer));
            for (int i = 0; i < users.size(); i++) {
                model.addRow(users.get(i));
            }
        } catch (Exception ex) {
            // Table stays empty if database is not reachable.
        }

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(700, 320));
        card.add(scrollPane, BorderLayout.CENTER);
        center.add(card, BorderLayout.NORTH);

        final JLabel statusLabel = errorLabel(" ");

        JButton deleteButton = blueButton("Delete Account");
        deleteButton.setBackground(RED);
        deleteButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = table.getSelectedRow();
                if (row < 0) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText("Select an account first.");
                    return;
                }

                String[] user = users.get(row);
                int userId = Integer.parseInt(user[0]);

                if (userId == adminId) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText(
                            "You cannot delete your own admin account.");
                    return;
                }

                int confirm = JOptionPane.showConfirmDialog(
                        AdminDashboard.this,
                        "Delete account of " + user[1]
                        + " (" + user[3] + ")?",
                        "Delete Account",
                        JOptionPane.YES_NO_OPTION);

                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }

                try {
                    // DELETE /users/{id} through REST API.
                    sendApiRequest("DELETE", "/users/" + userId, null);
                    showSection("Manage Users");
                } catch (Exception ex) {
                    // Account is linked with projects/history,
                    // so offer deactivation instead.
                    int choice = JOptionPane.showConfirmDialog(
                            AdminDashboard.this,
                            "This account cannot be deleted because "
                            + "it is linked with projects or history.\n"
                            + "Deactivate it instead? "
                            + "The user will not be able to log in.",
                            "Cannot Delete Account",
                            JOptionPane.YES_NO_OPTION);

                    if (choice == JOptionPane.YES_OPTION) {
                        try {
                            // PUT /users/{id} through REST API.
                            sendApiRequest("PUT", "/users/" + userId,
                                    "false");
                            showSection("Manage Users");
                        } catch (Exception ex2) {
                            statusLabel.setForeground(RED);
                            statusLabel.setText("Could not deactivate: "
                                    + ex2.getMessage());
                        }
                    }
                }
            }
        });

        JButton activeButton = blueButton("Activate / Deactivate");
        activeButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = table.getSelectedRow();
                if (row < 0) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText("Select an account first.");
                    return;
                }

                String[] user = users.get(row);
                int userId = Integer.parseInt(user[0]);

                if (userId == adminId) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText(
                            "You cannot deactivate your own account.");
                    return;
                }

                boolean makeActive = user[4].equals("Inactive");
                try {
                    // PUT /users/{id} through REST API.
                    sendApiRequest("PUT", "/users/" + userId,
                            String.valueOf(makeActive));
                    showSection("Manage Users");
                } catch (Exception ex) {
                    statusLabel.setForeground(RED);
                    statusLabel.setText("Could not update account: "
                            + ex.getMessage());
                }
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.setBackground(BACKGROUND);
        buttons.add(deleteButton);
        buttons.add(activeButton);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(BACKGROUND);
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(statusLabel, BorderLayout.SOUTH);
        center.add(bottom, BorderLayout.CENTER);

        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    // ---------------- Users REST API calls ----------------
    // These small methods send requests to UserRestServer.
    // Create User uses POST, Manage Users uses GET,
    // Activate/Deactivate uses PUT, Delete uses DELETE.

    private String sendApiRequest(String method, String path,
            String body) throws Exception {

        URL url = new URL("http://localhost:8080" + path);
        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(10000);

        if (body != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty(
                    "Content-Type", "text/plain");
            OutputStream output = connection.getOutputStream();
            output.write(body.getBytes(StandardCharsets.UTF_8));
            output.close();
        }

        int status = connection.getResponseCode();
        InputStream input;
        if (status >= 200 && status < 300) {
            input = connection.getInputStream();
        } else {
            input = connection.getErrorStream();
        }

        String response = "";
        if (input != null) {
            response = new String(input.readAllBytes(),
                    StandardCharsets.UTF_8);
            input.close();
        }

        if (status < 200 || status >= 300) {
            throw new Exception(response);
        }
        return response;
    }

    // Change GET /users answer into table rows.
    // Each line is: id|name|email|role|status
    private ArrayList<String[]> parseUsers(String answer) {
        ArrayList<String[]> users = new ArrayList<>();
        String[] lines = answer.split("\n");

        for (String line : lines) {
            if (line.trim().isEmpty()) {
                continue;
            }
            users.add(line.split("\\|", -1));
        }
        return users;
    }
}
