import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data access for homeowner questions asked on site photos.
 * Questions live in site_photo_questions; the supervisor's reply is
 * stored back in the same row (answer, answered_by, answered_at).
 */
public class SitePhotoQuestionDAO {

    /**
     * All questions on photos of projects assigned to this supervisor.
     * Pending (unanswered) questions come first, newest first.
     */
    public List<Map<String, Object>> getQuestionsForSupervisor(
            int supervisorId) throws SQLException {

        List<Map<String, Object>> questions = new ArrayList<>();

        String sql = """
        SELECT q.question_id, q.photo_id, q.question_text,
               q.asked_at, q.answer, q.answered_by, q.answered_at,
               asker.full_name AS asked_by_name,
               sp.photo_title, sp.construction_stage,
               p.project_id, p.project_name
        FROM site_photo_questions q
        JOIN site_photos sp ON q.photo_id = sp.photo_id
        JOIN projects p ON sp.project_id = p.project_id
        JOIN users asker ON q.asked_by = asker.user_id
        WHERE p.supervisor_id = ?
        ORDER BY (q.answer IS NOT NULL), q.asked_at DESC
        """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, supervisorId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> question = new LinkedHashMap<>();

                    question.put("question_id", rs.getInt("question_id"));
                    question.put("photo_id", rs.getInt("photo_id"));
                    question.put("question_text",
                            rs.getString("question_text"));
                    question.put("asked_at",
                            rs.getTimestamp("asked_at"));
                    question.put("answer", rs.getString("answer"));

                    int answeredBy = rs.getInt("answered_by");
                    question.put("answered_by",
                            rs.wasNull() ? null : answeredBy);
                    question.put("answered_at",
                            rs.getTimestamp("answered_at"));

                    question.put("asked_by_name",
                            rs.getString("asked_by_name"));
                    question.put("photo_title",
                            rs.getString("photo_title"));
                    question.put("construction_stage",
                            rs.getString("construction_stage"));
                    question.put("project_id", rs.getInt("project_id"));
                    question.put("project_name",
                            rs.getString("project_name"));

                    questions.add(question);
                }
            }
        }

        return questions;
    }

    /**
     * Stores the supervisor's reply in the question row.
     * Only questions on this supervisor's projects can be answered.
     */
    public void answerQuestion(int questionId, int supervisorId,
            String answer) throws SQLException {

        String sql = """
        UPDATE site_photo_questions q
        SET answer = ?,
            answered_by = ?,
            answered_at = CURRENT_TIMESTAMP
        FROM site_photos sp, projects p
        WHERE q.photo_id = sp.photo_id
          AND sp.project_id = p.project_id
          AND q.question_id = ?
          AND p.supervisor_id = ?
        """;

        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                int projectId;

                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT sp.project_id FROM site_photo_questions q "
                        + "JOIN site_photos sp ON q.photo_id = sp.photo_id "
                        + "WHERE q.question_id = ?")) {
                    ps.setInt(1, questionId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Question not found.");
                        }
                        projectId = rs.getInt("project_id");
                    }
                }

                int rowsUpdated;
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, answer);
                    ps.setInt(2, supervisorId);
                    ps.setInt(3, questionId);
                    ps.setInt(4, supervisorId);
                    rowsUpdated = ps.executeUpdate();
                }

                if (rowsUpdated == 0) {
                    throw new SQLException(
                            "Question not found or not on your project.");
                }

                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO project_history "
                        + "(project_id, actor_user_id, action, details) "
                        + "VALUES (?, ?, ?, ?)")) {
                    ps.setInt(1, projectId);
                    ps.setInt(2, supervisorId);
                    // project_history only allows a fixed set of
                    // actions (Created, Updated, ...), so the reply
                    // is logged as an update with details.
                    ps.setString(3, "Updated");
                    ps.setString(4,
                            "Replied to homeowner question #" + questionId);
                    ps.executeUpdate();
                }

                con.commit();

            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }
}
