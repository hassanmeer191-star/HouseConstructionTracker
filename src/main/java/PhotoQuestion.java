import java.time.LocalDateTime;

public class PhotoQuestion {

    private final int questionId;
    private final int photoId;
    private final String photoTitle;
    private final String projectName;
    private final int askedBy;
    private final String questionText;
    private final LocalDateTime askedAt;
    private final String answer;
    private final Integer answeredBy;
    private final String answeredByName;
    private final LocalDateTime answeredAt;

    public PhotoQuestion(
            int questionId,
            int photoId,
            String photoTitle,
            String projectName,
            int askedBy,
            String questionText,
            LocalDateTime askedAt,
            String answer,
            Integer answeredBy,
            String answeredByName,
            LocalDateTime answeredAt) {
        this.questionId = questionId;
        this.photoId = photoId;
        this.photoTitle = photoTitle;
        this.projectName = projectName;
        this.askedBy = askedBy;
        this.questionText = questionText;
        this.askedAt = askedAt;
        this.answer = answer;
        this.answeredBy = answeredBy;
        this.answeredByName = answeredByName;
        this.answeredAt = answeredAt;
    }

    public int getQuestionId() {
        return questionId;
    }

    public int getPhotoId() {
        return photoId;
    }

    public String getPhotoTitle() {
        return photoTitle;
    }

    public String getProjectName() {
        return projectName;
    }

    public int getAskedBy() {
        return askedBy;
    }

    public String getQuestionText() {
        return questionText;
    }

    public LocalDateTime getAskedAt() {
        return askedAt;
    }

    public String getAnswer() {
        return answer;
    }

    public Integer getAnsweredBy() {
        return answeredBy;
    }

    public String getAnsweredByName() {
        return answeredByName;
    }

    public LocalDateTime getAnsweredAt() {
        return answeredAt;
    }

    public boolean isAnswered() {
        return answer != null && !answer.isBlank();
    }

    public String getStatus() {
        return isAnswered() ? "Answered" : "Pending";
    }
}
