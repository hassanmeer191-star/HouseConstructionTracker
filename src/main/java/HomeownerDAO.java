import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class HomeownerDAO {

    public static final int MAX_QUESTION_LENGTH = 1000;

    public static class ProjectSummary {
        private final int projectId;
        private final String projectName;
        private final String location;
        private final String supervisorName;
        private final int progressPercent;
        private final String status;
        private final BigDecimal totalBudget;
        private final BigDecimal amountSpent;
        private final LocalDateTime updatedAt;

        public ProjectSummary(
                int projectId,
                String projectName,
                String location,
                String supervisorName,
                int progressPercent,
                String status,
                BigDecimal totalBudget,
                BigDecimal amountSpent,
                LocalDateTime updatedAt) {
            this.projectId = projectId;
            this.projectName = projectName;
            this.location = location;
            this.supervisorName = supervisorName;
            this.progressPercent = progressPercent;
            this.status = status;
            this.totalBudget = totalBudget != null ? totalBudget : BigDecimal.ZERO;
            this.amountSpent = amountSpent != null ? amountSpent : BigDecimal.ZERO;
            this.updatedAt = updatedAt;
        }

        public int getProjectId() {
            return projectId;
        }

        public String getProjectName() {
            return projectName;
        }

        public String getLocation() {
            return location;
        }

        public String getSupervisorName() {
            return supervisorName;
        }

        public int getProgressPercent() {
            return progressPercent;
        }

        public String getStatus() {
            return status;
        }

        public BigDecimal getTotalBudget() {
            return totalBudget;
        }

        public BigDecimal getAmountSpent() {
            return amountSpent;
        }

        public BigDecimal getRemainingBudget() {
            return totalBudget.subtract(amountSpent);
        }

        public LocalDateTime getUpdatedAt() {
            return updatedAt;
        }
    }

    public static class PhotoSummary {
        private final int photoId;
        private final String projectName;
        private final String photoTitle;
        private final String constructionStage;
        private final String description;
        private final String imageUrl;
        private final LocalDateTime postedAt;

        public PhotoSummary(
                int photoId,
                String projectName,
                String photoTitle,
                String constructionStage,
                String description,
                String imageUrl,
                LocalDateTime postedAt) {
            this.photoId = photoId;
            this.projectName = projectName;
            this.photoTitle = photoTitle;
            this.constructionStage = constructionStage;
            this.description = description;
            this.imageUrl = imageUrl;
            this.postedAt = postedAt;
        }

        public int getPhotoId() {
            return photoId;
        }

        public String getProjectName() {
            return projectName;
        }

        public String getPhotoTitle() {
            return photoTitle;
        }

        public String getConstructionStage() {
            return constructionStage;
        }

        public String getDescription() {
            return description;
        }

        public String getImageUrl() {
            return imageUrl;
        }

        public LocalDateTime getPostedAt() {
            return postedAt;
        }

        @Override
        public String toString() {
            return "Photo " + photoId + " - " + photoTitle + " (" + projectName + ")";
        }
    }

    public static class HistoryEntry {
        private final String projectName;
        private final String action;
        private final String actorName;
        private final String details;
        private final LocalDateTime createdAt;

        public HistoryEntry(
                String projectName,
                String action,
                String actorName,
                String details,
                LocalDateTime createdAt) {
            this.projectName = projectName;
            this.action = action;
            this.actorName = actorName;
            this.details = details;
            this.createdAt = createdAt;
        }

        public String getProjectName() {
            return projectName;
        }

        public String getAction() {
            return action;
        }

        public String getActorName() {
            return actorName;
        }

        public String getDetails() {
            return details;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }
    }

    public static class DashboardData {
        private final List<ProjectSummary> projects;
        private final List<PhotoSummary> photos;
        private final List<HistoryEntry> history;
        private final List<PhotoQuestion> questions;

        public DashboardData(
                List<ProjectSummary> projects,
                List<PhotoSummary> photos,
                List<HistoryEntry> history,
                List<PhotoQuestion> questions) {
            this.projects = projects;
            this.photos = photos;
            this.history = history;
            this.questions = questions;
        }

        public List<ProjectSummary> getProjects() {
            return projects;
        }

        public List<PhotoSummary> getPhotos() {
            return photos;
        }

        public List<HistoryEntry> getHistory() {
            return history;
        }

        public List<PhotoQuestion> getQuestions() {
            return questions;
        }
    }

    public static String validateQuestionText(String questionText) {
        if (questionText == null || questionText.trim().isEmpty()) {
            return "Please write your question before submitting.";
        }
        if (questionText.trim().length() > MAX_QUESTION_LENGTH) {
            return "Question must be " + MAX_QUESTION_LENGTH + " characters or fewer.";
        }
        return null;
    }

    public DashboardData loadDashboardData(int homeownerId) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            List<ProjectSummary> projects = getProjectsForHomeowner(con, homeownerId);
            List<PhotoSummary> photos = getPhotosForHomeowner(con, homeownerId);
            List<HistoryEntry> history = getHistoryForHomeowner(con, homeownerId);
            List<PhotoQuestion> questions = getQuestionsForHomeowner(con, homeownerId);
            return new DashboardData(projects, photos, history, questions);
        }
    }

    public List<ProjectSummary> getProjectsForHomeowner(int homeownerId) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            return getProjectsForHomeowner(con, homeownerId);
        }
    }

    private List<ProjectSummary> getProjectsForHomeowner(Connection con, int homeownerId) throws SQLException {
        List<ProjectSummary> projects = new ArrayList<>();

        String sql = """
            SELECT p.project_id, p.project_name, p.location,
                   u.full_name AS supervisor_name,
                   p.progress_percent, p.status,
                   p.total_budget, p.amount_spent, p.updated_at
            FROM projects p
            LEFT JOIN users u ON p.supervisor_id = u.user_id
            WHERE p.homeowner_id = ?
            ORDER BY p.project_id
            """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, homeownerId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    projects.add(new ProjectSummary(
                            rs.getInt("project_id"),
                            rs.getString("project_name"),
                            rs.getString("location"),
                            rs.getString("supervisor_name"),
                            rs.getInt("progress_percent"),
                            rs.getString("status"),
                            rs.getBigDecimal("total_budget"),
                            rs.getBigDecimal("amount_spent"),
                            toLocalDateTime(rs.getTimestamp("updated_at"))
                    ));
                }
            }
        }

        return projects;
    }

    public List<PhotoSummary> getPhotosForHomeowner(int homeownerId) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            return getPhotosForHomeowner(con, homeownerId);
        }
    }

    private List<PhotoSummary> getPhotosForHomeowner(Connection con, int homeownerId) throws SQLException {
        List<PhotoSummary> photos = new ArrayList<>();

        String sql = """
            SELECT sp.photo_id, p.project_name, sp.photo_title,
                   sp.construction_stage, sp.description,
                   sp.image_url, sp.posted_at
            FROM site_photos sp
            JOIN projects p ON sp.project_id = p.project_id
            WHERE p.homeowner_id = ?
            ORDER BY sp.posted_at DESC
            """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, homeownerId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    photos.add(new PhotoSummary(
                            rs.getInt("photo_id"),
                            rs.getString("project_name"),
                            rs.getString("photo_title"),
                            rs.getString("construction_stage"),
                            rs.getString("description"),
                            rs.getString("image_url"),
                            toLocalDateTime(rs.getTimestamp("posted_at"))
                    ));
                }
            }
        }

        return photos;
    }

    public List<HistoryEntry> getHistoryForHomeowner(int homeownerId) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            return getHistoryForHomeowner(con, homeownerId);
        }
    }

    private List<HistoryEntry> getHistoryForHomeowner(Connection con, int homeownerId) throws SQLException {
        List<HistoryEntry> history = new ArrayList<>();

        String sql = """
            SELECT p.project_name, h.action,
                   u.full_name AS actor_name,
                   h.details, h.created_at
            FROM project_history h
            JOIN projects p ON h.project_id = p.project_id
            LEFT JOIN users u ON h.actor_user_id = u.user_id
            WHERE p.homeowner_id = ?
            ORDER BY h.created_at DESC
            """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, homeownerId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    history.add(new HistoryEntry(
                            rs.getString("project_name"),
                            rs.getString("action"),
                            rs.getString("actor_name"),
                            rs.getString("details"),
                            toLocalDateTime(rs.getTimestamp("created_at"))
                    ));
                }
            }
        }

        return history;
    }

    public List<PhotoQuestion> getQuestionsForHomeowner(int homeownerId) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            return getQuestionsForHomeowner(con, homeownerId);
        }
    }

    private List<PhotoQuestion> getQuestionsForHomeowner(Connection con, int homeownerId) throws SQLException {
        List<PhotoQuestion> questions = new ArrayList<>();

        String sql = """
            SELECT q.question_id, q.photo_id,
                   sp.photo_title, p.project_name,
                   q.asked_by, q.question_text, q.asked_at,
                   q.answer, q.answered_by,
                   ans.full_name AS answered_by_name,
                   q.answered_at
            FROM site_photo_questions q
            JOIN site_photos sp ON q.photo_id = sp.photo_id
            JOIN projects p ON sp.project_id = p.project_id
            LEFT JOIN users ans ON q.answered_by = ans.user_id
            WHERE p.homeowner_id = ?
            ORDER BY q.asked_at DESC
            """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, homeownerId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int rawAnsweredBy = rs.getInt("answered_by");
                    Integer answeredBy = rs.wasNull() ? null : rawAnsweredBy;

                    questions.add(new PhotoQuestion(
                            rs.getInt("question_id"),
                            rs.getInt("photo_id"),
                            rs.getString("photo_title"),
                            rs.getString("project_name"),
                            rs.getInt("asked_by"),
                            rs.getString("question_text"),
                            toLocalDateTime(rs.getTimestamp("asked_at")),
                            rs.getString("answer"),
                            answeredBy,
                            rs.getString("answered_by_name"),
                            toLocalDateTime(rs.getTimestamp("answered_at"))
                    ));
                }
            }
        }

        return questions;
    }

    public int submitQuestion(int photoId, int homeownerId, String questionText) throws SQLException {
        String validationError = validateQuestionText(questionText);
        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }

        String sql = """
            INSERT INTO site_photo_questions (photo_id, asked_by, question_text)
            SELECT sp.photo_id, ?, ?
            FROM site_photos sp
            JOIN projects p ON sp.project_id = p.project_id
            WHERE sp.photo_id = ? AND p.homeowner_id = ?
            RETURNING question_id
            """;

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, homeownerId);
            ps.setString(2, questionText.trim());
            ps.setInt(3, photoId);
            ps.setInt(4, homeownerId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Selected photo was not found for your account.");
                }
                return rs.getInt("question_id");
            }
        }
    }

    private static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp != null ? timestamp.toLocalDateTime() : null;
    }
}
