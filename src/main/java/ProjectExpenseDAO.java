import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Budget and expenses for the supervisor. Expenses live in
 * project_expenses; adding or deleting one also adjusts
 * projects.amount_spent and writes a project_history entry,
 * all in one transaction.
 */
public class ProjectExpenseDAO {

    public List<Map<String, Object>> getProjectsForSupervisor(
            int supervisorId) throws SQLException {

        List<Map<String, Object>> projects = new ArrayList<>();

        String sql = """
            SELECT project_id, project_name,
                   total_budget, amount_spent
            FROM projects
            WHERE supervisor_id = ?
            ORDER BY project_id
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, supervisorId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> project =
                            new LinkedHashMap<>();
                    project.put("project_id",
                            rs.getInt("project_id"));
                    project.put("project_name",
                            rs.getString("project_name"));
                    project.put("total_budget",
                            rs.getBigDecimal("total_budget"));
                    project.put("amount_spent",
                            rs.getBigDecimal("amount_spent"));
                    projects.add(project);
                }
            }
        }

        return projects;
    }

    public List<Map<String, Object>> getExpensesForProject(
            int projectId, int supervisorId)
            throws SQLException {

        List<Map<String, Object>> expenses = new ArrayList<>();

        String sql = """
            SELECT e.expense_id, e.expense_name, e.description,
                   e.amount, e.expense_date
            FROM project_expenses e
            JOIN projects p ON e.project_id = p.project_id
            WHERE e.project_id = ? AND p.supervisor_id = ?
            ORDER BY e.expense_date DESC, e.expense_id DESC
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, projectId);
            ps.setInt(2, supervisorId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> expense =
                            new LinkedHashMap<>();
                    expense.put("expense_id",
                            rs.getInt("expense_id"));
                    expense.put("expense_name",
                            rs.getString("expense_name"));
                    expense.put("description",
                            rs.getString("description"));
                    expense.put("amount",
                            rs.getBigDecimal("amount"));
                    expense.put("expense_date",
                            rs.getDate("expense_date"));
                    expenses.add(expense);
                }
            }
        }

        return expenses;
    }

    public void addExpense(int projectId, int supervisorId,
            String expenseName, String description,
            BigDecimal amount, LocalDate expenseDate)
            throws SQLException {

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                String insertSql = """
                    INSERT INTO project_expenses
                    (project_id, expense_name, description,
                     amount, expense_date, supervisor_id)
                    SELECT ?, ?, ?, ?, ?, ?
                    WHERE EXISTS (
                        SELECT 1 FROM projects
                        WHERE project_id = ?
                        AND supervisor_id = ?
                    )
                    """;

                int inserted;
                try (PreparedStatement ps =
                        con.prepareStatement(insertSql)) {
                    ps.setInt(1, projectId);
                    ps.setString(2, expenseName);
                    ps.setString(3, description);
                    ps.setBigDecimal(4, amount);
                    ps.setDate(5, Date.valueOf(expenseDate));
                    ps.setInt(6, supervisorId);
                    ps.setInt(7, projectId);
                    ps.setInt(8, supervisorId);
                    inserted = ps.executeUpdate();
                }

                if (inserted == 0) {
                    throw new SQLException(
                        "Project not found or not assigned "
                        + "to this supervisor.");
                }

                updateAmountSpent(con, projectId, supervisorId,
                        amount);

                addHistory(con, projectId, supervisorId,
                        "Expense added: " + expenseName
                        + " - Rs " + amount.toPlainString()
                        + (description == null
                                || description.trim().isEmpty()
                                ? ""
                                : " (" + description.trim()
                                        + ")"));

                con.commit();

            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public void deleteExpense(int expenseId, int supervisorId)
            throws SQLException {

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                int projectId;
                String expenseName;
                BigDecimal amount;

                String selectSql = """
                    SELECT e.project_id, e.expense_name, e.amount
                    FROM project_expenses e
                    JOIN projects p
                        ON e.project_id = p.project_id
                    WHERE e.expense_id = ?
                    AND p.supervisor_id = ?
                    FOR UPDATE OF e
                    """;

                try (PreparedStatement ps =
                        con.prepareStatement(selectSql)) {
                    ps.setInt(1, expenseId);
                    ps.setInt(2, supervisorId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "Expense not found or not on "
                                + "your project.");
                        }
                        projectId = rs.getInt("project_id");
                        expenseName =
                                rs.getString("expense_name");
                        amount = rs.getBigDecimal("amount");
                    }
                }

                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM project_expenses "
                        + "WHERE expense_id = ?")) {
                    ps.setInt(1, expenseId);
                    ps.executeUpdate();
                }

                updateAmountSpent(con, projectId, supervisorId,
                        amount.negate());

                addHistory(con, projectId, supervisorId,
                        "Expense removed: " + expenseName
                        + " - Rs " + amount.toPlainString());

                con.commit();

            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    private void updateAmountSpent(Connection con, int projectId,
            int supervisorId, BigDecimal delta)
            throws SQLException {

        String sql = """
            UPDATE projects
            SET amount_spent = GREATEST(0, amount_spent + ?),
                updated_at = CURRENT_TIMESTAMP
            WHERE project_id = ? AND supervisor_id = ?
            """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, delta);
            ps.setInt(2, projectId);
            ps.setInt(3, supervisorId);
            ps.executeUpdate();
        }
    }

    private void addHistory(Connection con, int projectId,
            int actorId, String details) throws SQLException {

        String sql = """
            INSERT INTO project_history
            (project_id, actor_user_id, action, details)
            VALUES (?, ?, 'Updated', ?)
            """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, projectId);
            ps.setInt(2, actorId);
            ps.setString(3, details);
            ps.executeUpdate();
        }
    }
}
