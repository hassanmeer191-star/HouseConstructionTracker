import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;

import org.junit.Test;

public class PhotoQuestionTest {

    private static final int DEFAULT_TIMEOUT = 2000;

    private PhotoQuestion createQuestion(String answer) {
        return new PhotoQuestion(
                10,
                5,
                "Foundation Pour",
                "House 12",
                2,
                "Is curing complete?",
                LocalDateTime.of(2026, 12, 1, 10, 30),
                answer,
                answer != null ? 1 : null,
                answer != null ? "Test Supervisor" : null,
                answer != null ? LocalDateTime.of(2026, 12, 1, 12, 0) : null
        );
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_isAnswered_whenAnswerPresent() {
        PhotoQuestion question = createQuestion("Yes, curing is complete.");
        assertTrue("question with answer text should be marked answered", question.isAnswered());
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_getStatus_whenAnswerPresent() {
        PhotoQuestion question = createQuestion("Completed yesterday.");
        assertEquals("status for answered question", "Answered", question.getStatus());
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_isAnswered_whenAnswerIsNull() {
        PhotoQuestion question = createQuestion(null);
        assertFalse("question with null answer should not be marked answered", question.isAnswered());
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_getStatus_whenAnswerIsNull() {
        PhotoQuestion question = createQuestion(null);
        assertEquals("status for null answer", "Pending", question.getStatus());
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_isAnswered_whenAnswerIsEmpty() {
        PhotoQuestion question = createQuestion("");
        assertFalse("question with empty answer should not be marked answered", question.isAnswered());
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_isAnswered_whenAnswerIsWhitespaceOnly() {
        PhotoQuestion question = createQuestion("   ");
        assertFalse("question with whitespace-only answer should not be marked answered", question.isAnswered());
    }
}
