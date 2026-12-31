import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Supervisor budget and expenses: pick a project to see its
 * budget, amount spent and remaining amount, add expenses,
 * and delete them. Saving goes through ProjectExpenseDAO,
 * which keeps projects.amount_spent and project_history
 * in sync.
 */
public class BudgetExpensesPanel extends JPanel {

    private final Color BACKGROUND = new Color(245, 247, 251);
    private final Color TEXT = new Color(45, 55, 72);
    private final Color MUTED = new Color(110, 120, 135);
    private final Color BLUE = new Color(47, 101, 200);
    private final Color SIDEBAR = new Color(23, 43, 77);
    private final Color GREEN = new Color(37, 145, 93);
    private final Color ORANGE = new Color(220, 145, 42);
    private final Color RED = new Color(200, 60, 60);

    private final int supervisorId;
    private final ProjectExpenseDAO expenseDAO =
            new ProjectExpenseDAO();

    private final List<Map<String, Object>> projects =
            new ArrayList<>();
    private final List<Map<String, Object>> expenses =
            new ArrayList<>();

    private JComboBox<String> projectBox;
    private JLabel statusLabel;
    private JLabel budgetValue;
    private JLabel spentValue;
    private JLabel remainingValue;
    private JProgressBar budgetBar;
    private JComboBox<String> categoryBox;
    private JTextField amountField;
    private JTextField dateField;
    private JTextField descriptionField;
    private JButton addButton;
    private JButton deleteButton;
    private DefaultTableModel tableModel;
    private JTable table;

    public BudgetExpensesPanel(int supervisorId) {
        this.supervisorId = supervisorId;

        setLayout(new BorderLayout(15, 14));
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(24, 30, 24, 30));

        add(createHeading(), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setBackground(BACKGROUND);
        center.add(createSummaryCard(), BorderLayout.NORTH);
        center.add(createFormCard(), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        add(createExpensesCard(), BorderLayout.SOUTH);

        loadProjects(null);
    }

    private JPanel createHeading() {
        JPanel heading = new JPanel(new BorderLayout());
        heading.setBackground(BACKGROUND);

        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setBackground(BACKGROUND);

        JLabel title = new JLabel("Budget and Expenses");
        title.setFont(new Font("Arial", Font.BOLD, 26));
        title.setForeground(TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        statusLabel = new JLabel("Loading projects...");
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 13));
        statusLabel.setForeground(MUTED);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        left.add(title);
        left.add(Box.createVerticalStrut(4));
        left.add(statusLabel);
        heading.add(left, BorderLayout.WEST);

        projectBox = new JComboBox<>();
        projectBox.setFont(new Font("Arial", Font.PLAIN, 14));
        projectBox.setPreferredSize(new Dimension(260, 36));
        projectBox.addActionListener(e -> onProjectSelected());

        JPanel right = new JPanel(new FlowLayout(
                FlowLayout.RIGHT, 0, 6));
        right.setBackground(BACKGROUND);
        right.add(projectBox);
        heading.add(right, BorderLayout.EAST);

        return heading;
    }

