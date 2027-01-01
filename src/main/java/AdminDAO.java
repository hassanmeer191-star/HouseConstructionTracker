import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

// Simple database methods for the Admin dashboard.
public class AdminDAO {

    // Count total projects.
    public int countProjects() throws SQLException {
        String sql = "SELECT COUNT(*) FROM projects";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    // Count active users of one role, e.g. Supervisor.
    public int countUsers(String role) throws SQLException {
        String sql = "SELECT COUNT(*) FROM users "
                + "WHERE role = ? AND is_active = TRUE";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // Add the budget of all projects.
    public double totalBudget() throws SQLException {
        String sql = "SELECT COALESCE(SUM(total_budget), 0) FROM projects";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getDouble(1);
        }
    }

    // All projects for the Overview table.
    // LEFT JOIN is used for supervisor because a new project
    // has no supervisor until admin assigns one.
    public ArrayList<String[]> getAllProjects() throws SQLException {
        String sql = "SELECT p.project_name, h.full_name, s.full_name, "
                + "p.total_budget, p.amount_spent, p.progress_percent, p.status "
                + "FROM projects p "
                + "JOIN users h ON p.homeowner_id = h.user_id "
                + "LEFT JOIN users s ON p.supervisor_id = s.user_id "
                + "ORDER BY p.project_id";

        ArrayList<String[]> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String supervisor = rs.getString(3);
                if (supervisor == null) {
                    supervisor = "Not assigned";
                }
                String[] row = {
                    rs.getString(1),
                    rs.getString(2),
                    supervisor,
                    String.format("Rs %,.0f", rs.getDouble(4)),
                    String.format("Rs %,.0f", rs.getDouble(5)),
                    rs.getInt(6) + "%",
                    rs.getString(7)
                };
                list.add(row);
            }
        }
        return list;
    }

    // Only projects which have no supervisor yet.
    // Assigned projects are not shown, so the same project
    // cannot be given to another supervisor.
    public ArrayList<String[]> getUnassignedProjects() throws SQLException {
        String sql = "SELECT p.project_id, p.project_name, h.full_name, "
                + "p.total_budget, p.status "
                + "FROM projects p "
                + "JOIN users h ON p.homeowner_id = h.user_id "
                + "WHERE p.supervisor_id IS NULL "
                + "ORDER BY p.project_id";

        ArrayList<String[]> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String[] row = {
                    rs.getString(1),
                    rs.getString(2),
                    rs.getString(3),
                    String.format("Rs %,.0f", rs.getDouble(4)),
                    rs.getString(5),
                    String.valueOf((long) rs.getDouble(4))
                };
                list.add(row);
            }
        }
        return list;
    }

    // Active users of one role, for dropdowns.
    // Each row is: user_id, full_name
    public ArrayList<String[]> getUsersByRole(String role)
            throws SQLException {

        String sql = "SELECT user_id, full_name FROM users "
                + "WHERE role = ? AND is_active = TRUE "
                + "ORDER BY full_name";

        ArrayList<String[]> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String[] row = {rs.getString(1), rs.getString(2)};
                    list.add(row);
                }
            }
        }
        return list;
    }

    // All users for the Manage Users table.
    public ArrayList<String[]> getAllUsers() throws SQLException {
        String sql = "SELECT user_id, full_name, email, role, is_active "
                + "FROM users ORDER BY user_id";

        ArrayList<String[]> list = new ArrayList<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String status = "Active";
                if (!rs.getBoolean(5)) {
                    status = "Inactive";
                }
                String[] row = {
                    rs.getString(1),
                    rs.getString(2),
                    rs.getString(3),
                    rs.getString(4),
                    status
                };
                list.add(row);
            }
        }
        return list;
    }

    // Create only the project. Supervisor is assigned later,
    // so supervisor_id is left NULL here.
    public void createProject(String name, String location,
            int homeownerId, double budget, int adminId)
            throws SQLException {

        String sql = "INSERT INTO projects "
                + "(project_name, location, homeowner_id, supervisor_id, "
                + "total_budget, amount_spent, progress_percent, status) "
                + "VALUES (?, ?, ?, NULL, ?, 0, 0, 'Planned') "
                + "RETURNING project_id";

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int projectId;
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, name);
                    ps.setString(2, location);
                    ps.setInt(3, homeownerId);
                    ps.setDouble(4, budget);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        projectId = rs.getInt(1);
                    }
                }

                addHistory(con, projectId, adminId, "Created",
                        "Project created by admin: " + name);

                con.commit();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    // Assign an unassigned project to one supervisor.
    // "supervisor_id IS NULL" in the WHERE clause is the safety
    // check: if the project already has a supervisor, this
    // update changes 0 rows and returns false.
    public boolean assignProject(int projectId, int supervisorId,
            String supervisorName, double budget, int adminId)
            throws SQLException {

        String sql = "UPDATE projects "
                + "SET supervisor_id = ?, total_budget = ?, "
                + "updated_at = CURRENT_TIMESTAMP "
                + "WHERE project_id = ? AND supervisor_id IS NULL";

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int rows;
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, supervisorId);
                    ps.setDouble(2, budget);
                    ps.setInt(3, projectId);
                    rows = ps.executeUpdate();
                }

                if (rows == 0) {
                    con.rollback();
                    return false;
                }

                addHistory(con, projectId, adminId, "Updated",
                        "Assigned to supervisor " + supervisorName
                        + " by admin");

                con.commit();
                return true;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    // Delete a user account completely.
    // This fails if the user is linked with projects or history,
    // because the database protects that data. In that case
    // the admin can deactivate the account instead.
    public void deleteUser(int userId) throws SQLException {
        String sql = "DELETE FROM users WHERE user_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    // Activate or deactivate an account.
    // Inactive users cannot log in.
    public void setUserActive(int userId, boolean active)
            throws SQLException {

        String sql = "UPDATE users SET is_active = ? WHERE user_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    // Save a record in project_history.
    private void addHistory(Connection con, int projectId, int adminId,
            String action, String details) throws SQLException {

        String sql = "INSERT INTO project_history "
                + "(project_id, actor_user_id, action, details) "
                + "VALUES (?, ?, ?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, projectId);
            ps.setInt(2, adminId);
            ps.setString(3, action);
            ps.setString(4, details);
            ps.executeUpdate();
        }
    }
}
