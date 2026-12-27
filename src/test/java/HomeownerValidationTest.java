import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class HomeownerValidationTest {

    private static final int DEFAULT_TIMEOUT = 2000;

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_validateQuestionText_validQuestion() {
        String error = HomeownerDAO.validateQuestionText("When will brickwork finish?");
        assertNull("valid question should pass validation", error);
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_validateQuestionText_nullRejected() {
        String error = HomeownerDAO.validateQuestionText(null);
        assertNotNull("null question should return error message", error);
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_validateQuestionText_emptyRejected() {
        String error = HomeownerDAO.validateQuestionText("");
        assertNotNull("empty question should return error message", error);
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_validateQuestionText_whitespaceOnlyRejected() {
        String error = HomeownerDAO.validateQuestionText("     ");
        assertNotNull("whitespace-only question should return error message", error);
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_validateQuestionText_exactMaxLengthAccepted() {
        String exactLimit = "a".repeat(HomeownerDAO.MAX_QUESTION_LENGTH);
        String error = HomeownerDAO.validateQuestionText(exactLimit);
        assertNull("question at exact max length should pass validation", error);
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_validateQuestionText_overMaxLengthRejected() {
        String tooLong = "a".repeat(HomeownerDAO.MAX_QUESTION_LENGTH + 1);
        String error = HomeownerDAO.validateQuestionText(tooLong);
        assertNotNull("question exceeding max length should return error message", error);
    }
}