    private JPanel createSummaryCard() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(230, 234, 240)),
                new EmptyBorder(14, 18, 14, 18)));

        JPanel stats = new JPanel(new GridLayout(1, 3, 16, 0));
        stats.setBackground(Color.WHITE);

        budgetValue = new JLabel("-");
        spentValue = new JLabel("-");
        remainingValue = new JLabel("-");

        stats.add(statBlock("Total Budget", budgetValue, BLUE));
        stats.add(statBlock("Amount Spent", spentValue, ORANGE));
        stats.add(statBlock("Remaining", remainingValue, GREEN));
        card.add(stats, BorderLayout.NORTH);

        budgetBar = new JProgressBar(0, 100);
        budgetBar.setStringPainted(true);
        budgetBar.setForeground(BLUE);
        budgetBar.setBackground(new Color(235, 238, 243));
        budgetBar.setPreferredSize(new Dimension(0, 24));
        card.add(budgetBar, BorderLayout.SOUTH);

        return card;
    }

    private JPanel statBlock(String title, JLabel value,
            Color accent) {
        JPanel block = new JPanel();
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        block.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 12));
        titleLabel.setForeground(MUTED);

        value.setFont(new Font("Arial", Font.BOLD, 20));
        value.setForeground(accent);

        block.add(titleLabel);
        block.add(Box.createVerticalStrut(3));
        block.add(value);
        return block;
    }

    private JPanel createFormCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(230, 234, 240)),
                new EmptyBorder(12, 18, 12, 18)));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.anchor = GridBagConstraints.WEST;

        categoryBox = new JComboBox<>(new String[]{
                "Cement", "Bricks", "Steel", "Labour", "Sand",
                "Electrical", "Plumbing", "Paint", "Other"});
        categoryBox.setFont(new Font("Arial", Font.PLAIN, 14));

        amountField = new JTextField(12);
        amountField.setFont(new Font("Arial", Font.PLAIN, 14));

        dateField = new JTextField(
                LocalDate.now().toString(), 10);
        dateField.setFont(new Font("Arial", Font.PLAIN, 14));

        descriptionField = new JTextField(28);
        descriptionField.setFont(
                new Font("Arial", Font.PLAIN, 14));

        addButton = new JButton("Add Expense");
        addButton.setBackground(BLUE);
        addButton.setForeground(Color.WHITE);
        addButton.setFont(new Font("Arial", Font.BOLD, 14));
        addButton.setFocusPainted(false);
        addButton.setBorder(new EmptyBorder(10, 18, 10, 18));
        addButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        addButton.addActionListener(e -> addExpense());

        c.gridx = 0; c.gridy = 0;
        card.add(label("Category"), c);
        c.gridx = 1;
        card.add(categoryBox, c);
        c.gridx = 2;
        card.add(label("Amount (Rs)"), c);
        c.gridx = 3;
        card.add(amountField, c);
        c.gridx = 4;
        card.add(label("Date"), c);
        c.gridx = 5;
        card.add(dateField, c);

        c.gridx = 0; c.gridy = 1;
        card.add(label("Description"), c);
        c.gridx = 1; c.gridwidth = 3;
        c.fill = GridBagConstraints.HORIZONTAL;
        card.add(descriptionField, c);
        c.gridwidth = 1; c.fill = GridBagConstraints.NONE;
        c.gridx = 4;
        card.add(addButton, c);

        return card;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 13));
        label.setForeground(TEXT);
        return label;
    }

    private JPanel createExpensesCard() {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(230, 234, 240)),
                new EmptyBorder(12, 14, 12, 14)));
        card.setPreferredSize(new Dimension(0, 280));

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Color.WHITE);

        JLabel title = new JLabel("Expenses");
        title.setFont(new Font("Arial", Font.BOLD, 16));
        title.setForeground(TEXT);

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setBackground(Color.WHITE);

        deleteButton = smallButton("Delete Selected", RED);
        deleteButton.addActionListener(e -> deleteExpense());

        JButton refresh = smallButton("Refresh", BLUE);
        refresh.addActionListener(e -> loadProjects(null));

        buttons.add(deleteButton);
        buttons.add(refresh);

        top.add(title, BorderLayout.WEST);
        top.add(buttons, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(
                new String[]{"Date", "Category", "Description",
                        "Amount (Rs)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setFont(new Font("Arial", Font.PLAIN, 13));
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(225, 236, 252));
        table.setSelectionForeground(TEXT);
        table.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 13));
        table.getTableHeader().setBackground(SIDEBAR);
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setPreferredSize(
                new Dimension(0, 34));

        int[] widths = {140, 160, 520, 160};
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
                setForeground(TEXT);
                setFont(new Font("Arial",
                        col == 3 ? Font.BOLD : Font.PLAIN, 13));
                setHorizontalAlignment(col == 3
                        ? RIGHT : LEFT);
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

    private JButton smallButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.setForeground(color);
        button.setBackground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(220, 227, 237)),
                new EmptyBorder(6, 12, 6, 12)));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return button;
    }

    private Map<String, Object> selectedProject() {
        int index = projectBox.getSelectedIndex();
        if (index < 0 || index >= projects.size()) {
            return null;
        }
        return projects.get(index);
    }

    private String money(BigDecimal value) {
        NumberFormat format = NumberFormat.getNumberInstance(
                Locale.US);
        format.setMaximumFractionDigits(0);
        return "Rs " + format.format(value);
    }

    private void onProjectSelected() {
        Map<String, Object> project = selectedProject();
        if (project == null) {
            return;
        }

        BigDecimal budget =
                (BigDecimal) project.get("total_budget");
        BigDecimal spent =
                (BigDecimal) project.get("amount_spent");
        BigDecimal remaining = budget.subtract(spent);

        budgetValue.setText(money(budget));
        spentValue.setText(money(spent));
        remainingValue.setText(money(remaining));
        remainingValue.setForeground(
                remaining.signum() < 0 ? RED : GREEN);

        int percent = budget.signum() == 0 ? 0
                : spent.multiply(BigDecimal.valueOf(100))
                        .divide(budget, 0,
                                RoundingMode.HALF_UP)
                        .intValue();
        budgetBar.setValue(Math.min(100, Math.max(0, percent)));
        budgetBar.setString(percent + "% of budget used");
        budgetBar.setForeground(percent >= 100 ? RED
                : percent >= 80 ? ORANGE : BLUE);

        loadExpenses();
    }

    private void loadProjects(String message) {
        statusLabel.setText("Loading...");
        addButton.setEnabled(false);

        new SwingWorker<List<Map<String, Object>>, Void>() {
            @Override
            protected List<Map<String, Object>>
                    doInBackground() throws Exception {
                return expenseDAO.getProjectsForSupervisor(
                        supervisorId);
            }

            @Override
            protected void done() {
                try {
                    int keepIndex =
                            projectBox.getSelectedIndex();
                    projects.clear();
                    projects.addAll(get());

                    projectBox.removeAllItems();
                    for (Map<String, Object> project : projects) {
                        projectBox.addItem((String) project.get(
                                "project_name"));
                    }

                    if (!projects.isEmpty()) {
                        projectBox.setSelectedIndex(
                                keepIndex >= 0
                                && keepIndex < projects.size()
                                        ? keepIndex : 0);
                        onProjectSelected();
                    }

                    statusLabel.setText(message != null
                            ? message
                            : "Pick a project, then add its "
                            + "expenses below.");
                    addButton.setEnabled(!projects.isEmpty());

                } catch (Exception ex) {
                    statusLabel.setText(
                            "Could not load projects.");
                    showError(ex);
                }
            }
        }.execute();
    }

    private void loadExpenses() {
        Map<String, Object> project = selectedProject();
        if (project == null) {
            return;
        }
        int projectId = (Integer) project.get("project_id");

        new SwingWorker<List<Map<String, Object>>, Void>() {
            @Override
            protected List<Map<String, Object>>
                    doInBackground() throws Exception {
                return expenseDAO.getExpensesForProject(
                        projectId, supervisorId);
            }

            @Override
            protected void done() {
                try {
                    expenses.clear();
                    expenses.addAll(get());

                    DateTimeFormatter format =
                            DateTimeFormatter.ofPattern(
                                    "dd MMM yyyy");
                    tableModel.setRowCount(0);
                    for (Map<String, Object> expense
                            : expenses) {
                        Date date = (Date) expense.get(
                                "expense_date");
                        tableModel.addRow(new Object[]{
                            date == null ? ""
                                    : date.toLocalDate()
                                            .format(format),
                            expense.get("expense_name"),
                            expense.get("description"),
                            money((BigDecimal) expense.get(
                                    "amount"))
                        });
                    }

                } catch (Exception ex) {
                    statusLabel.setText(
                            "Could not load expenses. "
                            + "Is the project_expenses table "
                            + "created in Neon?");
                    showError(ex);
                }
            }
        }.execute();
    }

    private void addExpense() {
        Map<String, Object> project = selectedProject();
        if (project == null) {
            return;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(
                    amountField.getText().trim()
                            .replace(",", ""));
            if (amount.signum() <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Enter a valid amount greater than 0.",
                    "Budget and Expenses",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        LocalDate date;
        try {
            date = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this,
                    "Enter the date as YYYY-MM-DD, "
                    + "for example 2026-12-31.",
                    "Budget and Expenses",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        BigDecimal budget =
                (BigDecimal) project.get("total_budget");
        BigDecimal spent =
                (BigDecimal) project.get("amount_spent");
        if (spent.add(amount).compareTo(budget) > 0) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "This expense goes over the project budget.\n"
                    + "Budget: " + money(budget)
                    + ", already spent: " + money(spent)
                    + ", this expense: " + money(amount)
                    + ".\nAdd it anyway?",
                    "Over Budget",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }

        int projectId = (Integer) project.get("project_id");
        String category =
                (String) categoryBox.getSelectedItem();
        String description = descriptionField.getText().trim();

        addButton.setEnabled(false);
        statusLabel.setText("Saving expense...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                expenseDAO.addExpense(projectId, supervisorId,
                        category, description, amount, date);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    amountField.setText("");
                    descriptionField.setText("");
                    loadProjects("Expense added: " + category
                            + " - " + money(amount) + ".");
                } catch (Exception ex) {
                    addButton.setEnabled(true);
                    statusLabel.setText("Save failed.");
                    showError(ex);
                }
            }
        }.execute();
    }

    private void deleteExpense() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= expenses.size()) {
            JOptionPane.showMessageDialog(this,
                    "Select an expense in the table first.",
                    "Budget and Expenses",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Map<String, Object> expense = expenses.get(row);
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete this expense?\n"
                + expense.get("expense_name") + " - "
                + money((BigDecimal) expense.get("amount"))
                + "\nThe amount will be taken back off "
                + "Amount Spent.",
                "Delete Expense",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        int expenseId = (Integer) expense.get("expense_id");
        deleteButton.setEnabled(false);
        statusLabel.setText("Deleting expense...");

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                expenseDAO.deleteExpense(expenseId,
                        supervisorId);
                return null;
            }

            @Override
            protected void done() {
                deleteButton.setEnabled(true);
                try {
                    get();
                    loadProjects("Expense deleted.");
                } catch (Exception ex) {
                    statusLabel.setText("Delete failed.");
                    showError(ex);
                }
            }
        }.execute();
    }

    private void showError(Exception ex) {
        Throwable cause = ex.getCause() != null
                ? ex.getCause() : ex;
        String message = cause instanceof SQLException
                && cause.getMessage() != null
                ? cause.getMessage()
                : String.valueOf(cause.getMessage());
        JOptionPane.showMessageDialog(this, message,
                "Budget and Expenses",
                JOptionPane.ERROR_MESSAGE);
    }
}
