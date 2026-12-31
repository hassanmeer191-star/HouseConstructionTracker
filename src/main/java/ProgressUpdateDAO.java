import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Progress updates for the supervisor: reads the supervisor's
 * projects, saves a new progress percent / status, and records
 * every change in project_history so it can be shown as a log.
 */
public class ProgressUpdateDAO {

    public List<Map<String, Object>> getProjectsForSupervisor(
            int supervisorId) throws SQLException {

        List<Map<String, Object>> projects = new ArrayList<>();

        String sql = """
            SELECT project_id, project_name, progress_percent, status
            FROM projects
            WHERE supervisor_id = ?
            ORDER BY project_id
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, supervisorId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> project = new LinkedHashMap<>();
                    project.put("project_id", rs.getInt("project_id"));
                    project.put("project_name",
                            rs.getString("project_name"));
                    project.put("progress_percent",
                            rs.getInt("progress_percent"));
                    project.put("status", rs.getString("status"));
                    projects.add(project);
                }
            }
        }

        return projects;
    }

    /**
     * Updates progress and status, and logs the change with the
     * supervisor's note in project_history, in one transaction.
     * Returns the previous progress percent.
     */
    public int updateProgress(int projectId, int supervisorId,
            int newProgress, String status, String note)
            throws SQLException {

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                int oldProgress;
                String oldStatus;

                String selectSql = """
                    SELECT progress_percent, status FROM projects
                    WHERE project_id = ? AND supervisor_id = ?
                    FOR UPDATE
                    """;

                try (PreparedStatement ps =
                        con.prepareStatement(selectSql)) {
                    ps.setInt(1, projectId);
                    ps.setInt(2, supervisorId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException(
                                "Project not found or not assigned "
                                + "to this supervisor.");
                        }
                        oldProgress = rs.getInt("progress_percent");
                        oldStatus = rs.getString("status");
                    }
                }

                String updateSql = """
                    UPDATE projects
                    SET progress_percent = ?, status = ?,
                        updated_at = CURRENT_TIMESTAMP
                    WHERE project_id = ? AND supervisor_id = ?
                    """;

                try (PreparedStatement ps =
                        con.prepareStatement(updateSql)) {
                    ps.setInt(1, newProgress);
                    ps.setString(2, status);
                    ps.setInt(3, projectId);
                    ps.setInt(4, supervisorId);
                    ps.executeUpdate();
                }

                StringBuilder details = new StringBuilder(
                        "Progress updated from " + oldProgress
                        + "% to " + newProgress + "%");

                if (!status.equals(oldStatus)) {
                    details.append(", status ")
                           .append(oldStatus)
                           .append(" to ")
                           .append(status);
                }

                if (note != null && !note.trim().isEmpty()) {
                    details.append(". ").append(note.trim());
                }

                String historySql = """
                    INSERT INTO project_history
                    (project_id, actor_user_id, action, details)
                    VALUES (?, ?, 'Updated', ?)
                    """;

                try (PreparedStatement ps =
                        con.prepareStatement(historySql)) {
                    ps.setInt(1, projectId);
                    ps.setInt(2, supervisorId);
                    ps.setString(3, details.toString());
                    ps.executeUpdate();
                }

                con.commit();
                return oldProgress;

            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    public List<Map<String, Object>> getHistoryForSupervisor(
            int supervisorId) throws SQLException {

        List<Map<String, Object>> history = new ArrayList<>();

        String sql = """
            SELECT h.history_id, p.project_name, h.action,
                   h.details, u.full_name AS actor_name,
                   h.created_at
            FROM project_history h
            JOIN projects p ON h.project_id = p.project_id
            JOIN users u ON h.actor_user_id = u.user_id
            WHERE p.supervisor_id = ?
            ORDER BY h.created_at DESC, h.history_id DESC
            LIMIT 50
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, supervisorId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("history_id", rs.getInt("history_id"));
                    entry.put("project_name",
                            rs.getString("project_name"));
                    entry.put("action", rs.getString("action"));
                    entry.put("details", rs.getString("details"));
                    entry.put("actor_name",
                            rs.getString("actor_name"));
                    entry.put("created_at",
                            rs.getTimestamp("created_at"));
                    history.add(entry);
                }
            }
        }

        return history;
    }
}
