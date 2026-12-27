import org.junit.runner.RunWith;
import org.junit.runners.Suite;

@RunWith(Suite.class)
@Suite.SuiteClasses({
    HomeownerValidationTest.class,
    PhotoQuestionTest.class,
    HomeownerProjectSummaryTest.class,
    HomeownerSupportSocketTest.class
})
public class HomeownerTestSuite {
    // Runs all Homeowner module JUnit 4 test classes together.
}
